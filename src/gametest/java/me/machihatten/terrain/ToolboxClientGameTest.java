package me.machihatten.terrain;

import com.mojang.authlib.GameProfile;
import me.machihatten.terrain.client.*;
import me.machihatten.terrain.core.*;
import me.machihatten.terrain.core.BrushSettings.*;
import me.machihatten.terrain.test.ChatMessagesAccessor;
import me.machihatten.terrain.update.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.*;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;

public final class ToolboxClientGameTest implements FabricClientGameTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static BrushSettings settings(){return new BrushSettings(2,Shape.SQUARE,1,66,0,Material.STONE,Vegetation.PLANTS,false);}
    private static void click(ServerPlayer p,ToolKind kind,BlockPos pos){
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(TerrainItems.ITEMS.get(kind)));
        var context=new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));
        check(TerrainItems.ITEMS.get(kind).useOn(context)==InteractionResult.SUCCESS,"Item did not handle useOn");
        ToolboxService.open(p,kind); // Explicitly exercise the retained advanced toolbox after targeting.
    }
    private static void action(ClientGameTestContext c,String op){c.runOnClient(mc->TerrainClient.send(op,""));c.waitTicks(3);}
    private static void configure(ClientGameTestContext c,BrushSettings settings){c.waitFor(mc->TerrainClient.state.phase().equals("idle")||TerrainClient.state.phase().equals("preview"),600);c.runOnClient(mc->TerrainClient.send("settings",ToolboxPackets.JSON.toJson(settings)));c.waitTicks(3);}
    private static void idle(ClientGameTestContext c){c.waitFor(mc->TerrainClient.state!=null&&TerrainClient.state.phase().equals("idle"),600);}
    private static void preview(ClientGameTestContext c){
        c.clickScreenButton("terrain.preview");
        c.waitFor(mc->TerrainClient.state.phase().equals("preview")&&TerrainClient.state.count()>0&&TerrainClient.ghosts.size()==TerrainClient.state.count(),600);
        c.waitTicks(3);
    }
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().create()){
            var connection=world.getConnection();connection.waitForChunksRender();
            world.getServer().runOnServer(server->{
                var p=connection.getServerPlayer();p.setGameMode(GameType.CREATIVE);
                server.getPlayerList().op(new net.minecraft.server.players.NameAndId(p.getGameProfile()));
                var level=p.level();
                for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)for(int y=30;y<=100;y++)
                    level.setBlock(new BlockPos(x,y,z),y<=64?Blocks.DIRT.defaultBlockState():Blocks.AIR.defaultBlockState(),2);
                p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(.5,68,6.5,180,48);
                check(ToolboxService.allowed(p),"Test player should be allowed");
                var denied=new ServerPlayer(server,level,new GameProfile(UUID.randomUUID(),"NoTerrainPermission"),ClientInformation.createDefault()){
                    @Override public PermissionSet permissions(){return PermissionSet.NO_PERMISSIONS;}
                    @Override public void sendSystemMessage(Component component){}
                };
                check(!ToolboxService.allowed(denied),"Non-operator should be denied");
                ToolboxService.open(denied,ToolKind.RAISE_TOOL);ToolboxService.click(denied,ToolKind.RAISE_TOOL,new BlockPos(0,64,0),false);
                ToolboxService.handle(denied,new ToolboxPackets.Action("apply","",0));
                check(level.getBlockState(new BlockPos(0,65,0)).isAir(),"Denied player changed world");
            });
            c.waitFor(mc->mc.player!=null&&mc.player.hasInfiniteMaterials(),200);
            c.runOnClient(mc->{
                var screen=new CreativeModeInventoryScreen(mc.player,mc.level.enabledFeatures(),false);mc.gui.setScreen(screen);
                check(screen.setSelectedTab(TerrainItems.TAB),"Cannot select terrain creative tab");
                var actual=TerrainItems.TAB.getDisplayItems().stream().map(ItemStack::getItem).toList();
                check(actual.equals(List.copyOf(TerrainItems.ITEMS.values()))&&actual.size()==7,"Terrain category must contain exactly seven tools");
                for(var tab:CreativeModeTabs.allTabs())if(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab).getNamespace().equals("minecraft")&&tab.getType()==CreativeModeTab.Type.CATEGORY)
                    check(tab.getDisplayItems().stream().noneMatch(s->actual.contains(s.getItem())),"Tool leaked into vanilla category");
                check(CreativeModeTabs.searchTab().getDisplayItems().stream().map(ItemStack::getItem).collect(java.util.stream.Collectors.toSet()).containsAll(actual),"Global search missing tools");
            });
            c.waitTicks(5);c.takeScreenshot("020-creative-toolbox-category");
            c.runOnClient(mc->((CreativeModeInventoryScreen)mc.gui.screen()).setSelectedTab(CreativeModeTabs.searchTab()));
            c.getInput().typeChars("dejvax_terrain_tools:");
            c.waitFor(mc->((CreativeModeInventoryScreen)mc.gui.screen()).getMenu().items.size()==7,200);c.takeScreenshot("020-global-search");
            c.runOnClient(mc->mc.gui.setScreen(null));
            world.getServer().runOnServer(server->{
                var p=connection.getServerPlayer();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(TerrainItems.ITEMS.get(ToolKind.SELECTION_WAND)));
                var result=AttackBlockCallback.EVENT.invoker().interact(p,p.level(),InteractionHand.MAIN_HAND,new BlockPos(-2,64,-2),Direction.UP);
                check(result==InteractionResult.SUCCESS,"Wand should consume left click");
                click(p,ToolKind.SELECTION_WAND,new BlockPos(2,66,2));
                ToolboxService.open(p,ToolKind.SELECTION_WAND);
            });
            c.waitFor(mc->mc.gui.screen() instanceof ToolboxScreen&&TerrainClient.state.a()!=null&&TerrainClient.state.b()!=null,200);
            c.takeScreenshot("020-selection-wand");c.clickScreenButton("terrain.protect");c.waitTicks(5);
            world.getServer().runOnServer(server->click(connection.getServerPlayer(),ToolKind.RAISE_TOOL,new BlockPos(0,64,0)));
            c.waitFor(mc->TerrainClient.state.tool()==ToolKind.RAISE_TOOL,200);configure(c,settings());
            c.clickScreenButton("terrain.preview");c.waitFor(mc->TerrainClient.state.phase().equals("preview"),600);
            check(c.computeOnClient(mc->TerrainClient.state.count())==0,"Protected selection should suppress brush edits");
            c.takeScreenshot("020-protected-area");
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(TerrainItems.ITEMS.get(ToolKind.SELECTION_WAND)));ToolboxService.open(p,ToolKind.SELECTION_WAND);});
            c.waitFor(mc->TerrainClient.state.tool()==ToolKind.SELECTION_WAND,200);c.clickScreenButton("terrain.unprotect");c.waitTicks(5);
            for(var kind:List.of(ToolKind.FLATTEN_TOOL,ToolKind.RAISE_TOOL,ToolKind.LOWER_TOOL,ToolKind.SMOOTH_TOOL,ToolKind.VEGETATION_TOOL)){
                world.getServer().runOnServer(server->{
                    var p=connection.getServerPlayer();
                    if(kind==ToolKind.SMOOTH_TOOL){p.level().setBlock(new BlockPos(0,65,0),Blocks.DIRT.defaultBlockState(),2);p.level().setBlock(new BlockPos(0,66,0),Blocks.DIRT.defaultBlockState(),2);}
                    if(kind==ToolKind.VEGETATION_TOOL)p.level().setBlock(new BlockPos(0,65,0),Blocks.DANDELION.defaultBlockState(),2);
                    click(p,kind,new BlockPos(0,64,0));
                });
                c.waitFor(mc->TerrainClient.state.tool()==kind&&mc.gui.screen() instanceof ToolboxScreen,200);
                var config=kind==ToolKind.SMOOTH_TOOL||kind==ToolKind.FLATTEN_TOOL||kind==ToolKind.VEGETATION_TOOL?new BrushSettings(2,Shape.SQUARE,100,66,0,Material.STONE,Vegetation.PLANTS,false):settings();
                configure(c,config);
                if(kind==ToolKind.FLATTEN_TOOL){
                    c.runOnClient(mc->mc.gui.screen().children().stream().filter(w->w instanceof EditBox).map(w->(EditBox)w).findFirst().orElseThrow().setValue("66"));
                    c.clickScreenButton("terrain.target.save");c.waitTicks(3);
                    check(c.computeOnClient(mc->TerrainClient.state.settings().target())==66,"Target height GUI did not save");
                    c.clickScreenButton("Shape: Square");c.waitTicks(3);
                    check(c.computeOnClient(mc->TerrainClient.state.settings().shape())==Shape.CIRCLE,"Circle GUI setting failed");
                    c.clickScreenButton("Shape: Circle");c.waitTicks(3);
                    check(c.computeOnClient(mc->TerrainClient.state.settings().shape())==Shape.DIAMOND,"Diamond GUI setting failed");
                    c.clickScreenButton("Shape: Diamond");c.waitTicks(3);
                    c.clickScreenButton("Mode: Brush");c.waitTicks(3);
                    check(c.computeOnClient(mc->TerrainClient.state.settings().selection()),"Selected area GUI setting failed");
                    c.clickScreenButton("Mode: Selected area");c.waitTicks(3);
                }
                preview(c);c.takeScreenshot("020-"+kind.id()+"-preview");
                world.getServer().runOnServer(server->{
                    var level=connection.getServerPlayer().level();
                    check(level.getBlockState(new BlockPos(1,65,1)).isAir(),"Preview wrote world blocks");
                });
                c.runOnClient(mc->mc.gui.setScreen(null));
                c.waitFor(mc->TerrainClient.renderedFrames>0&&TerrainClient.renderedGhosts>0,200);c.takeScreenshot("020-"+kind.id()+"-world-overlay");
                world.getServer().runOnServer(server->{var p=connection.getServerPlayer();ToolboxService.open(p,kind);});
                c.waitFor(mc->mc.gui.screen() instanceof ToolboxScreen,200);c.waitTicks(3);
                c.clickScreenButton("terrain.apply");c.waitTicks(3);idle(c);
                check(c.computeOnClient(mc->TerrainClient.state.undo())>0,"Operation did not reach history");
                world.getServer().runOnServer(server->{var level=connection.getServerPlayer().level();
                    if(kind==ToolKind.FLATTEN_TOOL)check(level.getBlockState(new BlockPos(1,66,1)).is(Blocks.STONE),"Flatten target height not applied");
                    if(kind==ToolKind.RAISE_TOOL)check(level.getBlockState(new BlockPos(1,65,1)).is(Blocks.STONE),"Raise height not applied");
                    if(kind==ToolKind.LOWER_TOOL)check(level.getBlockState(new BlockPos(1,63,1)).is(Blocks.STONE)&&level.getBlockState(new BlockPos(1,64,1)).isAir(),"Lower height not applied");
                });
                c.takeScreenshot("020-"+kind.id()+"-applied");
                c.clickScreenButton("terrain.undo");c.waitTicks(3);idle(c);
                c.clickScreenButton("terrain.redo");c.waitTicks(3);idle(c);
                c.clickScreenButton("terrain.undo");c.waitTicks(3);idle(c);
                world.getServer().runOnServer(server->{
                    var level=connection.getServerPlayer().level();
                    check(level.getBlockState(new BlockPos(1,64,1)).is(Blocks.DIRT),"Undo did not restore original surface");
                    if(kind==ToolKind.SMOOTH_TOOL){check(level.getBlockState(new BlockPos(0,66,0)).is(Blocks.DIRT),"Undo failed hill restore");level.setBlock(new BlockPos(0,65,0),Blocks.AIR.defaultBlockState(),2);level.setBlock(new BlockPos(0,66,0),Blocks.AIR.defaultBlockState(),2);}
                    if(kind==ToolKind.VEGETATION_TOOL){check(level.getBlockState(new BlockPos(0,65,0)).is(Blocks.DANDELION),"Undo failed vegetation restore");level.setBlock(new BlockPos(0,65,0),Blocks.AIR.defaultBlockState(),2);}
                });
            }
            world.getServer().runOnServer(server->click(connection.getServerPlayer(),ToolKind.TERRAIN_INSPECTOR,new BlockPos(0,64,0)));
            c.waitFor(mc->TerrainClient.state.tool()==ToolKind.TERRAIN_INSPECTOR,200);
            check(c.computeOnClient(mc->TerrainClient.state.height())==64,"Inspector height wrong");
            check(c.computeOnClient(mc->TerrainClient.state.slope())==0,"Inspector slope wrong");c.takeScreenshot("020-terrain-inspector");
            world.getServer().runOnServer(server->{
                var p=connection.getServerPlayer();p.level().setBlock(new BlockPos(0,65,0),Blocks.CHEST.defaultBlockState(),2);
                click(p,ToolKind.RAISE_TOOL,new BlockPos(1,64,0));
            });
            c.waitFor(mc->TerrainClient.state.tool()==ToolKind.RAISE_TOOL,200);configure(c,settings());preview(c);
            check(c.computeOnClient(mc->TerrainClient.ghosts.stream().noneMatch(g->g.x()==0&&g.z()==0)),"Container column was in preview");
            action(c,"cancel");idle(c);check(c.computeOnClient(mc->TerrainClient.ghosts.isEmpty()),"Cancelled ghosts remain");
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();p.level().setBlock(new BlockPos(0,65,0),Blocks.AIR.defaultBlockState(),2);});
            preview(c);
            world.getServer().runOnServer(server->connection.getServerPlayer().level().setBlock(new BlockPos(1,65,1),Blocks.STONE.defaultBlockState(),2));
            c.clickScreenButton("terrain.apply");c.waitTicks(3);idle(c);
            check(c.computeOnClient(mc->TerrainClient.state.message()).equals("terrain.error.stale"),"Stale preview should be rejected");
            c.takeScreenshot("020-stale-preview-rejected");
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();var level=p.level();
                level.setBlock(new BlockPos(1,65,1),Blocks.AIR.defaultBlockState(),2);
                level.setBlock(new BlockPos(-2,64,-2),Blocks.WATER.defaultBlockState(),2);
                level.setBlock(new BlockPos(2,50,2),Blocks.AIR.defaultBlockState(),2);
                level.setBlock(new BlockPos(2,65,-2),Blocks.BRICKS.defaultBlockState(),2);
                click(p,ToolKind.RAISE_TOOL,new BlockPos(0,64,0));
            });
            c.waitTicks(4);configure(c,settings());preview(c);
            check(c.computeOnClient(mc->TerrainClient.ghosts.stream().noneMatch(g->g.x()==-2&&g.z()==-2||g.x()==2&&g.z()==2||g.x()==2&&g.z()==-2)),"Water, cave or building was not protected");
            c.takeScreenshot("020-water-cave-building-protection");action(c,"cancel");idle(c);
            world.getServer().runOnServer(server->{var level=connection.getServerPlayer().level();
                level.setBlock(new BlockPos(-2,64,-2),Blocks.DIRT.defaultBlockState(),2);
                level.setBlock(new BlockPos(2,50,2),Blocks.DIRT.defaultBlockState(),2);
                level.setBlock(new BlockPos(2,65,-2),Blocks.AIR.defaultBlockState(),2);
            });
            configure(c,new BrushSettings(6,Shape.SQUARE,100,64,0,Material.STONE,Vegetation.PLANTS,false));preview(c);
            check(c.computeOnClient(mc->TerrainClient.state.count())>5000,"Large operation fixture did not exceed a single batch");
            c.clickScreenButton("terrain.apply");
            c.waitFor(mc->TerrainClient.state.phase().equals("applying")&&TerrainClient.state.completed()>0&&TerrainClient.state.completed()<TerrainClient.state.total(),600);
            c.takeScreenshot("020-batched-operation-progress");c.clickScreenButton("terrain.cancel");c.waitTicks(3);idle(c);
            world.getServer().runOnServer(server->{var level=connection.getServerPlayer().level();
                for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++)for(int y=65;y<=96;y++)check(level.getBlockState(new BlockPos(x,y,z)).isAir(),"Cancel did not restore partial batch");
            });
            c.takeScreenshot("020-cancelled-batch-restored");
            preview(c);c.clickScreenButton("terrain.apply");
            c.waitFor(mc->TerrainClient.state.phase().equals("applying")&&TerrainClient.state.completed()>0,600);
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();server.getPlayerList().deop(new net.minecraft.server.players.NameAndId(p.getGameProfile()));check(!ToolboxService.allowed(p),"Permission revocation fixture failed");});
            c.waitTicks(3);idle(c);
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();
                check(p.level().getBlockState(new BlockPos(0,65,0)).isAir(),"Permission revoke did not rollback");
                server.getPlayerList().op(new net.minecraft.server.players.NameAndId(p.getGameProfile()));
            });
            c.takeScreenshot("020-revoked-permission-restored");
            updateScenario(c);
            c.runOnClient(mc->mc.gui.setScreen(new ToolboxScreen()));configure(c,settings());preview(c);
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();p.teleportTo(server.getLevel(Level.NETHER),.5,90,.5,Set.of(),180,0,false);});
            c.waitFor(mc->mc.level!=null&&mc.level.dimension().equals(Level.NETHER)&&TerrainClient.state.tool()==ToolKind.RAISE_TOOL&&TerrainClient.state.a()==null&&TerrainClient.ghosts.isEmpty(),1000);
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();p.teleportTo(server.overworld(),.5,68,6.5,Set.of(),180,48,false);});
            c.waitFor(mc->mc.level!=null&&mc.level.dimension().equals(Level.OVERWORLD),1000);
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();ToolboxService.open(p,ToolKind.RAISE_TOOL);});
            c.waitFor(mc->TerrainClient.state.tool()==ToolKind.RAISE_TOOL&&mc.gui.screen() instanceof ToolboxScreen,200);
            c.runOnClient(mc->{mc.options.languageCode="cs_cz";mc.getLanguageManager().setSelected("cs_cz");mc.reloadResourcePacks();});
            c.waitFor(mc->Component.translatable("terrain.preview").getString().equals("Vytvořit náhled"),400);
            c.waitFor(mc->mc.gui.overlay()==null,400);
            c.runOnClient(mc->mc.gui.setScreen(new ToolboxScreen()));c.waitTicks(5);c.takeScreenshot("020-czech-toolbox");
            c.runOnClient(mc->mc.gui.setScreen(null));
        }catch(Exception e){throw new RuntimeException(e);}
    }
    private static void updateScenario(ClientGameTestContext c)throws Exception{
        Path config=Files.createTempDirectory("terrain-update-test-").resolve("client.json");
        AtomicInteger requests=new AtomicInteger();AtomicReference<ClientUpdateChecker> checker=new AtomicReference<>();
        String catalog="{\"schemaVersion\":1,\"mods\":[{\"modId\":\"dejvax_terrain_tools\",\"repository\":\"dejviiikk/dejvax-terrain-tools\",\"releases\":[{\"version\":\"0.3.0-alpha\",\"channel\":\"ALPHA\",\"minecraftVersions\":[\"26.3\"],\"loader\":\"fabric\",\"loaderVersions\":[\">=0.20.1\"],\"environment\":\"*\",\"downloadUrl\":\"https://github.com/dejviiikk/dejvax-terrain-tools/releases/download/v0.3.0-alpha/mod.jar\",\"changelogUrl\":\"https://github.com/dejviiikk/dejvax-terrain-tools/releases/tag/v0.3.0-alpha\"}]}]}";
        c.runOnClient(mc->{
            var instance=new ClientUpdateChecker(config,"0.2.0-alpha","26.3","0.20.1",()->{
                check(!net.minecraft.client.Minecraft.getInstance().isSameThread(),"Update check ran on client thread");requests.incrementAndGet();return catalog;
            });checker.set(instance);instance.joinedWorld();
        });
        c.waitFor(mc->checker.get().session().status()==UpdateCheckSession.Status.AVAILABLE,200);
        c.runOnClient(mc->{
            var instance=checker.get();instance.tick(mc);instance.tick(mc);instance.joinedWorld();instance.manualCheck();instance.tick(mc);
            var notices=((ChatMessagesAccessor)mc.gui.hud.getChat()).terrain$messages().stream().filter(m->m.content().getString().startsWith("[Dejvax Terrain Tools]")).toList();
            check(notices.size()==1,"Expected one update notice per session");
            List<ClickEvent> links=new ArrayList<>();notices.getFirst().content().visit((style,text)->{if(style.getClickEvent()!=null)links.add(style.getClickEvent());return Optional.empty();},Style.EMPTY);
            check(links.size()==2&&links.stream().allMatch(e->e instanceof ClickEvent.OpenUrl),"Update links are not clickable HTTPS links");
            check(requests.get()==1,"Update requests repeated inside cooldown");
            mc.gui.setScreen(new UpdateScreen(null,instance));
        });
        c.waitTicks(4);c.takeScreenshot("020-update-available");
        c.runOnClient(mc->{mc.options.chatLinks().set(true);mc.options.chatLinksPrompt().set(true);});
        c.clickScreenButton("terrain.update.download");c.waitFor(mc->mc.gui.screen().getClass().getSimpleName().equals("ConfirmLinkScreen"),100);
        c.takeScreenshot("020-download-link-confirmation");c.clickScreenButton("gui.no");
        c.waitFor(mc->mc.gui.screen() instanceof UpdateScreen,100);c.clickScreenButton("terrain.update.notifications.on");
        check(!new UpdatePreferences(config).enabled(),"Update disable did not persist");
        c.runOnClient(mc->checker.get().manualCheck());check(requests.get()==1,"Disabled checker made request");
        Files.deleteIfExists(config);Files.deleteIfExists(config.getParent());
    }
}
