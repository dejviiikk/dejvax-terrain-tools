package me.machihatten.terrain;

import com.google.gson.*;
import me.machihatten.terrain.core.*;
import me.machihatten.terrain.core.TerrainEngine.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;

/** All state, permissions, bounds and world access belong to the server thread. */
public final class ToolboxService {
    private static final Gson JSON=ToolboxPackets.JSON;
    private record Protection(String dimension,Region region){}
    private record Request(Region region,BrushSettings settings,Mode mode,int amount){}
    private static final class Session {
        String dimension,picking="",phase="idle",message="";
        ToolKind tool=ToolKind.SELECTION_WAND;
        final Map<ToolKind,BrushSettings> settings=new EnumMap<>(ToolKind.class);
        Pos a,b,anchor;
        Plan<BlockState> pending;
        Request request;
        long revision,expires,lastAction;
        int height;double slope;
        final Deque<Plan<BlockState>> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
        final Deque<String> history=new ArrayDeque<>();
        BrushSettings settings(){return settings.computeIfAbsent(tool,k->new BrushSettings(4,BrushSettings.Shape.CIRCLE,
            k==ToolKind.RAISE_TOOL||k==ToolKind.LOWER_TOOL?1:100,64,
            k==ToolKind.SMOOTH_TOOL?2:0,BrushSettings.Material.GRASS,BrushSettings.Vegetation.PLANTS,false));}
    }
    private static final Map<UUID,Session> SESSIONS=new HashMap<>();
    private static List<Protection> protections=new ArrayList<>();
    private static boolean protectionLoadFailed;
    private static long ticks,protectionRevision;
    private static Planning planning;
    private static Editing editing;
    private static TicketType editTicket;
    public static void initialize(){editTicket=net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.TICKET_TYPE,
        TerrainItems.id("active_edit"),new TicketType(TicketType.NO_TIMEOUT,TicketType.FLAG_LOADING|TicketType.FLAG_KEEP_DIMENSION_ACTIVE));}
    private record Editing(UUID owner,Session session,ServerLevel level,Plan<BlockState> plan,BatchedEdit<BlockState> edit,String kind,long protections,Set<net.minecraft.world.level.ChunkPos> chunks){}
    private static Editing editing(ServerPlayer p,Session s,Plan<BlockState> plan,boolean forward,String kind){
        Set<net.minecraft.world.level.ChunkPos> chunks=new HashSet<>();
        for(var c:plan.changes())for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)chunks.add(new net.minecraft.world.level.ChunkPos((c.pos().x()+dx)>>4,(c.pos().z()+dz)>>4));
        for(var chunk:chunks)if(!p.level().hasChunk(chunk.x(),chunk.z()))throw new IllegalArgumentException("terrain.error.loaded");
        for(var chunk:chunks)p.level().getChunkSource().addTicketWithRadius(editTicket,chunk,0);
        return new Editing(p.getUUID(),s,p.level(),plan,new BatchedEdit<>(plan,forward),kind,protectionRevision,chunks);
    }
    private static void unpin(Editing job){for(var chunk:job.chunks)job.level.getChunkSource().removeTicketWithRadius(editTicket,chunk,0);}
    public static void stop(MinecraftServer server){
        planning=null;
        if(editing!=null){editing.edit.cancel();while(!editing.edit.done())editing.edit.step(new MinecraftWorld(editing.level),pos->false,128);unpin(editing);editing=null;}
    }
    private static final class Planning {
        final UUID owner;final Session session;final ServerLevel level;final Request request;
        final List<Region> protectedRegions;final List<Change<BlockState>> changes=new ArrayList<>();
        final long protections;final boolean confirm;int cursor;
        Planning(ServerPlayer p,Session s,Request r,boolean confirm){
            owner=p.getUUID();session=s;level=p.level();request=r;this.confirm=confirm;protections=protectionRevision;
            protectedRegions=ToolboxService.protections.stream().filter(v->v.dimension.equals(s.dimension)).map(Protection::region).toList();
        }
        int total(){return (request.region.maxX()-request.region.minX()+1)*(request.region.maxZ()-request.region.minZ()+1);}
    }
    public static void reset(){SESSIONS.clear();OUTGOING.clear();protections=new ArrayList<>();planning=null;editing=null;ticks=0;protectionRevision=0;protectionLoadFailed=false;}
    public static void start(MinecraftServer server){
        reset();Path file=path(server);
        try{
            if(Files.exists(file)){
                Protection[] saved=JSON.fromJson(Files.readString(file),Protection[].class);
                if(saved==null||saved.length>1024)throw new IOException("Invalid protection file");
                for(var p:saved)if(p==null||p.dimension==null||p.region==null||p.region.a()==null||p.region.b()==null)throw new IOException("Invalid protection");
                protections=new ArrayList<>(List.of(saved));
            }
        }catch(IOException|RuntimeException e){protectionLoadFailed=true;org.slf4j.LoggerFactory.getLogger(TerrainTools.ID).error("Cannot load protections; terrain edits disabled",e);}
    }
    private static Path path(MinecraftServer s){return s.getWorldPath(LevelResource.ROOT).resolve("data/dejvax-terrain-protections.json");}
    public static boolean allowed(ServerPlayer p){return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(p.createCommandSourceStack());}
    private static Session session(ServerPlayer p){
        String d=p.level().dimension().toString();Session s=SESSIONS.computeIfAbsent(p.getUUID(),id->new Session());
        if(!Objects.equals(d,s.dimension)){long revision=s.revision+1;s=new Session();s.revision=revision;s.dimension=d;SESSIONS.put(p.getUUID(),s);OUTGOING.remove(p.getUUID());}
        return s;
    }
    public static void disconnect(UUID id){
        OUTGOING.remove(id);
        if(planning!=null&&planning.owner.equals(id))planning=null;
        if(editing!=null&&editing.owner.equals(id))editing.edit.cancel();
        SESSIONS.remove(id);
    }
    public static void open(ServerPlayer p,ToolKind tool){
        if(!allowed(p)){p.sendSystemMessage(Component.translatable("terrain.error.permission"));return;}
        Session s=session(p);
        if(s.tool!=tool){invalidate(s);s.tool=tool;}s.picking="";send(p,s,true,"");
    }
    public static void context(ServerPlayer p,ToolKind tool){
        if(!allowed(p)){p.sendSystemMessage(Component.translatable("terrain.error.permission"));return;}
        Session s=session(p);if(!busy()&&s.tool!=tool){invalidate(s);s.tool=tool;}
        send(p,s,true,"",true);
    }
    public static void click(ServerPlayer p,ToolKind tool,BlockPos block,boolean left){
        if(!allowed(p)){p.sendSystemMessage(Component.translatable("terrain.error.permission"));return;}
        Session s=session(p);
        if(left&&tool!=ToolKind.SELECTION_WAND){handle(p,new ToolboxPackets.Action("cancel","",s.revision));return;}
        if(busy())return; // Holding use must not flood chat or replace the progress instruction.
        if(!reachable(p,block)){send(p,s,false,"terrain.error.distance");return;}
        invalidate(s);s.tool=tool;
        Pos point=new Pos(block.getX(),block.getY(),block.getZ());
        if(tool==ToolKind.SELECTION_WAND){
            if(left||s.picking.equals("first")||s.a==null){s.a=point;s.picking="second";}else{s.b=point;s.picking="";}
            send(p,s,false,"terrain.selection.saved");
        }else{
            s.anchor=point;
            if(tool==ToolKind.TERRAIN_INSPECTOR){handle(p,new ToolboxPackets.Action("inspect","",s.revision));return;}
            if(tool==ToolKind.FLATTEN_TOOL)s.settings.put(tool,s.settings().withTarget(new MinecraftWorld(p.level()).height(point.x(),point.z())));
            handle(p,new ToolboxPackets.Action("preview","",s.revision));
        }
    }
    private static boolean reachable(ServerPlayer p,BlockPos block){return block.distToCenterSqr(p.getEyePosition())<=100&&p.level().hasChunkAt(block)&&p.level().getWorldBorder().isWithinBounds(block);}
    private static void invalidate(Session s){s.pending=null;s.request=null;s.revision++;s.phase="idle";s.message="";}
    private static boolean busy(){return planning!=null||editing!=null;}
    public static void handle(ServerPlayer p,ToolboxPackets.Action action){
        if(!allowed(p)){p.sendSystemMessage(Component.translatable("terrain.error.permission"));return;}
        Session s=session(p);
        if(!action.op().equals("cancel")&&!(p.getMainHandItem().getItem() instanceof TerrainItems.Tool)&&!(p.getOffhandItem().getItem() instanceof TerrainItems.Tool)){
            send(p,s,false,"terrain.error.tool");return;
        }
        long now=System.nanoTime();if(!action.op().equals("cancel")&&now-s.lastAction<30_000_000L)return;s.lastAction=now;
        try{
            if(protectionLoadFailed)throw new IllegalArgumentException("terrain.error.protections");
            if(action.op().equals("cancel")){
                if(planning!=null&&planning.owner.equals(p.getUUID()))planning=null;
                if(editing!=null&&editing.owner.equals(p.getUUID())){editing.edit.cancel();s.phase="rolling_back";}
                else invalidate(s);
                send(p,s,false,"terrain.error.cancelled");return;
            }
            if(busy()&&!action.op().equals("refresh"))throw new IllegalArgumentException("terrain.error.busy");
            if(!action.op().equals("refresh"))s.message="";
            switch(action.op()){
                case "refresh"->{}
                case "context"->{send(p,s,true,"",true);return;}
                case "resize"->{int delta=Integer.parseInt(action.json());if(delta!=-1&&delta!=1)throw new IllegalArgumentException("terrain.error.settings");
                    BrushSettings settings=s.settings();invalidate(s);s.settings.put(s.tool,settings.withRadius(Math.clamp(settings.radius()+delta,1,31)));}
                case "settings"->{BrushSettings settings=JSON.fromJson(action.json(),BrushSettings.class);
                    if(settings==null)throw new IllegalArgumentException("terrain.error.settings");
                    invalidate(s);s.settings.put(s.tool,settings);}
                case "first","second"->{s.tool=ToolKind.SELECTION_WAND;s.picking=action.op();send(p,s,false,"terrain.selection.pick");return;}
                case "clear_selection"->{invalidate(s);s.a=null;s.b=null;}
                case "preview","paint"->{
                    invalidate(s);BrushSettings settings=s.settings();
                    Mode mode=action.op().equals("paint")?Mode.SURFACE:s.tool.mode;
                    if(mode==null)throw new IllegalArgumentException("terrain.error.operation");
                    Region r=region(p,s);int amount=mode==Mode.LEVEL?settings.target():mode==Mode.RAISE||mode==Mode.LOWER?1+(settings.strength()-1)*31/99:0;
                    s.request=new Request(r,settings,mode,amount);planning=new Planning(p,s,s.request,false);s.phase="planning";}
                case "apply"->{
                    if(action.revision()!=s.revision||s.pending==null||s.request==null||ticks>s.expires){invalidate(s);throw new IllegalArgumentException("terrain.error.expired");}
                    planning=new Planning(p,s,s.request,true);s.phase="checking";}
                case "undo","redo"->{
                    boolean forward=action.op().equals("redo");var from=forward?s.redo:s.undo;
                    if(from.isEmpty())throw new IllegalArgumentException("terrain.error.history");
                    invalidate(s);var plan=from.peek();
                    editing=editing(p,s,plan,forward,action.op());s.phase="validating";}
                case "protect","unprotect"->protect(p,s,action.op().equals("protect"));
                case "inspect"->inspect(p,s);
                default->throw new IllegalArgumentException("terrain.error.operation");
            }
            send(p,s,false,"");
        }catch(RuntimeException e){String key=e.getMessage();send(p,s,false,key!=null&&key.startsWith("terrain.")?key:"terrain.error.settings");}
    }
    private static Region region(ServerPlayer p,Session s){
        BrushSettings settings=s.settings();Region r;
        if(settings.selection()){
            if(s.a==null||s.b==null)throw new IllegalArgumentException("terrain.error.selection");r=new Region(s.a,s.b);
        }else{
            if(s.anchor==null)throw new IllegalArgumentException("terrain.error.anchor");int n=settings.radius();
            r=new Region(new Pos(s.anchor.x()-n,s.anchor.y(),s.anchor.z()-n),new Pos(s.anchor.x()+n,s.anchor.y(),s.anchor.z()+n));
        }
        r.validate();
        if(Math.abs((long)r.minX())>29_999_900||Math.abs((long)r.maxX())>29_999_900||Math.abs((long)r.minZ())>29_999_900||Math.abs((long)r.maxZ())>29_999_900)
            throw new IllegalArgumentException("terrain.error.distance");
        return r;
    }
    private static BlockState material(BrushSettings s){return (switch(s.material()){
        case GRASS->Blocks.GRASS_BLOCK;case DIRT->Blocks.DIRT;case STONE->Blocks.STONE;case SAND->Blocks.SAND;case GRAVEL->Blocks.GRAVEL;case CLAY->Blocks.CLAY;
    }).defaultBlockState();}
    private static void inspect(ServerPlayer p,Session s){
        if(s.anchor==null)throw new IllegalArgumentException("terrain.error.anchor");var w=new MinecraftWorld(p.level());int x=s.anchor.x(),z=s.anchor.z();
        int radius=s.settings().radius();
        for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++)if(!w.loaded(x+dx,z+dz))throw new IllegalArgumentException("terrain.error.loaded");
        s.height=w.height(x,z);double dx=(w.height(x+radius,z)-w.height(x-radius,z))/(2.0*radius),dz=(w.height(x,z+radius)-w.height(x,z-radius))/(2.0*radius);
        s.slope=Math.toDegrees(Math.atan(Math.hypot(dx,dz)));s.message="";
    }
    private static boolean protectedAt(ServerLevel level,Pos pos){return protections.stream().anyMatch(v->v.dimension.equals(level.dimension().toString())&&v.region.contains(pos));}
    private static void protect(ServerPlayer p,Session s,boolean add){
        if(s.a==null||s.b==null)throw new IllegalArgumentException("terrain.error.selection");Region r=new Region(s.a,s.b);r.validate();
        r=new Region(new Pos(r.minX(),Math.min(s.a.y(),s.b.y()),r.minZ()),new Pos(r.maxX(),Math.max(s.a.y(),s.b.y()),r.maxZ()));
        if(r.a().y()<p.level().getMinY()||r.b().y()>=p.level().getMaxY())throw new IllegalArgumentException("terrain.error.settings");
        var value=new Protection(s.dimension,r);var next=new ArrayList<>(protections);
        if(add){if(!next.contains(value)){if(next.size()>=1024)throw new IllegalArgumentException("terrain.error.limit");next.add(value);}}
        else if(!next.remove(value))throw new IllegalArgumentException("terrain.error.protection_missing");
        Path file=path(p.level().getServer()),tmp=file.resolveSibling(file.getFileName()+".tmp");
        try{Files.createDirectories(file.getParent());Files.writeString(tmp,JSON.toJson(next));
            try{Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
        }catch(IOException e){throw new IllegalStateException("terrain.error.save");}
        protections=next;protectionRevision++;SESSIONS.values().forEach(ToolboxService::invalidate);s.message="terrain.protection.saved";
    }
    public static void tick(MinecraftServer server){
        ticks++;
        if(planning!=null){Planning task=planning;Session s=task.session;ServerPlayer p=server.getPlayerList().getPlayer(task.owner);
            if(p==null||!allowed(p)||p.level()!=task.level||task.protections!=protectionRevision){planning=null;invalidate(s);if(p!=null)send(p,s,false,"terrain.error.stale");}
            else try{
                long deadline=System.nanoTime()+2_000_000L;int width=task.request.region.maxX()-task.request.region.minX()+1;
                var w=new MinecraftWorld(task.level,task.request.mode==Mode.CLEAR?task.request.settings.vegetation():BrushSettings.Vegetation.ALL);
                for(int count=0;count<4&&task.cursor<task.total()&&System.nanoTime()<deadline;count++){
                    int x=task.request.region.minX()+task.cursor%width,z=task.request.region.minZ()+task.cursor/width;task.cursor++;
                    if(!task.request.settings.includes(task.request.region,x,z))continue;
                    int power=task.request.mode==Mode.RAISE||task.request.mode==Mode.LOWER?100:task.request.settings.strength();
                    power=power*task.request.settings.edgeStrength(task.request.region,x,z)/100;
                    if(power==0)continue;
                    var column=TerrainEngine.column(w,task.request.region,task.protectedRegions,task.request.mode,task.request.amount,
                        task.request.settings.blend(),material(task.request.settings),x,z,power);
                    for(var change:column.changes()){
                        if((task.request.mode==Mode.CLEAR||task.request.mode==Mode.SURFACE)
                            &&Math.floorMod(Objects.hash(change.pos().x(),change.pos().y(),change.pos().z()),100)>=power)continue;
                        task.changes.add(change);
                    }
                    if(task.changes.size()>TerrainEngine.MAX_CHANGES)throw new IllegalArgumentException("terrain.error.limit");
                }
                if(task.cursor==task.total()){
                    Plan<BlockState> result=new Plan<>(task.changes);planning=null;
                    if(task.confirm){
                        if(!result.equals(s.pending)||ticks>s.expires){invalidate(s);throw new IllegalArgumentException("terrain.error.stale");}
                        editing=editing(p,s,result,true,"apply");
                        s.pending=null;s.phase="validating";s.revision++;
                    }else{s.pending=result;s.expires=ticks+1200;s.phase="preview";s.revision++;s.message="terrain.preview.ready";preview(p,s,result);}
                    send(p,s,false,"");
                }else if(ticks%5==0)send(p,s,false,"");
            }catch(RuntimeException e){planning=null;invalidate(s);send(p,s,false,e.getMessage()!=null&&e.getMessage().startsWith("terrain.")?e.getMessage():"terrain.error.plan");}
        }
        if(editing!=null){var job=editing;ServerPlayer p=server.getPlayerList().getPlayer(job.owner);
            if(p==null||!allowed(p)||p.level()!=job.level||job.protections!=protectionRevision)job.edit.cancel();
            long deadline=System.nanoTime()+2_000_000L;
            for(int i=0;i<128&&!job.edit.done()&&System.nanoTime()<deadline;i++)job.edit.step(new MinecraftWorld(job.level),pos->safeAt(job.level,pos),1);
            job.session.phase=job.edit.stage().name().toLowerCase(Locale.ROOT);
            if(job.edit.done()){
                if(job.edit.stage()==BatchedEdit.Stage.COMPLETE){
                    if(job.kind.equals("apply")){job.session.undo.push(job.plan);job.session.redo.clear();while(job.session.undo.size()>8)job.session.undo.removeLast();}
                    else {var from=job.kind.equals("undo")?job.session.undo:job.session.redo;var to=job.kind.equals("undo")?job.session.redo:job.session.undo;to.push(from.pop());}
                    job.session.history.addFirst(job.kind+":"+job.plan.changes().size());while(job.session.history.size()>8)job.session.history.removeLast();
                    job.session.message="terrain.operation.complete";
                }else job.session.message=job.edit.error();
                unpin(job);editing=null;job.session.phase="idle";
                if(p!=null&&p.level()==job.level)send(p,job.session,false,"");
            }else if(p!=null&&ticks%5==0)send(p,job.session,false,"");
        }
        for(var entry:SESSIONS.entrySet()){
            ServerPlayer p=server.getPlayerList().getPlayer(entry.getKey());
            if(p!=null&&!Objects.equals(entry.getValue().dimension,p.level().dimension().toString())){
                send(p,session(p),false,"");continue;
            }
            if(entry.getValue().pending!=null&&ticks>entry.getValue().expires){
                invalidate(entry.getValue());if(p!=null)send(p,entry.getValue(),false,"terrain.error.expired");
            }
        }
        // Holding a tool is enough to discover the HUD/settings. Switching tools discards an unconfirmed preview.
        for(ServerPlayer p:server.getPlayerList().getPlayers()){
            if(!(p.getMainHandItem().getItem() instanceof TerrainItems.Tool tool)||!allowed(p))continue;
            boolean fresh=!SESSIONS.containsKey(p.getUUID());Session s=session(p);
            if(!busy()&&(fresh||s.tool!=tool.kind)){invalidate(s);s.tool=tool.kind;send(p,s,false,"");}
        }
    }
    private static boolean safeAt(ServerLevel level,Pos pos){
        if(protectedAt(level,pos)||level.getBlockEntity(MinecraftWorld.pos(pos))!=null||!level.getWorldBorder().isWithinBounds(MinecraftWorld.pos(pos)))return false;
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
            BlockPos neighbor=new BlockPos(pos.x()+dx,pos.y(),pos.z()+dz);
            if(!level.hasChunkAt(neighbor)||!level.getFluidState(neighbor).isEmpty())return false;
        }
        return true;
    }
    private static void preview(ServerPlayer p,Session s,Plan<BlockState> plan){
        // 512 compact cells per packet; transmission is bounded to one page per server tick below.
        List<ToolboxPackets.Preview> pages=new ArrayList<>();int total=Math.max(1,(plan.changes().size()+511)/512);
        for(int page=0;page<total;page++){
            List<ToolboxPackets.Ghost> ghosts=new ArrayList<>();
            for(var c:plan.changes().subList(page*512,Math.min(plan.changes().size(),(page+1)*512)))
                ghosts.add(new ToolboxPackets.Ghost(c.pos().x(),c.pos().y(),c.pos().z(),c.after().isAir()?0:c.before().isAir()?1:2));
            pages.add(new ToolboxPackets.Preview(s.revision,page,total,ghosts));
        }
        OUTGOING.put(p.getUUID(),new ArrayDeque<>(pages));
    }
    private static final Map<UUID,Deque<ToolboxPackets.Preview>> OUTGOING=new HashMap<>();
    public static void sendPages(MinecraftServer server){
        for(var it=OUTGOING.entrySet().iterator();it.hasNext();){var e=it.next();var p=server.getPlayerList().getPlayer(e.getKey());
            if(p==null||e.getValue().isEmpty()){it.remove();continue;}
            var packet=e.getValue().remove();if(packet.revision()==session(p).revision&&ServerPlayNetworking.canSend(p,ToolboxPackets.Preview.TYPE))ServerPlayNetworking.send(p,packet);
            else {it.remove();continue;}if(e.getValue().isEmpty())it.remove();
        }
    }
    private static void send(ServerPlayer p,Session s,boolean open,String message){
        send(p,s,open,message,false);
    }
    private static void send(ServerPlayer p,Session s,boolean open,String message,boolean compact){
        if(!ServerPlayNetworking.canSend(p,ToolboxPackets.View.TYPE))return;
        if(!message.isEmpty())s.message=message;
        int completed=0,total=0;
        if(planning!=null&&planning.session==s){completed=planning.cursor;total=planning.total();}
        if(editing!=null&&editing.session==s){completed=editing.edit.written();total=editing.edit.total();}
        var state=new ToolboxPackets.State(s.tool,s.settings(),s.a,s.b,s.anchor,s.phase,completed,total,
            s.pending==null?(editing!=null&&editing.session==s?total:0):s.pending.changes().size(),s.undo.size(),s.redo.size(),s.message,List.copyOf(s.history),s.height,s.slope,s.revision);
        ServerPlayNetworking.send(p,new ToolboxPackets.View(JSON.toJson(state),open,compact));
    }
    private ToolboxService(){}
}
