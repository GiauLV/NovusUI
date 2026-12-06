package dev.novus.ui.render.screen;

import dev.novus.ui.api.SessionState;
import dev.novus.ui.api.UiSession;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.input.PointerState;
import dev.novus.ui.layout.Rect;
import dev.novus.ui.render.RenderLayer;
import dev.novus.ui.render.RenderMetrics;
import dev.novus.ui.render.RenderNode;
import dev.novus.ui.render.RenderScene;
import dev.novus.ui.render.RenderSceneBuilder;
import dev.novus.ui.render.SceneDiff;
import dev.novus.ui.render.SceneDiffEngine;
import net.kyori.adventure.bossbar.BossBar;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BossBarScreenRendererTest {

    @Test
    void encoderProducesZeroNetAdvanceAndSkipsInvisibleNodes() {
        BossBarLayerEncoder encoder = new BossBarLayerEncoder();
        List<RenderNode> nodes = List.of(
                new RenderNode.RectNode("bg", 0, new Rect(460, 200, 1000, 680), 0xFF202020, 4f),
                new RenderNode.RectNode("invisible", 1, new Rect(0, 0, 100, 100), 0x00000000, 0f),
                new RenderNode.GlyphRunNode("title", 2, new Rect(500, 240, 200, 18), "NovusUI Menu", "default", 0xFFFFFFFF, 1.0f),
                new RenderNode.SpriteNode("logo", 3, new Rect(1200, 240, 64, 64), "novusui:logo", 0xFFFFFFFF)
        );

        BossBarLayerEncoder.EncodedLayer encoded = encoder.encode(RenderLayer.STATIC, nodes, 1920f, 1080f, null);
        assertEquals(3, encoded.renderedNodes());
        assertEquals(0, encoded.droppedNodes());
        assertEquals(0, encoded.netAdvance(), "BossBar layer must have zero net advance");
        assertTrue(encoded.charCount() > 0 && encoded.charCount() < BossBarBudget.DEFAULT_MAX_CHARS_PER_BAR);
        assertTrue(encoded.utf8Bytes() > 0 && encoded.utf8Bytes() < BossBarBudget.DEFAULT_MAX_BYTES_PER_BAR);
    }

    @Test
    void budgetEnforcesPerBarCharAndByteCaps() {
        BossBarBudget tightBudget = new BossBarBudget(120, 512);
        BossBarLayerEncoder encoder = new BossBarLayerEncoder(tightBudget);

        List<RenderNode> manyNodes = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            manyNodes.add(new RenderNode.RectNode("r" + i, i, new Rect(100 + i * 10, 100, 20, 20), 0xFF334455, 0f));
        }

        BossBarLayerEncoder.EncodedLayer encoded = encoder.encode(RenderLayer.STATIC, manyNodes, 1920f, 1080f, null);
        assertTrue(encoded.charCount() <= 120);
        assertTrue(encoded.droppedNodes() > 0);
        assertEquals(0, encoded.netAdvance());
    }

    @Test
    void partitionedBossBarsOnlyRetransmitDirtyLayersOnCursorMove() {
        RecordingTransport transport = new RecordingTransport();
        BossBarGuard guard = new BossBarGuard();
        BossBarScreenRenderer renderer = new BossBarScreenRenderer(transport, new BossBarLayerEncoder(), guard);

        UUID sessionId = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        UiSession session = new StubSession(sessionId, playerId);

        renderer.openSession(session);
        assertTrue(guard.isFullScreenActive(playerId));

        RenderScene scene = RenderSceneBuilder.create(sessionId, "main", 1920f, 1080f)
                .add(RenderLayer.STATIC, new RenderNode.RectNode("panel", 0, new Rect(400, 200, 1120, 680), 0xEE181A20, 8f))
                .add(RenderLayer.DYNAMIC, new RenderNode.GlyphRunNode("clock", 1, new Rect(440, 220, 160, 16), "Players: 42", "default", 0xFFE0E0E0, 1f))
                .build();

        PointerState p1 = new PointerState(0.5f, 0.5f, 960f, 540f, false, false, 1L);
        renderer.render(session, scene, SceneDiffEngine.diff(null, scene), p1);

        // Initial render shows STATIC, DYNAMIC, and CURSOR bars (3 bars, all BossBar.Color.WHITE)
        assertEquals(3, transport.shown.size());
        for (BossBar bar : transport.shown) {
            assertEquals(BossBar.Color.WHITE, bar.color());
        }
        RenderMetrics m1 = renderer.metrics(sessionId);
        assertEquals(1L, m1.frameCount());
        assertEquals(3L, m1.packetCount());
        long bytesAfterFrame1 = m1.packetBytes();

        // Frame 2: only pointer moves; STATIC and DYNAMIC must NOT be retransmitted
        PointerState p2 = new PointerState(0.52f, 0.48f, 998f, 518f, false, false, 2L);
        renderer.render(session, scene, new SceneDiff(List.of(), List.of(), List.of()), p2);

        RenderMetrics m2 = renderer.metrics(sessionId);
        assertEquals(2L, m2.frameCount());
        assertEquals(4L, m2.packetCount(), "Only CURSOR bar should emit an update packet");
        assertTrue(m2.packetBytes() > bytesAfterFrame1);

        // Idempotent close hides all 3 bars and clears guard
        renderer.closeSession(sessionId);
        renderer.closeSession(sessionId);
        assertEquals(3, transport.hidden.size());
        assertFalse(guard.isFullScreenActive(playerId));
    }

    @Test
    void bossBarGuardSuppressesForeignBarsOnlyDuringFullScreenSession() {
        BossBarGuard guard = new BossBarGuard();
        UUID playerId = UUID.randomUUID();
        UUID novusBar = UUID.randomUUID();
        UUID foreignBar = UUID.randomUUID();

        guard.registerNovusBar(novusBar);
        assertFalse(guard.shouldSuppressForeignBar(playerId, foreignBar));

        guard.setFullScreenActive(playerId, true);
        assertFalse(guard.shouldSuppressForeignBar(playerId, novusBar));
        assertTrue(guard.shouldSuppressForeignBar(playerId, foreignBar));

        assertEquals(1, guard.drainSuppressedBars(playerId).size());
        assertTrue(guard.drainSuppressedBars(playerId).isEmpty());
        assertTrue(guard.tryInstallPacketEventsHook(this).isEmpty());
    }

    @Test
    void cleanRoomShadersExistWithoutGameTimeOrGlobals() throws IOException {
        String[] paths = {
                "assets/novusui/shaders/overlays/mc_1_21_11/shaders/core/text.vsh",
                "assets/novusui/shaders/overlays/mc_1_21_11/shaders/core/text.fsh",
                "assets/novusui/shaders/overlays/mc_26_1/shaders/core/text.vsh",
                "assets/novusui/shaders/overlays/mc_26_1/shaders/core/text.fsh",
                "assets/novusui/shaders/overlays/mc_26_3/shaders/include/novus_metadata.glsl",
                "assets/novusui/shaders/overlays/mc_26_3/shaders/core/text.vsh",
                "assets/novusui/shaders/overlays/mc_26_3/shaders/core/text.fsh"
        };

        for (String path : paths) {
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
                assertNotNull(in, "Missing shader resource: " + path);
                String src = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertFalse(src.contains("GameTime"), "Shader must not require GameTime: " + path);
                assertFalse(src.contains("globals.glsl"), "Shader must not require globals.glsl: " + path);
                if (path.contains("mc_26_3/shaders/core/text.vsh")) {
                    assertTrue(src.contains("#include"), "26.3 shader must use #include");
                    assertTrue(src.contains("layout(location ="), "26.3 shader must use explicit layout(location)");
                }
            }
        }
    }

    private static final class RecordingTransport implements BossBarTransport {
        final List<BossBar> shown = new ArrayList<>();
        final List<BossBar> hidden = new ArrayList<>();

        @Override
        public void showBossBar(UUID playerId, BossBar bar) {
            shown.add(bar);
        }

        @Override
        public void hideBossBar(UUID playerId, BossBar bar) {
            hidden.add(bar);
        }
    }

    private static final class StubSession implements UiSession {
        private final UUID sessionId;
        private final UUID playerId;

        StubSession(UUID sessionId, UUID playerId) {
            this.sessionId = sessionId;
            this.playerId = playerId;
        }

        @Override public UUID getSessionId() { return sessionId; }
        @Override public UUID getPlayerId() { return playerId; }
        @Override public SessionState getState() { return SessionState.ACTIVE; }
        @Override public UiDocument getDocument() { return null; }
        @Override public String getActivePageId() { return "main"; }
        @Override public void navigate(String pageId) {}
        @Override public void suspend() {}
        @Override public void resume() {}
        @Override public void close() {}
    }
}
