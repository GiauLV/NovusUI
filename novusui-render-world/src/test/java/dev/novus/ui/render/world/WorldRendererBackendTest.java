package dev.novus.ui.render.world;

import dev.novus.ui.api.SessionState;
import dev.novus.ui.api.UiSession;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.input.PointerState;
import dev.novus.ui.layout.Rect;
import dev.novus.ui.render.RenderLayer;
import dev.novus.ui.render.RenderMetrics;
import dev.novus.ui.render.RenderNode;
import dev.novus.ui.render.RenderScene;
import dev.novus.ui.render.SceneDiff;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldRendererBackendTest {

    @Test
    void defaultConfigDoesNotLockSpectatorModeAndRendersWithMetrics() {
        WorldEntityTrackerTest.RecordingGateway gateway = new WorldEntityTrackerTest.RecordingGateway();
        UUID playerId = UUID.randomUUID();
        UUID worldId = UUID.randomUUID();
        ViewerPoseProvider poseProvider = id -> Optional.of(
                new ViewerPoseProvider.ViewerPose(worldId, new Vec3(0.0, 65.62, 0.0), 0.0f, 0.0f)
        );

        WorldRendererBackend backend = new WorldRendererBackend(WorldRendererConfig.DEFAULT, gateway, poseProvider);
        assertFalse(backend.config().lockSpectatorMode(), "POC-B must not force GameMode.SPECTATOR by default");
        assertEquals("world-display", backend.id());

        UUID sessionId = UUID.randomUUID();
        UiSession session = new StubSession(sessionId, playerId);
        backend.openSession(session);

        RenderScene scene = new RenderScene(
                sessionId,
                "default",
                1920f,
                1080f,
                Map.of(
                        RenderLayer.STATIC, List.of(
                                new RenderNode.RectNode("panel", 1, new Rect(400, 200, 1120, 680), 0xDD0F172A, 8f),
                                new RenderNode.GlyphRunNode("hdr", 2, new Rect(440, 240, 400, 48), "Welcome to NovusUI", "default", 0xFFFFFFFF, 1.2f)
                        )
                )
        );

        PointerState pointer = backend.sampleAimPointer(sessionId, playerId, false, false, true).orElseThrow();
        assertEquals(960f, pointer.virtualX(), 1.0f);
        assertEquals(540f, pointer.virtualY(), 1.0f);

        backend.render(session, scene, new SceneDiff(List.of(), List.of(), List.of()), pointer);
        RenderMetrics metrics = backend.metrics(sessionId);
        assertEquals(1L, metrics.frameCount());
        assertEquals(3, metrics.nodeCount(), "2 UI nodes + 1 cursor entity");
        assertTrue(metrics.packetBytes() > 0L);

        backend.closeSession(sessionId);
        assertEquals(0, backend.tracker().totalActiveEntities());
        assertEquals(RenderMetrics.EMPTY, backend.metrics(sessionId));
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
        @Override public String getActivePageId() { return "default"; }
        @Override public void navigate(String pageId) {}
        @Override public void suspend() {}
        @Override public void resume() {}
        @Override public void close() {}
    }
}
