package me.machihatten.terrain.update;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;

/** Client preference, separate from every world and road project. */
public final class UpdatePreferences {
    private final Path file;
    private boolean enabled = true;
    public UpdatePreferences(Path file) {
        this.file = file;
        try {
            if (Files.exists(file) && Files.size(file) <= 16384) {
                var json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (json.has("updateNotifications")) enabled = json.get("updateNotifications").getAsBoolean();
            }
        } catch (IOException | RuntimeException ignored) { /* Bad preferences must not prevent starting the game. */ }
    }
    public boolean enabled() { return enabled; }
    public void setEnabled(boolean value) throws IOException {
        enabled = value;
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, "{\n  \"updateNotifications\": " + value + "\n}\n");
        try { Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
        catch (AtomicMoveNotSupportedException e) { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING); }
    }
}
