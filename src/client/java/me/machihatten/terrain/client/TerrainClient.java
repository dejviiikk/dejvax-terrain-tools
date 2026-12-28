package me.machihatten.terrain.client;

import com.mojang.blaze3d.vertex.PoseStack;
import me.machihatten.terrain.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import me.machihatten.terrain.core.BrushSettings;
import me.machihatten.terrain.core.TerrainEngine.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.Shapes;
import java.util.*;

public final class TerrainClient implements ClientModInitializer {
    public static ToolboxPackets.State state;
    public static List<ToolboxPackets.Ghost> ghosts=List.of();
    private static final List<ToolboxPackets.Ghost> incoming=new ArrayList<>();
    private static long transfer=-1;private static int nextPage;
    private record Outline(AABB box,int color){}
    private static final RenderStateDataKey<List<Outline>> FRAME=RenderStateDataKey.create(()->"terrain_outlines");
    public static long renderedFrames;
    public static int renderedGhosts;
    public static int renderedFootprint;
    public static KeyMapping confirm,cancel,smaller,larger,menu,undo,redo;
    private static KeyMapping key(String name,int code,KeyMapping.Category category){
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("terrain.key."+name,InputConstants.Type.KEYBOARD,code,category));
    }
    public static boolean completePreview(){return state!=null&&state.phase().equals("preview")&&state.count()>0&&ghosts.size()==state.count();}
    public static void send(String op,String json){
        if(ClientPlayNetworking.canSend(ToolboxPackets.Action.TYPE))ClientPlayNetworking.send(new ToolboxPackets.Action(op,json,state==null?0:state.revision()));
    }
    @Override public void onInitializeClient(){
        ClientUpdateChecker.initialize();
        var category=KeyMapping.Category.register(TerrainItems.id("tools"));
        confirm=key("confirm",InputConstants.KEY_RETURN,category);cancel=key("cancel",InputConstants.KEY_X,category);
        smaller=key("smaller",InputConstants.KEY_LBRACKET,category);larger=key("larger",InputConstants.KEY_RBRACKET,category);
        menu=key("menu",InputConstants.KEY_R,category);undo=key("undo",InputConstants.KEY_Z,category);redo=key("redo",InputConstants.KEY_Y,category);
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            boolean active=mc.player!=null&&mc.gui.screen()==null&&mc.player.getMainHandItem().getItem() instanceof TerrainItems.Tool;
            if(confirm.consumeClick()&&active&&completePreview())send("apply","");
            if(cancel.consumeClick()&&mc.player!=null&&mc.gui.screen()==null&&state!=null)send("cancel","");
            if(smaller.consumeClick()&&active)send("resize","-1");
            if(larger.consumeClick()&&active)send("resize","1");
            if(menu.consumeClick()&&active)send("context","");
            if(undo.consumeClick()&&active)send("undo","");
            if(redo.consumeClick()&&active)send("redo","");
        });
        ClientPlayNetworking.registerGlobalReceiver(ToolboxPackets.View.TYPE,(packet,context)->{
            var fresh=ToolboxPackets.JSON.fromJson(packet.json(),ToolboxPackets.State.class);
            if(fresh==null)return;
            if(state==null||state.revision()!=fresh.revision()){ghosts=List.of();incoming.clear();transfer=-1;}
            state=fresh;
            if(context.client().gui.screen() instanceof ToolboxScreen screen)screen.accept(fresh.settings());
            if(packet.open())context.client().gui.setScreen(packet.compact()?new ToolContextScreen():new ToolboxScreen());
        });
        ClientPlayNetworking.registerGlobalReceiver(ToolboxPackets.Preview.TYPE,(packet,context)->{
            if(state==null||packet.revision()!=state.revision()||!state.phase().equals("preview"))return;
            if(packet.page()==0){incoming.clear();transfer=packet.revision();nextPage=0;}
            if(packet.revision()!=transfer||packet.page()!=nextPage||incoming.size()+packet.ghosts().size()>32768)return;
            incoming.addAll(packet.ghosts());nextPage++;
            if(nextPage==packet.total()){ghosts=List.copyOf(incoming);incoming.clear();}
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{state=null;ghosts=List.of();incoming.clear();transfer=-1;});
        ItemTooltipCallback.EVENT.register((stack,context,type,lines)->{
            if(stack.getItem() instanceof TerrainItems.Tool tool){
                lines.add(Component.translatable("terrain.tooltip."+tool.kind.id()));
                lines.add(Component.translatable("terrain.tooltip.settings"));
                lines.add(Component.translatable("terrain.tooltip.permission"));
            }
        });
        LevelExtractionEvents.END_EXTRACTION.register(this::extract);
        LevelRenderEvents.COLLECT_SUBMITS.register(this::submit);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,TerrainItems.id("toolbox_hud"),(g,delta)->{
            var mc=Minecraft.getInstance();if(mc.player==null||mc.gui.screen()!=null)return;
            boolean holding=mc.player.getMainHandItem().getItem() instanceof TerrainItems.Tool||mc.player.getOffhandItem().getItem() instanceof TerrainItems.Tool;
            if(state==null||!holding&&state.phase().equals("idle"))return;
            int y=mc.getWindow().getGuiScaledHeight()-105,w=mc.getWindow().getGuiScaledWidth();
            var phase=state.phase();
            Component instruction=Component.translatable("terrain.instant."+(phase.equals("preview")?(state.count()==0?"empty":completePreview()?"confirm":"loading"):phase.equals("idle")?state.tool()==ToolKind.SELECTION_WAND?"wand":state.tool()==ToolKind.TERRAIN_INSPECTOR?"inspect":"aim":"busy"),confirm.getTranslatedKeyMessage(),cancel.getTranslatedKeyMessage());
            Component details=Component.translatable("terrain.instant.controls",state.settings().radius(),smaller.getTranslatedKeyMessage(),larger.getTranslatedKeyMessage(),menu.getTranslatedKeyMessage(),cancel.getTranslatedKeyMessage());
            if(state.tool()==ToolKind.TERRAIN_INSPECTOR&&state.anchor()!=null)details=Component.translatable("terrain.inspector.result",state.height(),String.format(Locale.ROOT,"%.1f",state.slope()));
            int panel=Math.min(w-12,Math.max(mc.font.width(instruction),mc.font.width(details))+16),x=(w-panel)/2;
            g.fill(x,y-5,x+panel,y+36,0xc5101c29);
            g.text(mc.font,mc.font.plainSubstrByWidth(instruction.getString(),panel-12),x+6,y,0xff8fe4cc);
            g.text(mc.font,mc.font.plainSubstrByWidth(details.getString(),panel-12),x+6,y+12,0xffeeeeee);
            Component status=state.message().isEmpty()?Component.translatable("terrain.hud",Component.translatable("terrain.phase."+phase),state.count()):Component.translatable(state.message());
            g.text(mc.font,mc.font.plainSubstrByWidth(status.getString(),panel-12),x+6,y+24,0xffffca71);
        });
    }
    private void extract(LevelExtractionContext context){
        List<Outline> boxes=new ArrayList<>();renderedFootprint=0;var mc=Minecraft.getInstance();
        if(state==null||mc.player==null){context.levelState().setData(FRAME,List.of());return;}
        if(mc.player.getMainHandItem().getItem() instanceof TerrainItems.Tool tool&&state.phase().equals("idle")&&mc.hitResult instanceof BlockHitResult hit&&hit.getType()==HitResult.Type.BLOCK){
            var pos=hit.getBlockPos();BrushSettings settings=state.tool()==tool.kind?state.settings():BrushSettings.defaults();int r=settings.radius();
            Region region=settings.selection()&&state.a()!=null&&state.b()!=null?new Region(state.a(),state.b()):new Region(new Pos(pos.getX()-r,pos.getY(),pos.getZ()-r),new Pos(pos.getX()+r,pos.getY(),pos.getZ()+r));
            if(tool.kind==ToolKind.SELECTION_WAND)boxes.add(new Outline(new AABB(pos).inflate(.01),0xff63cfff));
            else for(int x=region.minX();x<=region.maxX();x++)for(int z=region.minZ();z<=region.maxZ();z++){
                if(!settings.includes(region,x,z))continue;
                if(settings.includes(region,x-1,z)&&x>region.minX()&&settings.includes(region,x+1,z)&&x<region.maxX()&&settings.includes(region,x,z-1)&&z>region.minZ()&&settings.includes(region,x,z+1)&&z<region.maxZ())continue;
                int y=pos.getY();
                // Follow nearby surface without loading chunks or scanning the world's full height every frame.
                for(int h=pos.getY()+32;h>=pos.getY()-32;h--)if(!mc.level.getBlockState(new net.minecraft.core.BlockPos(x,h,z)).isAir()){y=h;break;}
                boxes.add(new Outline(new AABB(x,y+.98,z,x+1,y+1.02,z+1),0xff63cfff));
            }
            renderedFootprint=boxes.size();
        }
        var camera=context.levelState().cameraRenderState;
        if(state.a()!=null&&state.b()!=null){var a=state.a();var b=state.b();
            boxes.add(new Outline(new AABB(Math.min(a.x(),b.x())-.01,Math.min(a.y(),b.y())-.01,Math.min(a.z(),b.z())-.01,
                Math.max(a.x(),b.x())+1.01,Math.max(a.y(),b.y())+1.01,Math.max(a.z(),b.z())+1.01),0xff63cfff));
        }
        int count=0;
        for(var ghost:ghosts){
            if(count>=2048)break;
            AABB box=new AABB(ghost.x()-.003,ghost.y()-.003,ghost.z()-.003,ghost.x()+1.003,ghost.y()+1.003,ghost.z()+1.003);
            if(box.getCenter().distanceToSqr(camera.pos)>64*64||!camera.cullFrustum.isVisible(box))continue;
            boxes.add(new Outline(box,ghost.kind()==0?0xffff5555:ghost.kind()==1?0xff61ed93:0xffffbd55));count++;
        }
        renderedGhosts=count;context.levelState().setData(FRAME,List.copyOf(boxes));
    }
    private void submit(LevelRenderContext context){
        var boxes=context.levelState().getDataOrDefault(FRAME,List.of());if(boxes.isEmpty())return;renderedFrames++;
        Vec3 camera=context.levelState().cameraRenderState.pos;PoseStack pose=context.poseStack();
        for(var outline:boxes){pose.pushPose();pose.translate(-camera.x,-camera.y,-camera.z);
            context.submitNodeCollector().submitShapeOutline(pose,Shapes.create(outline.box),RenderTypes.linesTranslucentNoDepthWrite(),outline.color,2f,true);
            pose.popPose();}
    }
}
