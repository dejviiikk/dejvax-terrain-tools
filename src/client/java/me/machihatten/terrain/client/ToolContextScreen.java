package me.machihatten.terrain.client;

import me.machihatten.terrain.*;
import me.machihatten.terrain.core.BrushSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Small, optional settings panel. Preview and confirmation remain available in the world. */
public final class ToolContextScreen extends Screen {
    private int x,y,w;
    public ToolContextScreen(){super(Component.translatable("terrain.instant.menu"));}
    private void button(String key,int row,int column,Runnable run){
        addRenderableWidget(Button.builder(Component.translatable(key),b->run.run()).bounds(x+10+column*(w/2),y+30+row*22,w/2-20,20).build());
    }
    @Override protected void init(){
        w=Math.min(260,width-20);x=(width-w)/2;y=Math.max(4,(height-204)/2);
        var s=TerrainClient.state;if(s==null)return;
        button("terrain.instant.smaller",0,0,()->resize(-1));button("terrain.instant.larger",0,1,()->resize(1));
        if(s.tool()==ToolKind.SELECTION_WAND){
            button("terrain.protect",1,0,()->TerrainClient.send("protect",""));button("terrain.unprotect",1,1,()->TerrainClient.send("unprotect",""));
            button("terrain.selection.clear",2,0,()->TerrainClient.send("clear_selection",""));
        }else if(s.tool().mode!=null){
            button("terrain.instant.brush",1,0,()->source(false));button("terrain.source.selection",1,1,()->source(true));
            if(s.tool()==ToolKind.VEGETATION_TOOL){
                button("terrain.vegetation.plants",2,0,()->vegetation(BrushSettings.Vegetation.PLANTS));
                button("terrain.vegetation.all",2,1,()->vegetation(BrushSettings.Vegetation.ALL));
            }else if(s.tool()==ToolKind.RAISE_TOOL||s.tool()==ToolKind.LOWER_TOOL){
                var amount=addRenderableWidget(new EditBox(font,x+10,y+74,w/2-20,20,Component.translatable("terrain.instant.amount")));
                amount.setValue(Integer.toString(1+(s.settings().strength()-1)*31/99));
                button("terrain.instant.amount",2,1,()->{
                    try{int n=Integer.parseInt(amount.getValue());if(n<1||n>32)return;var b=TerrainClient.state.settings();
                        save(new BrushSettings(b.radius(),b.shape(),n==1?1:(int)Math.ceil((n-1)*99.0/31)+1,b.target(),b.blend(),b.material(),b.vegetation(),b.selection()));
                    }catch(NumberFormatException ignored){}
                });
            }else button("terrain.instant.automatic",2,0,()->{});
        }
        button("terrain.undo",3,0,()->TerrainClient.send("undo",""));button("terrain.redo",3,1,()->TerrainClient.send("redo",""));
        button("terrain.cancel",4,0,()->TerrainClient.send("cancel",""));button("terrain.update.title",4,1,()->minecraft.gui.setScreen(new UpdateScreen(this,ClientUpdateChecker.INSTANCE)));
        button("gui.done",6,0,this::onClose);
    }
    private void resize(int delta){TerrainClient.send("resize",Integer.toString(delta));}
    private void save(BrushSettings settings){TerrainClient.send("settings",ToolboxPackets.JSON.toJson(settings));}
    private void source(boolean selection){var b=TerrainClient.state.settings();save(new BrushSettings(b.radius(),b.shape(),b.strength(),b.target(),b.blend(),b.material(),b.vegetation(),selection));}
    private void vegetation(BrushSettings.Vegetation value){var b=TerrainClient.state.settings();save(new BrushSettings(b.radius(),b.shape(),b.strength(),b.target(),b.blend(),b.material(),value,b.selection()));}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(x,y,x+w,y+204,0xed101c29);g.text(font,title,x+10,y+10,0xff8fe4cc);
        if(TerrainClient.state!=null){var s=TerrainClient.state;
            g.text(font,Component.translatable("terrain.radius",s.settings().radius()),x+10,y+145,0xffffffff);
            var message=s.message().isEmpty()?Component.translatable("terrain.phase."+s.phase()):Component.translatable(s.message());
            g.text(font,font.plainSubstrByWidth(message.getString(),w-20),x+10,y+190,0xffffca71);
        }
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public boolean isPauseScreen(){return false;}
}
