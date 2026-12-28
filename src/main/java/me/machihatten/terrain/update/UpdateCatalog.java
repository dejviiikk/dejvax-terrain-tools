package me.machihatten.terrain.update;

import com.google.gson.*;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import java.io.IOException;
import java.net.URI;
import java.util.Optional;

/** Select only this mod's compatible releases; API ordering and publication dates are irrelevant. */
public final class UpdateCatalog {
    public record Release(String version, URI download, URI changelog) {}

    public static Optional<Release> latest(String json, String installed, String minecraft, String loader) throws IOException {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (root.get("schemaVersion").getAsInt() != 1) throw new IOException("Unsupported update schema");
            SemanticVersion current = SemanticVersion.parse(installed);
            SemanticVersion best = current;
            Release result = null;
            JsonArray mods = root.getAsJsonArray("mods");
            if (mods.size() > 128) throw new IOException("Too many update projects");
            for (JsonElement element : mods) {
                JsonObject mod = element.getAsJsonObject();
                if (!"dejvax_terrain_tools".equals(text(mod, "modId"))
                    || !"dejviiikk/dejvax-terrain-tools".equals(text(mod, "repository"))) continue;
                JsonArray releases = mod.getAsJsonArray("releases");
                if (releases.size() > 256) throw new IOException("Too many update releases");
                for (JsonElement candidate : releases) {
                    try {
                        JsonObject release = candidate.getAsJsonObject();
                        if (!java.util.Set.of("ALPHA","BETA","RC","PRERELEASE","STABLE").contains(text(release,"channel"))
                            || !"fabric".equals(text(release, "loader"))
                            || !("*".equals(text(release, "environment")) || "client".equals(text(release, "environment")))
                            || !matches(release.getAsJsonArray("minecraftVersions"), minecraft)
                            || !matches(release.getAsJsonArray("loaderVersions"), loader)) continue;
                        String value = text(release, "version");
                        SemanticVersion version = SemanticVersion.parse(value);
                        if (version.compareTo(best) <= 0) continue;
                        Release parsed = new Release(value, https(text(release, "downloadUrl")), https(text(release, "changelogUrl")));
                        best = version;
                        result = parsed;
                    } catch (Exception invalidRelease) {
                        // One malformed or unsupported release cannot hide other compatible releases.
                    }
                }
            }
            return Optional.ofNullable(result);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Invalid update catalog", e);
        }
    }

    private static String text(JsonObject object, String key) { return object.get(key).getAsString(); }
    private static boolean matches(JsonArray predicates, String version) throws Exception {
        if (predicates == null || predicates.isEmpty() || predicates.size() > 32) return false;
        Version parsed = Version.parse(version);
        for (JsonElement predicate : predicates) if (VersionPredicate.parse(predicate.getAsString()).test(parsed)) return true;
        return false;
    }
    private static URI https(String value) {
        URI uri = URI.create(value);
        if (value.length() > 2048 || !"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null)
            throw new IllegalArgumentException("Invalid update URL");
        return uri;
    }
    private UpdateCatalog() {}
}
