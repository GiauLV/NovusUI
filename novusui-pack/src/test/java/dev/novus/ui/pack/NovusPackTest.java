package dev.novus.ui.pack;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class NovusPackTest {

    @Test
    void packMcmetaUsesMinMaxFormatAndMultiOverlaysWithoutSupportedFormats() {
        String json = PackMcmetaGenerator.generateJson("NovusUI Pack", true);
        assertFalse(json.contains("supported_formats"));

        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonObject pack = root.getAsJsonObject("pack");
        assertEquals(75, pack.get("min_format").getAsInt());
        assertEquals(97, pack.get("max_format").getAsInt());

        var entries = root.getAsJsonObject("overlays").getAsJsonArray("entries");
        assertEquals(3, entries.size());
        assertEquals(75, entries.get(0).getAsJsonObject().get("min_format").getAsInt());
        assertEquals(84, entries.get(1).getAsJsonObject().get("min_format").getAsInt());
        assertEquals(88, entries.get(1).getAsJsonObject().get("max_format").getAsInt());
        assertEquals(97, entries.get(2).getAsJsonObject().get("min_format").getAsInt());
    }

    @Test
    void deterministicZipProducesIdenticalSha1RegardlessOfInputOrder(@TempDir Path tempDir) throws IOException {
        Map<String, byte[]> orderA = new LinkedHashMap<>();
        orderA.put("b.txt", "bravo".getBytes());
        orderA.put("a/one.txt", "alpha".getBytes());

        Map<String, byte[]> orderB = new LinkedHashMap<>();
        orderB.put("a/one.txt", "alpha".getBytes());
        orderB.put("b.txt", "bravo".getBytes());

        var resA = DeterministicZipBuilder.build(orderA, tempDir.resolve("a.zip"));
        var resB = DeterministicZipBuilder.build(orderB, tempDir.resolve("b.zip"));

        assertEquals(resA.sha1(), resB.sha1());
        assertEquals(resA.sha256(), resB.sha256());
        assertEquals(40, resA.sha1().length());
    }

    @Test
    void builtinAssetsIncludeWhiteBossBarSpritesGeometricUiAndOflFont(@TempDir Path tempDir) throws IOException {
        Map<String, byte[]> files = NovusPackBuilder.assembleFiles("NovusUI", true, List.of(), Map.of());
        assertTrue(files.containsKey(BuiltinPackAssets.PATH_BOSSBAR_WHITE_BG));
        assertTrue(files.containsKey(BuiltinPackAssets.PATH_BOSSBAR_WHITE_PROGRESS));
        assertTrue(files.containsKey(BuiltinPackAssets.PATH_CURSOR_DEFAULT));
        assertTrue(files.containsKey(BuiltinPackAssets.PATH_FONT_TEXTURE));
        assertTrue(files.containsKey(BuiltinPackAssets.PATH_FONT_JSON));
        assertTrue(files.containsKey(BuiltinPackAssets.PATH_FONT_LICENSE));

        var zip1 = NovusPackBuilder.buildZip("NovusUI", true, List.of(), Map.of(), tempDir.resolve("p1.zip"));
        var zip2 = NovusPackBuilder.buildZip("NovusUI", true, List.of(), Map.of(), tempDir.resolve("p2.zip"));
        assertEquals(zip1.sha1(), zip2.sha1());
    }
}
