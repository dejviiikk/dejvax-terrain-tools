package me.machihatten.terrain;

import me.machihatten.terrain.client.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

/** Real mouse/keyboard input, real client renderer and integrated server, no toolbox during basic use. */
public final class InstantClientGameTest implements FabricClientGameTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void preview(ClientGameTestContext c){c.waitFor(mc->TerrainClient.completePreview(),600);check(c.computeOnClient(mc->mc.gui.screen()==null),"Basic use opened a screen");}
    private static void idle(ClientGameTestContext c){c.waitFor(mc->TerrainClient.state.phase().equals("idle"),600);}
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().create()){
            var connection=world.getConnection();connection.waitForChunksRender();
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();
                p.setGameMode(GameType.CREATIVE);server.getPlayerList().op(new net.minecraft.server.players.NameAndId(p.getGameProfile()));
                p.getAbilities().flying=true;p.onUpdateAbilities();
            });
            for(var kind:ToolKind.values()){
                world.getServer().runOnServer(server->{var p=connection.getServerPlayer();var level=p.level();
                    for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)for(int y=30;y<=100;y++)
                        level.setBlock(new BlockPos(x,y,z),y<=64?Blocks.DIRT.defaultBlockState():Blocks.AIR.defaultBlockState(),2);
                    if(kind==ToolKind.FLATTEN_TOOL||kind==ToolKind.SMOOTH_TOOL){
                        level.setBlock(new BlockPos(1,65,0),Blocks.DIRT.defaultBlockState(),2);level.setBlock(new BlockPos(1,66,0),Blocks.DIRT.defaultBlockState(),2);
                    }
                    if(kind==ToolKind.VEGETATION_TOOL){
                        level.setBlock(new BlockPos(1,65,0),Blocks.DANDELION.defaultBlockState(),2);
                        level.setBlock(new BlockPos(6,65,0),Blocks.DANDELION.defaultBlockState(),2);
                        level.setBlock(new BlockPos(-1,65,0),Blocks.BRICKS.defaultBlockState(),2);
                    }
                    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(TerrainItems.ITEMS.get(kind)));
                    p.connection.teleport(.5,67,3.5,180,50);
                });
                c.waitFor(mc->mc.player!=null&&mc.player.getMainHandItem().getItem()==TerrainItems.ITEMS.get(kind)&&TerrainClient.state!=null&&TerrainClient.state.tool()==kind,200);
                c.waitFor(mc->mc.hitResult instanceof BlockHitResult hit&&hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK,200);
                c.waitFor(mc->TerrainClient.renderedFootprint>0,200);
                c.takeScreenshot("021-"+kind.id()+"-aim");
                if(kind==ToolKind.SELECTION_WAND){
                    c.getInput().pressKey(o->o.keyAttack);c.waitTicks(4);
                    c.getInput().pressKey(o->o.keyUse);c.waitTicks(4);
                    check(c.computeOnClient(mc->TerrainClient.state.a()!=null&&TerrainClient.state.b()!=null&&mc.gui.screen()==null),"Wand requires GUI or fails corners");
                    continue;
                }
                if(kind==ToolKind.TERRAIN_INSPECTOR){
                    c.getInput().pressKey(o->o.keyUse);c.waitTicks(4);
                    check(c.computeOnClient(mc->TerrainClient.state.height()==64&&mc.gui.screen()==null),"Inspector basic use failed");
                    c.takeScreenshot("021-inspector-result");continue;
                }
                if(kind==ToolKind.RAISE_TOOL){
                    c.getInput().pressKey(TerrainClient.larger);c.waitTicks(4);
                    check(c.computeOnClient(mc->TerrainClient.state.settings().radius()==5),"Quick brush increase failed");
                    c.getInput().pressKey(TerrainClient.smaller);c.waitTicks(4);
                    check(c.computeOnClient(mc->TerrainClient.state.settings().radius()==4),"Quick brush decrease failed");
                }
                c.getInput().holdKeyFor(o->o.keyUse,30);preview(c);
                world.getServer().runOnServer(server->{var level=connection.getServerPlayer().level();
                    check(level.getBlockState(new BlockPos(0,65,0)).isAir(),"Holding use applied unconfirmed preview");
                    if(kind==ToolKind.VEGETATION_TOOL)check(level.getBlockState(new BlockPos(1,65,0)).is(Blocks.DANDELION),"Vegetation removed before confirmation");
                });
                if(kind==ToolKind.FLATTEN_TOOL)check(c.computeOnClient(mc->TerrainClient.state.settings().target())==64,"Flatten did not sample selected surface");
                if(kind==ToolKind.RAISE_TOOL||kind==ToolKind.LOWER_TOOL)check(c.computeOnClient(mc->TerrainClient.state.settings().strength())==1,"Height default is not one block");
                c.takeScreenshot("021-"+kind.id()+"-preview");
                if(kind==ToolKind.RAISE_TOOL){
                    world.getServer().runOnServer(server->connection.getServerPlayer().setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY));
                    c.waitFor(mc->mc.player.getMainHandItem().isEmpty(),200);
                }
                c.getInput().pressKey(TerrainClient.cancel);c.waitTicks(4);idle(c);
                check(c.computeOnClient(mc->TerrainClient.ghosts.isEmpty()),"Cancelled ghosts remain");
                if(kind==ToolKind.RAISE_TOOL){
                    world.getServer().runOnServer(server->connection.getServerPlayer().setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(TerrainItems.ITEMS.get(kind))));
                    c.waitFor(mc->mc.player.getMainHandItem().getItem()==TerrainItems.ITEMS.get(kind),200);
                }
                c.getInput().pressKey(o->o.keyUse);preview(c);
                int before=c.computeOnClient(mc->TerrainClient.state.undo());
                c.getInput().pressKey(TerrainClient.confirm);c.waitTicks(4);idle(c);
                check(c.computeOnClient(mc->TerrainClient.state.undo())==before+1,"Explicit keyboard confirmation failed");
                world.getServer().runOnServer(server->{var level=connection.getServerPlayer().level();
                    if(kind==ToolKind.RAISE_TOOL)check(!level.getBlockState(new BlockPos(0,65,0)).isAir()&&level.getBlockState(new BlockPos(0,66,0)).isAir(),"Raise not exactly one block");
                    if(kind==ToolKind.LOWER_TOOL)check(level.getBlockState(new BlockPos(0,64,0)).isAir()&&!level.getBlockState(new BlockPos(0,63,0)).isAir(),"Lower not exactly one block");
                    if(kind==ToolKind.FLATTEN_TOOL||kind==ToolKind.SMOOTH_TOOL)check(level.getBlockState(new BlockPos(1,66,0)).isAir(),"Automatic flatten/smooth did not remove hill");
                    if(kind==ToolKind.VEGETATION_TOOL){
                        check(level.getBlockState(new BlockPos(1,65,0)).isAir(),"Supported vegetation not removed");
                        check(level.getBlockState(new BlockPos(6,65,0)).is(Blocks.DANDELION),"Vegetation outside confirmed brush removed");
                        check(level.getBlockState(new BlockPos(-1,65,0)).is(Blocks.BRICKS),"Building removed by vegetation tool");
                    }
                });
                c.takeScreenshot("021-"+kind.id()+"-applied");
                c.getInput().pressKey(TerrainClient.undo);c.waitTicks(4);idle(c);
                check(c.computeOnClient(mc->TerrainClient.state.undo())==before,"Keyboard Undo failed");
                c.getInput().pressKey(TerrainClient.redo);c.waitTicks(4);idle(c);
                check(c.computeOnClient(mc->TerrainClient.state.undo())==before+1,"Keyboard Redo failed");
                c.getInput().pressKey(TerrainClient.undo);c.waitTicks(4);idle(c);
            }
            c.getInput().pressKey(TerrainClient.menu);c.waitFor(mc->mc.gui.screen() instanceof ToolContextScreen,200);
            c.takeScreenshot("021-small-context-menu");
            c.clickScreenButton("gui.done");
            c.getInput().holdShift();c.waitTicks(3);c.getInput().pressKey(o->o.keyUse);c.getInput().releaseShift();
            c.waitFor(mc->mc.gui.screen() instanceof ToolContextScreen,200);c.clickScreenButton("gui.done");
            c.runOnClient(mc->{mc.options.languageCode="cs_cz";mc.getLanguageManager().setSelected("cs_cz");mc.reloadResourcePacks();});
            c.waitFor(mc->net.minecraft.network.chat.Component.translatable("terrain.instant.menu").getString().equals("Nastavení nástroje")&&mc.gui.overlay()==null,400);
            c.takeScreenshot("021-czech-instant-hud");
            c.runOnClient(mc->{mc.options.languageCode="en_us";mc.getLanguageManager().setSelected("en_us");mc.reloadResourcePacks();});
            c.waitFor(mc->net.minecraft.network.chat.Component.translatable("terrain.instant.menu").getString().equals("Tool settings")&&mc.gui.overlay()==null,400);
        }
    }
}
