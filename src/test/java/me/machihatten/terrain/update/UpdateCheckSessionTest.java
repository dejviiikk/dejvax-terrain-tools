package me.machihatten.terrain.update;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.net.URI;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class UpdateCheckSessionTest {
    @TempDir Path temp;
    UpdateCatalog.Release release = new UpdateCatalog.Release("0.4.2-beta", URI.create("https://example.com/mod.jar"), URI.create("https://example.com/changes"));
    @Test void automaticCheckAndNoticeAreLimitedAcrossWorldChanges() {
        var s = new UpdateCheckSession(); assertTrue(s.beginAutomatic(true)); assertFalse(s.beginAutomatic(true));
        s.complete(Optional.of(release)); assertFalse(s.claimNotification(true, false)); assertTrue(s.claimNotification(true, true));
        assertFalse(s.claimNotification(true, true)); assertFalse(s.beginAutomatic(true));
        assertTrue(s.begin()); s.complete(Optional.of(release)); assertFalse(s.claimNotification(true, true));
    }
    @Test void disabledNotificationsAvoidAutomaticRequestsAndPendingNotices() {
        var s = new UpdateCheckSession(); assertFalse(s.beginAutomatic(false)); assertTrue(s.beginAutomatic(true));
        s.complete(Optional.of(release)); assertFalse(s.claimNotification(false, true)); assertTrue(s.claimNotification(true, true));
    }
    @Test void offlineFailureDoesNotRetryOnEachJoinAndManualRetryWorks() {
        var s = new UpdateCheckSession(); assertTrue(s.beginAutomatic(true)); s.fail();
        assertFalse(s.beginAutomatic(true)); assertFalse(s.claimNotification(true, true)); assertTrue(s.begin()); assertFalse(s.begin());
        s.complete(Optional.empty()); assertEquals(UpdateCheckSession.Status.CURRENT, s.status()); assertNull(s.release());
    }
    @Test void preferencesSurviveReloadWithoutTouchingWorlds() throws Exception {
        Path file = temp.resolve("config/dejvax-terrain-tools-client.json"); var prefs = new UpdatePreferences(file); assertTrue(prefs.enabled());
        prefs.setEnabled(false); assertFalse(new UpdatePreferences(file).enabled()); prefs.setEnabled(true); assertTrue(new UpdatePreferences(file).enabled());
    }
    @Test void corruptPreferencesDoNotPreventStartupAndWriteFailureIsReported() throws Exception {
        Path file = temp.resolve("bad.json"); Files.writeString(file, "{broken"); assertDoesNotThrow(() -> new UpdatePreferences(file));
        Path parent = temp.resolve("not-a-directory"); Files.writeString(parent, "file"); var prefs = new UpdatePreferences(parent.resolve("settings.json"));
        assertThrows(java.io.IOException.class, () -> prefs.setEnabled(false)); assertFalse(prefs.enabled());
    }
}
