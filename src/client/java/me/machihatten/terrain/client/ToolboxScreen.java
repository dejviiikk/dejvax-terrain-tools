package me.machihatten.terrain.client;

import me.machihatten.terrain.*;
import me.machihatten.terrain.core.BrushSettings;
import me.machihatten.terrain.core.BrushSettings.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.Locale;

public final class ToolboxScreen extends Screen {
    private BrushSettings draft;
    private Button preview,apply,undo,redo;
    private EditBox target;
    private boolean history;
    public ToolboxScreen(){super(Component.translatable("terrain.toolbox"));draft=TerrainClient.state==null?BrushSettings.defaults():TerrainClient.state.settings();}
    public void accept(BrushSettings settings){if(!draft.equals(settings)){draft=settings;rebuildWidgets();}}
    private void button(String key,int x,int y,int w,Runnable action){addRenderableWidget(Button.builder(Component.translatable(key),b->action.run()).bounds(x,y,w,20).build());}
    private Button action(String key,String op,int x,int y,int w){return addRenderableWidget(Button.builder(Component.translatable(key),b->TerrainClient.send(op,"")).bounds(x,y,w,20).build());}
    private void change(int radius,Shape shape,int strength,int height,int blend,Material material,Vegetation vegetation,boolean selection){
        draft=new BrushSettings(radius,shape,strength,height,blend,material,vegetation,selection);
        TerrainClient.send("settings",ToolboxPackets.JSON.toJson(draft));rebuildWidgets();
    }
    private static <T> T next(T[] values,T value){return values[(java.util.Arrays.asList(values).indexOf(value)+1)%values.length];}
    private void cycle(String key,String value,int x,int y,int w,Runnable action){
        var b=addRenderableWidget(Button.builder(Component.translatable(key,Component.translatable(value)),button->action.run()).bounds(x,y,w,20).build());
        b.setTooltip(Tooltip.create(Component.translatable(key+".tip")));
    }
    @Override protected void init(){
        var s=TerrainClient.state;if(s==null)return;
        int x=Math.max(10,(width-460)/2),w=Math.min(460,width-20),col=(w-8)/2,y=44;
        if(history){
            action("terrain.undo","undo",x,y,col);action("terrain.redo","redo",x+col+8,y,col);
            button("gui.back",x,height-34,w,()->{history=false;rebuildWidgets();});return;
        }
        if(s.tool()==ToolKind.SELECTION_WAND){
            action("terrain.selection.first","first",x,y,col);action("terrain.selection.second","second",x+col+8,y,col);
            action("terrain.protect","protect",x,y+26,col);action("terrain.unprotect","unprotect",x+col+8,y+26,col);
            action("terrain.selection.clear","clear_selection",x,y+52,w);
        }else if(s.tool()==ToolKind.TERRAIN_INSPECTOR){
            step("terrain.radius",draft.radius(),1,31,1,x,y,w,v->change(v,draft.shape(),draft.strength(),draft.target(),draft.blend(),draft.material(),draft.vegetation(),draft.selection()));
            action("terrain.inspect","inspect",x,y+26,w);
        }else{
            cycle("terrain.source",draft.selection()?"terrain.source.selection":"terrain.source.brush",x,y,col,()->change(draft.radius(),draft.shape(),draft.strength(),draft.target(),draft.blend(),draft.material(),draft.vegetation(),!draft.selection()));
            cycle("terrain.shape","terrain.shape."+draft.shape().name().toLowerCase(Locale.ROOT),x+col+8,y,col,()->change(draft.radius(),next(Shape.values(),draft.shape()),draft.strength(),draft.target(),draft.blend(),draft.material(),draft.vegetation(),draft.selection()));
            step("terrain.radius",draft.radius(),1,31,1,x,y+22,col,v->change(v,draft.shape(),draft.strength(),draft.target(),draft.blend(),draft.material(),draft.vegetation(),draft.selection()));
            step("terrain.strength",draft.strength(),1,100,10,x+col+8,y+22,col,v->change(draft.radius(),draft.shape(),v,draft.target(),draft.blend(),draft.material(),draft.vegetation(),draft.selection()));
            cycle("terrain.material","terrain.material."+draft.material().name().toLowerCase(Locale.ROOT),x,y+44,col,()->change(draft.radius(),draft.shape(),draft.strength(),draft.target(),draft.blend(),next(Material.values(),draft.material()),draft.vegetation(),draft.selection()));
            step("terrain.blend",draft.blend(),0,16,1,x+col+8,y+44,col,v->change(draft.radius(),draft.shape(),draft.strength(),draft.target(),v,draft.material(),draft.vegetation(),draft.selection()));
            if(s.tool()==ToolKind.FLATTEN_TOOL){
                target=addRenderableWidget(new EditBox(font,x,y+66,col,20,Component.translatable("terrain.target")));target.setValue(Integer.toString(draft.target()));
                target.setTooltip(Tooltip.create(Component.translatable("terrain.target")));
                button("terrain.target.save",x+col+8,y+66,col,()->{
                    try{int v=Integer.parseInt(target.getValue());if(v< -2048||v>2048)return;change(draft.radius(),draft.shape(),draft.strength(),v,draft.blend(),draft.material(),draft.vegetation(),draft.selection());}
                    catch(NumberFormatException ignored){}
                });
            }else if(s.tool()==ToolKind.VEGETATION_TOOL){
                cycle("terrain.vegetation","terrain.vegetation."+draft.vegetation().name().toLowerCase(Locale.ROOT),x,y+66,w,()->change(draft.radius(),draft.shape(),draft.strength(),draft.target(),draft.blend(),draft.material(),next(Vegetation.values(),draft.vegetation()),draft.selection()));
            }else if(s.tool()==ToolKind.TERRAIN_INSPECTOR)action("terrain.inspect","inspect",x,y+74,w);
            else action("terrain.paint","paint",x,y+66,w);
        }
        int bottom=height-76;
        preview=action("terrain.preview","preview",x,bottom,col);
        apply=action("terrain.apply","apply",x+col+8,bottom,col);
        undo=action("terrain.undo","undo",x,bottom+22,(w-18)/4);
        redo=action("terrain.redo","redo",x+(w-18)/4+6,bottom+22,(w-18)/4);
        action("terrain.cancel","cancel",x+2*((w-18)/4+6),bottom+22,(w-18)/4);
        button("terrain.history",x+3*((w-18)/4+6),bottom+22,(w-18)/4,()->{history=true;rebuildWidgets();});
        button("terrain.update.title",x,height-30,col,()->minecraft.gui.setScreen(new UpdateScreen(this,ClientUpdateChecker.INSTANCE)));
        button("gui.done",x+col+8,height-30,col,this::onClose);tick();
    }
    private void step(String key,int value,int min,int max,int amount,int x,int y,int w,java.util.function.IntConsumer update){
        addRenderableWidget(Button.builder(Component.translatable(key,value),b->{}).bounds(x,y,w-48,20).build());
        addRenderableWidget(Button.builder(Component.literal("−"),b->update.accept(Math.max(min,value-amount))).bounds(x+w-46,y,22,20).build());
        addRenderableWidget(Button.builder(Component.literal("+"),b->update.accept(Math.min(max,value+amount))).bounds(x+w-22,y,22,20).build());
    }
    @Override public void tick(){
        var s=TerrainClient.state;if(s==null)return;
        boolean busy=!s.phase().equals("idle")&&!s.phase().equals("preview");
        if(preview!=null){preview.active=!busy&&s.tool().mode!=null;apply.active=!busy&&s.phase().equals("preview")&&s.count()>0&&TerrainClient.ghosts.size()==s.count();undo.active=!busy&&s.undo()>0;redo.active=!busy&&s.redo()>0;}
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xf0101c29);g.fill(0,0,width,26,0xff21453f);
        g.text(font,title,12,9,0xff8fe4cc);var s=TerrainClient.state;
        if(s!=null){
            g.text(font,Component.translatable("item.dejvax_terrain_tools."+s.tool().id()),12,32,0xffffffff);
            if(history){int y=82;for(String line:s.history()){String[] parts=line.split(":");g.text(font,Component.translatable("terrain.history.entry",Component.translatable("terrain."+parts[0]),parts.length>1?parts[1]:""),12,y,0xffdde7e0);y+=14;}}
            else{
                int y=height-104;
                if(s.tool()==ToolKind.SELECTION_WAND){
                    g.text(font,"A: "+(s.a()==null?"—":s.a().x()+", "+s.a().y()+", "+s.a().z())+"   B: "+(s.b()==null?"—":s.b().x()+", "+s.b().y()+", "+s.b().z()),12,120,0xffc7dce5);
                }
                if(s.tool()==ToolKind.TERRAIN_INSPECTOR)g.text(font,Component.translatable("terrain.inspector.result",s.height(),String.format(Locale.ROOT,"%.1f",s.slope())),12,y,0xff8fe4cc);
                else g.text(font,Component.translatable("terrain.hud",Component.translatable("terrain.phase."+s.phase()),s.count()),12,y,0xff8fe4cc);
                g.text(font,Component.translatable("terrain.legend"),12,y+12,0xffc7dce5);
                if(s.total()>0){int progress=(int)((width-24)*s.completed()/(double)s.total());g.fill(12,y+23,width-12,y+26,0xff33443e);g.fill(12,y+23,12+progress,y+26,0xff6bddb1);}
            }
            if(!s.message().isEmpty())g.text(font,font.plainSubstrByWidth(Component.translatable(s.message()).getString(),width-24),12,height-10,0xffffca71);
        }
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public boolean isPauseScreen(){return false;}
}
