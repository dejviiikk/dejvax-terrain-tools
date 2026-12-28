package me.machihatten.terrain.client;

import me.machihatten.terrain.update.UpdateCheckSession;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.*;

public final class UpdateScreen extends Screen {
    private final Screen parent;
    private final ClientUpdateChecker checker;
    private Button check, notifications, download, changelog;
    public UpdateScreen(Screen parent, ClientUpdateChecker checker) {
        super(Component.translatable("terrain.update.title")); this.parent = parent; this.checker = checker;
    }
    @Override protected void init() {
        int x = Math.max(12, (width - 360) / 2), w = Math.min(360, width - 24);
        notifications = addRenderableWidget(Button.builder(Component.empty(), button -> { checker.toggleNotifications(); updateButtons(); }).bounds(x, 58, w, 20).build());
        check = addRenderableWidget(Button.builder(Component.translatable("terrain.update.check"), button -> { checker.manualCheck(); updateButtons(); }).bounds(x, 82, w, 20).build());
        download = addRenderableWidget(Button.builder(Component.translatable("terrain.update.download"), button -> open(true)).bounds(x, height - 90, w / 2 - 2, 20).build());
        changelog = addRenderableWidget(Button.builder(Component.translatable("terrain.update.changelog"), button -> open(false)).bounds(x + w / 2 + 2, height - 90, w / 2 - 2, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose()).bounds(x, height - 42, w, 20).build());
        updateButtons();
    }
    private void open(boolean jar) {
        var release = checker.session().release();
        if (release != null) defaultHandleClickEvent(new ClickEvent.OpenUrl(jar ? release.download() : release.changelog()), minecraft, this);
    }
    private void updateButtons() {
        notifications.setMessage(Component.translatable(checker.notificationsEnabled() ? "terrain.update.notifications.on" : "terrain.update.notifications.off"));
        check.active = checker.canCheck();
        download.active = changelog.active = checker.session().release() != null;
    }
    @Override public void tick() { updateButtons(); }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xee101c29);
        graphics.text(font, title, 12, 14, 0xff73e0d1);
        graphics.text(font, Component.translatable("terrain.update.installed", checker.installed()), 12, 34, 0xffeeeeee);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        String key = "terrain.update.status." + checker.session().status().name().toLowerCase(java.util.Locale.ROOT);
        Component status = Component.translatable(key, checker.session().release() == null ? "" : checker.session().release().version());
        graphics.text(font, font.plainSubstrByWidth(status.getString(), width - 24), 12, 114, 0xffffca71);
        graphics.text(font, font.plainSubstrByWidth(Component.translatable("terrain.update.manual_install").getString(), width - 24), 12, height - 62, 0xffc7dce5);
        if (checker.preferenceSaveFailed()) graphics.text(font, font.plainSubstrByWidth(Component.translatable("terrain.update.config_error").getString(), width - 24), 12, height - 12, 0xffff7777);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
