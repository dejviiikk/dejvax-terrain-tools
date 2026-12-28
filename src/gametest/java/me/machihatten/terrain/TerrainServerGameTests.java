package me.machihatten.terrain;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import me.machihatten.terrain.core.*;
import java.util.*;

public final class TerrainServerGameTests {
    @GameTest public void toolsAndCreativeTabRegisterWithoutClientClasses(GameTestHelper helper){
        helper.assertTrue(TerrainItems.ITEMS.size()==7,"Seven independent items register on dedicated server");
        for(var e:TerrainItems.ITEMS.entrySet())helper.assertTrue(BuiltInRegistries.ITEM.getKey(e.getValue()).equals(TerrainItems.id(e.getKey().id())),"Stable item identifier");
        helper.assertTrue(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(TerrainItems.TAB).equals(TerrainItems.id("terrain_toolbox")),"Dedicated creative category");
        var root=helper.getLevel().getServer().getCommands().getDispatcher().getRoot().getChild("dtt");
        helper.assertTrue(root!=null&&root.getChildren().isEmpty(),"Only optional toolbox shortcut command remains");
        helper.succeed();
    }
    @GameTest public void legacyProtectionFileLoadsFailClosed(GameTestHelper helper)throws Exception{
        var server=helper.getLevel().getServer();var file=server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data/dejvax-terrain-protections.json");
        var region=new TerrainEngine.Region(new TerrainEngine.Pos(1,60,1),new TerrainEngine.Pos(4,70,4));
        var saved=ToolboxPackets.JSON.toJson(List.of(Map.of("dimension",helper.getLevel().dimension().toString(),"region",region)));
        java.nio.file.Files.createDirectories(file.getParent());java.nio.file.Files.writeString(file,saved);
        ToolboxService.start(server);
        helper.assertTrue(java.nio.file.Files.readString(file).equals(saved),"0.1.0 protection JSON is read without rewriting");
        helper.succeed();
    }
}
