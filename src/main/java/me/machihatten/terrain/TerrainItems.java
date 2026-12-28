package me.machihatten.terrain;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import java.util.*;

public final class TerrainItems {
    public static final Map<ToolKind,Item> ITEMS=new LinkedHashMap<>();
    public static CreativeModeTab TAB;
    public static Identifier id(String path){return Identifier.fromNamespaceAndPath(TerrainTools.ID,path);}
    public static void initialize(){
        for(var kind:ToolKind.values()){
            var key=ResourceKey.create(Registries.ITEM,id(kind.id()));
            var props=new Item.Properties().setId(key).stacksTo(1);
            ITEMS.put(kind,Registry.register(BuiltInRegistries.ITEM,key,new Tool(props,kind)));
        }
        TAB=Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,id("terrain_toolbox"),FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.dejvax_terrain_tools"))
            .icon(()->new ItemStack(ITEMS.get(ToolKind.SELECTION_WAND)))
            .displayItems((parameters,output)->ITEMS.values().forEach(output::accept)).build());
    }
    public static final class Tool extends Item {
        public final ToolKind kind;
        Tool(Properties props,ToolKind kind){super(props);this.kind=kind;}
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
            if(player instanceof ServerPlayer p){
                if(p.isShiftKeyDown())ToolboxService.context(p,kind);
                else ToolboxService.handle(p,new ToolboxPackets.Action("refresh","",0));
            }
            return InteractionResult.SUCCESS;
        }
        @Override public InteractionResult useOn(UseOnContext context){
            if(context.getPlayer() instanceof ServerPlayer p){
                if(p.isShiftKeyDown())ToolboxService.context(p,kind);
                else ToolboxService.click(p,kind,context.getClickedPos(),false);
            }
            return InteractionResult.SUCCESS;
        }
    }
    private TerrainItems(){}
}
