package dev.novus.ui.tests;

import dev.novus.ui.api.SessionState;
import dev.novus.ui.api.UiBuilder;
import dev.novus.ui.api.event.CloseReason;
import dev.novus.ui.core.DefaultUiDocuments;
import dev.novus.ui.core.NovusUIRuntime;
import dev.novus.ui.core.session.ManagedUiSession;
import dev.novus.ui.core.session.SessionManager;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.input.DefaultHitTester;
import dev.novus.ui.input.PointerState;
import dev.novus.ui.layout.DefaultLayoutEngine;
import dev.novus.ui.render.RenderMetrics;
import dev.novus.ui.render.RenderScene;
import dev.novus.ui.render.RendererBackend;
import dev.novus.ui.render.SceneDiff;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SessionLifecycleIntegrationTest {

    @Test
    void lifecycleTransitionsAndIdempotentCleanup() {
        RecordingRenderer renderer = new RecordingRenderer();
        SessionManager manager = new SessionManager(new DefaultLayoutEngine(), renderer, null, false);
        NovusUIRuntime runtime = new NovusUIRuntime(manager, renderer, new DefaultHitTester(), false);

        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        ManagedUiSession s1 = runtime.open(player1, DefaultUiDocuments.createWelcomeDocument());
        ManagedUiSession s2 = runtime.open(player2, DefaultUiDocuments.createWelcomeDocument());

        assertEquals(SessionState.ACTIVE, s1.getState());
        assertEquals(SessionState.ACTIVE, s2.getState());
        assertNotEquals(s1.getSessionId(), s2.getSessionId());

        AtomicInteger cleanupCount = new AtomicInteger();
        s1.registerCleanup(cleanupCount::incrementAndGet);

        s1.suspend();
        assertEquals(SessionState.SUSPENDED, s1.getState());
        s1.resume();
        assertEquals(SessionState.ACTIVE, s1.getState());

        // Close twice -> idempotent, cleanup runs once
        runtime.close(player1, CloseReason.USER_REQUEST);
        runtime.close(player1, CloseReason.PLAYER_QUIT);

        assertEquals(SessionState.CLOSED, s1.getState());
        assertEquals(1, cleanupCount.get());
        assertFalse(runtime.isSessionActive(player1));
        assertTrue(runtime.isSessionActive(player2));

        runtime.close(player2, CloseReason.PLUGIN_DISABLE);
        assertEquals(SessionState.CLOSED, s2.getState());
    }

    @Test
    void hitTestAndActionDispatchWorkEndToEnd() {
        RecordingRenderer renderer = new RecordingRenderer();
        SessionManager manager = new SessionManager(new DefaultLayoutEngine(), renderer, null, false);
        NovusUIRuntime runtime = new NovusUIRuntime(manager, renderer, new DefaultHitTester(), false);

        AtomicInteger clicks = new AtomicInteger();
        runtime.registerAction("test:ping", ctx -> {
            clicks.incrementAndGet();
            ctx.setState("clicked", true);
        });

        UiDocument doc = UiBuilder.document("action_doc")
                .page("p1", page -> page
                        .size(1920f, 1080f)
                        .root(root -> root
                                .child(UiBuilder.button("btn_ping", "Ping")
                                        .bounds(100f, 100f, 300f, 100f)
                                        .zOrder(5)
                                        .action("test:ping"))))
                .build();

        UUID player = UUID.randomUUID();
        ManagedUiSession session = runtime.open(player, doc);
        manager.updatePointer(player, new PointerState(0.1f, 0.1f, 200f, 150f, true, false, System.nanoTime()));

        var hit = runtime.handleClick(player);
        assertTrue(hit.isPresent());
        assertEquals("btn_ping", hit.get().componentId());
        assertEquals(1, clicks.get());
        assertEquals(Boolean.TRUE, session.getStateValue("clicked", Boolean.class).orElse(false));
    }

    static final class RecordingRenderer implements RendererBackend {
        final Map<UUID, Integer> openCounts = new ConcurrentHashMap<>();
        final Map<UUID, Integer> closeCounts = new ConcurrentHashMap<>();
        final AtomicInteger renderCalls = new AtomicInteger();

        @Override
        public String id() {
            return "test-recording";
        }

        @Override
        public void openSession(dev.novus.ui.api.UiSession session) {
            openCounts.merge(session.getSessionId(), 1, Integer::sum);
        }

        @Override
        public void render(dev.novus.ui.api.UiSession session, RenderScene scene, SceneDiff diff, PointerState pointer) {
            renderCalls.incrementAndGet();
        }

        @Override
        public void closeSession(UUID sessionId) {
            closeCounts.merge(sessionId, 1, Integer::sum);
        }

        @Override
        public RenderMetrics metrics(UUID sessionId) {
            return new RenderMetrics(renderCalls.get(), 0L, 0, 0, 0L, 0L);
        }
    }
}
