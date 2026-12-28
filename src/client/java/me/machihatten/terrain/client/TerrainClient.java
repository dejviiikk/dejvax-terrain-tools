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
    public static void send(String op,String json){
        if(ClientPlayNetworking.canSend(ToolboxPackets.Action.TYPE))ClientPlayNetworking.send(new ToolboxPackets.Action(op,json,state==null?0:state.revision()));
    }
    @Override public void onInitializeClient(){
        ClientUpdateChecker.initialize();
        ClientPlayNetworking.registerGlobalReceiver(ToolboxPackets.View.TYPE,(packet,context)->{
            var fresh=ToolboxPackets.JSON.fromJson(packet.json(),ToolboxPackets.State.class);
            if(fresh==null)return;
            if(state==null||state.revision()!=fresh.revision()){ghosts=List.of();incoming.clear();transfer=-1;}
            state=fresh;
            if(context.client().gui.screen() instanceof ToolboxScreen screen)screen.accept(fresh.settings());
            if(packet.open())context.client().gui.setScreen(new ToolboxScreen());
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
            if(state==null)return;var mc=Minecraft.getInstance();if(mc.player==null)return;
            boolean holding=mc.player.getMainHandItem().getItem() instanceof TerrainItems.Tool||mc.player.getOffhandItem().getItem() instanceof TerrainItems.Tool;
            if(!holding&&state.phase().equals("idle"))return;
            int y=mc.getWindow().getGuiScaledHeight()-86;
            g.fill(6,y-5,Math.min(mc.getWindow().getGuiScaledWidth()-6,360),y+34,0xb5101c29);
            g.text(mc.font,Component.translatable("terrain.hud",Component.translatable("terrain.phase."+state.phase()),state.count()),12,y,0xff8fe4cc);
            g.text(mc.font,Component.translatable("terrain.legend"),12,y+12,0xffeeeeee);
            if(state.total()>0)g.text(mc.font,Component.translatable("terrain.progress",state.completed(),state.total()),12,y+24,0xffffca71);
        });
    }
    private void extract(LevelExtractionContext context){
        List<Outline> boxes=new ArrayList<>();if(state==null){context.levelState().setData(FRAME,List.of());return;}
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
