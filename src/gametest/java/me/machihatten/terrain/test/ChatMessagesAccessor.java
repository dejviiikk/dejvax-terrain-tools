package me.machihatten.terrain.test;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.List;
@Mixin(ChatComponent.class)
public interface ChatMessagesAccessor {
    @Accessor("allMessages") List<GuiMessage> terrain$messages();
}
