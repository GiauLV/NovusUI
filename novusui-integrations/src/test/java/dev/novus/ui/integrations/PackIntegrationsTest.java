package dev.novus.ui.integrations;

import static org.junit.jupiter.api.Assertions.*;

import dev.novus.ui.assets.StagingTransactionManager;
import dev.novus.ui.pack.ResourcePackProviderAdapter;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class PackIntegrationsTest {

    @Test
    void itemsAdderStagesOnlyInNovusUiContentsAndDetectsTextEffectsCollision(@TempDir Path tempDir) throws IOException {
        Path pluginsDir = tempDir.resolve("plugins");
        Path iaInternalShader = pluginsDir.resolve("ItemsAdder/contents/_iainternal/resourcepack/assets/minecraft/shaders/core/text.fsh");
        Files.createDirectories(iaInternalShader.getParent());
        Files.writeString(iaInternalShader, "// mock ia shader");

        StagingTransactionManager tx = new StagingTransactionManager(tempDir.resolve("state"));
        ItemsAdderPackAdapter adapter = new ItemsAdderPackAdapter(pluginsDir, tx);

        assertTrue(adapter.isAvailable());
        var dryRun = adapter.dryRun("shop", List.of(), Map.of());
        assertTrue(dryRun.canProceed());
        assertTrue(dryRun.warnings().stream().anyMatch(w -> w.contains("IA_TEXT_EFFECTS_SHADER_COLLISION")));

        var outcome = adapter.stage("shop", List.of(), Map.of());
        assertTrue(outcome.adminInstruction().contains("/iazip"));
        assertTrue(Files.isRegularFile(adapter.contentsNovusUiDir().resolve("configs/novusui_font_images.yml")));
        assertTrue(adapter.doctor().stream().anyMatch(f -> f.code().equals("IA_TEXT_EFFECTS_SHADER_COLLISION")));

        var rb = adapter.rollback(outcome.manifest().transactionId());
        assertFalse(rb.alreadyRolledBack());
        assertFalse(Files.exists(adapter.contentsNovusUiDir().resolve("configs/novusui_font_images.yml")));
    }

    @Test
    void nexoStagesExternalZipPack(@TempDir Path tempDir) throws IOException {
        Path pluginsDir = tempDir.resolve("plugins");
        Files.createDirectories(pluginsDir.resolve("Nexo"));
        StagingTransactionManager tx = new StagingTransactionManager(tempDir.resolve("state"));
        NexoPackAdapter adapter = new NexoPackAdapter(pluginsDir, tx, true);

        var outcome = adapter.stage("shop", List.of(), Map.of());
        assertTrue(Files.isRegularFile(adapter.externalPacksDir().resolve("novusui.zip")));
        assertTrue(outcome.adminInstruction().contains("/nexo reload all"));
    }

    @Test
    void craftEngineStagesZipAndRegistersWithCacheEventViaReflection(@TempDir Path tempDir) throws IOException {
        Path pluginsDir = tempDir.resolve("plugins");
        Files.createDirectories(pluginsDir.resolve("CraftEngine"));
        StagingTransactionManager tx = new StagingTransactionManager(tempDir.resolve("state"));
        CraftEnginePackAdapter adapter = new CraftEnginePackAdapter(pluginsDir, tx);

        var outcome = adapter.stage("shop", List.of(), Map.of());
        assertTrue(Files.isRegularFile(adapter.stagedZipPath()));
        assertTrue(outcome.adminInstruction().contains("/ce reload all"));

        MockCacheEvent event = new MockCacheEvent();
        assertTrue(adapter.registerWithCacheEvent(event));
        assertEquals(adapter.stagedZipPath(), event.registeredPath);
    }

    @Test
    void standalonePackHostServesZipAndSha1AndRefusesWhenExternalProviderActive(@TempDir Path tempDir) throws Exception {
        StagingTransactionManager tx = new StagingTransactionManager(tempDir.resolve("state"));

        try (StandalonePackHost blocked = new StandalonePackHost(tempDir.resolve("pub"), tx, true)) {
            assertFalse(blocked.isAvailable());
            assertThrows(IllegalStateException.class, () -> blocked.startHttpServer("127.0.0.1", 0));
        }

        try (StandalonePackHost host = new StandalonePackHost(tempDir.resolve("pub"), tx, false)) {
            assertTrue(host.isAvailable());
            host.stage("shop", List.of(), Map.of());
            host.startHttpServer("127.0.0.1", 0);
            int port = host.boundPort();
            assertTrue(port > 0);

            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<byte[]> zipResp = client.send(
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/pack.zip")).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray()
            );
            assertEquals(200, zipResp.statusCode());
            assertTrue(zipResp.body().length > 100);

            HttpResponse<String> shaResp = client.send(
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/pack.sha1")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(200, shaResp.statusCode());
            assertEquals(40, shaResp.body().length());
        }
    }

    @Test
    void softAdaptersDegradeGracefullyWithoutRuntimePlugins() {
        UUID id = UUID.randomUUID();
        assertFalse(PlaceholderApiAdapter.isAvailable());
        assertEquals("%player_name%", PlaceholderApiAdapter.apply(null, "%player_name%"));
        assertFalse(ViaVersionAdapter.isAvailable());
        assertTrue(ViaVersionAdapter.getPlayerProtocolVersion(id).isEmpty());
        assertFalse(FloodgateAdapter.isAvailable());
        assertFalse(FloodgateAdapter.isBedrockPlayer(id));
    }

    public static final class MockCacheEvent {
        Path registeredPath;

        public void registerExternalResourcePack(Path path) {
            this.registeredPath = path;
        }
    }
}
