package me.machihatten.terrain;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

public final class TerrainTools implements ModInitializer {
    public static final String ID="dejvax_terrain_tools";
    @Override public void onInitialize(){
        TerrainItems.initialize();ToolboxService.initialize();ToolboxPackets.register();
        ServerLifecycleEvents.SERVER_STARTED.register(ToolboxService::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(server->ToolboxService.reset());
        ServerLifecycleEvents.SERVER_STOPPING.register(ToolboxService::stop);
        ServerTickEvents.END_SERVER_TICK.register(server->{ToolboxService.tick(server);ToolboxService.sendPages(server);});
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->ToolboxService.disconnect(handler.getPlayer().getUUID()));
        AttackBlockCallback.EVENT.register((player,level,hand,pos,face)->{
            if(player.getItemInHand(hand).getItem() instanceof TerrainItems.Tool tool){
                if(player instanceof ServerPlayer p)ToolboxService.click(p,tool.kind,pos,true);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->dispatcher.register(
            Commands.literal("dtt").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c->{
                ToolboxService.open(c.getSource().getPlayerOrException(),ToolKind.SELECTION_WAND);return 1;
            })));
    }
}
