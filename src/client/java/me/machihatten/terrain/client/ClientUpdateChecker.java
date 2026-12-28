package me.machihatten.terrain.client;

import me.machihatten.terrain.TerrainTools;
import me.machihatten.terrain.update.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.*;
import java.nio.file.Path;
import java.util.concurrent.*;

/** Local client only: a daemon performs HTTP; UI and notification state stay on the client thread. */
public final class ClientUpdateChecker {
    @FunctionalInterface public interface Fetcher { String fetch() throws Exception; }
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Dejvax Terrain Tools update check"); thread.setDaemon(true); return thread;
    });
    public static ClientUpdateChecker INSTANCE;
    private final String installed, minecraftVersion, loaderVersion;
    private final Fetcher fetcher;
    private final UpdatePreferences preferences;
    private final UpdateCheckSession session = new UpdateCheckSession();
    private boolean preferenceSaveFailed;
    private long nextManualCheck;

    public ClientUpdateChecker(Path config, String installed, String minecraftVersion, String loaderVersion, Fetcher fetcher) {
        this.installed = installed; this.minecraftVersion = minecraftVersion; this.loaderVersion = loaderVersion;
        this.fetcher = fetcher; this.preferences = new UpdatePreferences(config);
    }
    public static void initialize() {
        FabricLoader loader = FabricLoader.getInstance();
        INSTANCE = new ClientUpdateChecker(loader.getConfigDir().resolve("dejvax-terrain-tools-client.json"),
            version(TerrainTools.ID), version("minecraft"), version("fabricloader"), UpdateHttpClient::fetch);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> INSTANCE.joinedWorld());
        ClientTickEvents.END_CLIENT_TICK.register(client -> INSTANCE.tick(client));
    }
    private static String version(String mod) { return FabricLoader.getInstance().getModContainer(mod).orElseThrow().getMetadata().getVersion().getFriendlyString(); }
    public String installed() { return installed; }
    public UpdateCheckSession session() { return session; }
    public boolean notificationsEnabled() { return preferences.enabled(); }
    public boolean preferenceSaveFailed() { return preferenceSaveFailed; }
    public boolean canCheck() { return preferences.enabled() && session.status()!=UpdateCheckSession.Status.CHECKING && System.nanoTime()>=nextManualCheck; }
    public void toggleNotifications() {
        try { preferences.setEnabled(!preferences.enabled()); preferenceSaveFailed = false; }
        catch (java.io.IOException e) { preferenceSaveFailed = true; }
        if (Minecraft.getInstance().level != null) joinedWorld();
    }
    public void joinedWorld() { if (session.beginAutomatic(preferences.enabled())) request(); }
    public void manualCheck() {
        if (!preferences.enabled() || System.nanoTime()<nextManualCheck) return;
        if (session.begin()) request();
    }
    private void request() {
        nextManualCheck=System.nanoTime()+java.time.Duration.ofMinutes(15).toNanos()
            +java.util.concurrent.ThreadLocalRandom.current().nextLong(30_000_000_000L);
        CompletableFuture.supplyAsync(() -> {
            try { return UpdateCatalog.latest(fetcher.fetch(), installed, minecraftVersion, loaderVersion); }
            catch (Exception e) { throw new CompletionException(e); }
        }, WORKER).whenComplete((result, error) -> Minecraft.getInstance().execute(() -> {
            if (error == null) session.complete(result);
            else session.fail();
        }));
    }
    public void tick(Minecraft client) {
        if (session.claimNotification(preferences.enabled(), client.level != null && client.player != null))
            client.gui.hud.getChat().addClientSystemMessage(notification(installed, session.release()));
    }
    public static Component notification(String installed, UpdateCatalog.Release release) {
        return Component.literal("[Dejvax Terrain Tools] ").withStyle(ChatFormatting.GOLD)
            .append(Component.translatable("terrain.update.available").withStyle(ChatFormatting.YELLOW))
            .append(Component.literal("\n")).append(Component.translatable("terrain.update.versions", installed, release.version()).withStyle(ChatFormatting.WHITE))
            .append(Component.literal("\n")).append(link("terrain.update.download", release.download()))
            .append(Component.literal(" ")).append(link("terrain.update.changelog", release.changelog()));
    }
    public static Component link(String key, java.net.URI url) {
        return Component.translatable(key).withStyle(style -> style.withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(new ClickEvent.OpenUrl(url)));
    }
}
