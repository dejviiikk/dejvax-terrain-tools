package me.machihatten.terrain.update;

import com.google.gson.*;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;

class UpdateCatalogTest {
    static JsonObject release(String version) {
        JsonObject r = new JsonObject(); r.addProperty("channel", "ALPHA"); r.addProperty("version", version); r.addProperty("loader", "fabric"); r.addProperty("environment", "*");
        r.add("minecraftVersions", JsonParser.parseString("[\"26.3\"]")); r.add("loaderVersions", JsonParser.parseString("[\">=0.20.1\"]"));
        r.addProperty("downloadUrl", "https://github.com/dejviiikk/dejvax-terrain-tools/releases/download/v" + version + "/mod.jar");
        r.addProperty("changelogUrl", "https://github.com/dejviiikk/dejvax-terrain-tools/releases/tag/v" + version); return r;
    }
    static String catalog(JsonObject... releases) {
        JsonObject mod = new JsonObject(); mod.addProperty("modId", "dejvax_terrain_tools"); mod.addProperty("repository", "dejviiikk/dejvax-terrain-tools");
        JsonArray list = new JsonArray(); for (var r : releases) list.add(r); mod.add("releases", list);
        JsonArray mods = new JsonArray(); mods.add(mod); JsonObject root = new JsonObject(); root.addProperty("schemaVersion", 1); root.add("mods", mods); return root.toString();
    }
    @Test void highestCompatibleVersionUsesNumericSemverAndIgnoresOrdering() throws Exception {
        var result = UpdateCatalog.latest(catalog(release("0.4.9-beta"), release("0.4.11-beta"), release("0.4.10-beta")), "0.4.1-beta", "26.3", "0.20.1").orElseThrow();
        assertEquals("0.4.11-beta", result.version()); assertTrue(result.download().toString().endsWith("/mod.jar"));
    }
    @Test void prereleaseNumericOrderAndStableReleaseAreCorrect() throws Exception {
        assertEquals("0.5.0-beta.10", UpdateCatalog.latest(catalog(release("0.5.0-beta.2"), release("0.5.0-beta.10")), "0.5.0-beta.1", "26.3", "0.20.1").orElseThrow().version());
        assertEquals("0.5.0", UpdateCatalog.latest(catalog(release("0.5.0"), release("0.5.0-beta.20")), "0.5.0-beta.10", "26.3", "0.20.1").orElseThrow().version());
    }
    @Test void neverSuggestsEqualOlderOrBuildMetadataOnlyChanges() throws Exception {
        assertTrue(UpdateCatalog.latest(catalog(release("0.4.0-beta"), release("0.4.1-beta+build.2")), "0.4.1-beta+build.1", "26.3", "0.20.1").isEmpty());
    }
    @Test void incompatibleMinecraftLoaderAndServerOnlyReleasesAreExcluded() throws Exception {
        var mc = release("9.0.0"); mc.add("minecraftVersions", JsonParser.parseString("[\"26.4\"]"));
        var loader = release("8.0.0"); loader.add("loaderVersions", JsonParser.parseString("[\">=0.21.0\"]"));
        var neo = release("7.0.0"); neo.addProperty("loader", "neoforge");
        var server = release("6.0.0"); server.addProperty("environment", "server");
        assertEquals("0.4.2-beta", UpdateCatalog.latest(catalog(mc, loader, neo, server, release("0.4.2-beta")), "0.4.1-beta", "26.3", "0.20.1").orElseThrow().version());
    }
    @Test void supportsVersionPredicatesAndClientEnvironment() throws Exception {
        var r = release("0.4.2-beta"); r.addProperty("environment", "client"); r.add("minecraftVersions", JsonParser.parseString("[\">=26.3 <26.4\"]"));
        assertTrue(UpdateCatalog.latest(catalog(r), "0.4.1-beta", "26.3", "0.20.2").isPresent());
    }
    @Test void otherModsAndRepositoriesAreExcluded() throws Exception {
        String catalog = catalog(release("9.0.0"));
        assertTrue(UpdateCatalog.latest(catalog.replace("dejvax_terrain_tools", "other_mod"), "0.4.1-beta", "26.3", "0.20.1").isEmpty());
        assertTrue(UpdateCatalog.latest(catalog.replace("dejviiikk/dejvax-terrain-tools", "other/repo"), "0.4.1-beta", "26.3", "0.20.1").isEmpty());
    }
    @Test void malformedReleaseAndUnsafeLinksCannotHideValidRelease() throws Exception {
        var badVersion = release("not-a-semver"); var badLink = release("8.0.0"); badLink.addProperty("downloadUrl", "javascript:alert(1)");
        var credentials = release("7.0.0"); credentials.addProperty("changelogUrl", "https://user:password@example.com/");
        assertEquals("0.4.2-beta", UpdateCatalog.latest(catalog(badVersion, badLink, credentials, release("0.4.2-beta")), "0.4.1-beta", "26.3", "0.20.1").orElseThrow().version());
    }
    @Test void missingCompatibilityDoesNotGuessAndInvalidCatalogFailsCleanly() throws Exception {
        var r = release("9.0.0"); r.remove("loaderVersions");
        assertTrue(UpdateCatalog.latest(catalog(r), "0.4.1-beta", "26.3", "0.20.1").isEmpty());
        assertThrows(IOException.class, () -> UpdateCatalog.latest("{broken", "0.4.1-beta", "26.3", "0.20.1"));
        assertThrows(IOException.class, () -> UpdateCatalog.latest(catalog(r).replace("schemaVersion\":1", "schemaVersion\":2"), "0.4.1-beta", "26.3", "0.20.1"));
    }
}
