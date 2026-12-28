package me.machihatten.terrain;

import com.google.gson.Gson;
import me.machihatten.terrain.core.*;
import me.machihatten.terrain.core.TerrainEngine.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.*;

public final class ToolboxPackets {
    public static final Gson JSON=new Gson();
    public record State(ToolKind tool,BrushSettings settings,Pos a,Pos b,Pos anchor,String phase,int completed,int total,
                        int count,int undo,int redo,String message,List<String> history,int height,double slope,long revision){}
    public record Ghost(int x,int y,int z,int kind){}
    public record Action(String op,String json,long revision) implements CustomPacketPayload {
        public static final Type<Action> TYPE=new Type<>(TerrainItems.id("action"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Action> CODEC=StreamCodec.of((b,p)->{
            b.writeUtf(p.op,24);b.writeUtf(p.json,2048);b.writeLong(p.revision);
        },b->new Action(b.readUtf(24),b.readUtf(2048),b.readLong()));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record View(String json,boolean open,boolean compact) implements CustomPacketPayload {
        public static final Type<View> TYPE=new Type<>(TerrainItems.id("view"));
        public static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC=StreamCodec.of((b,p)->{
            b.writeUtf(p.json,16000);b.writeBoolean(p.open);b.writeBoolean(p.compact);
        },b->new View(b.readUtf(16000),b.readBoolean(),b.readBoolean()));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Preview(long revision,int page,int total,List<Ghost> ghosts) implements CustomPacketPayload {
        public static final Type<Preview> TYPE=new Type<>(TerrainItems.id("preview"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Preview> CODEC=StreamCodec.of((b,p)->{
            b.writeLong(p.revision);b.writeInt(p.page);b.writeInt(p.total);b.writeInt(p.ghosts.size());
            for(var g:p.ghosts){b.writeInt(g.x);b.writeInt(g.y);b.writeInt(g.z);b.writeByte(g.kind);}
        },b->{long r=b.readLong();int page=b.readInt(),total=b.readInt(),size=b.readInt();
            if(size<0||size>512||total<1||total>64||page<0||page>=total)throw new IllegalArgumentException("preview bounds");
            List<Ghost> cells=new ArrayList<>();for(int i=0;i<size;i++)cells.add(new Ghost(b.readInt(),b.readInt(),b.readInt(),b.readByte()));
            return new Preview(r,page,total,List.copyOf(cells));});
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(){
        PayloadTypeRegistry.serverboundPlay().register(Action.TYPE,Action.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(View.TYPE,View.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Preview.TYPE,Preview.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Action.TYPE,(p,c)->ToolboxService.handle(c.player(),p));
    }
    private ToolboxPackets(){}
}
