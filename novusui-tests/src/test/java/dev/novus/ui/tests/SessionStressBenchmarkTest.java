package dev.novus.ui.tests;

import dev.novus.ui.api.event.CloseReason;
import dev.novus.ui.core.DefaultUiDocuments;
import dev.novus.ui.core.NovusUIRuntime;
import dev.novus.ui.core.session.SessionManager;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.input.DefaultHitTester;
import dev.novus.ui.input.PointerState;
import dev.novus.ui.layout.DefaultLayoutEngine;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 50-player concurrent session stress benchmark verifying bounded latency and clean teardown.
 */
class SessionStressBenchmarkTest {

    @Test
    void fiftyConcurrentSessionsAcrossHundredTicks() {
        var renderer = new SessionLifecycleIntegrationTest.RecordingRenderer();
        SessionManager manager = new SessionManager(new DefaultLayoutEngine(), renderer, null, false);
        NovusUIRuntime runtime = new NovusUIRuntime(manager, renderer, new DefaultHitTester(), false);
        UiDocument welcome = DefaultUiDocuments.createWelcomeDocument();

        int playerCount = 50;
        List<UUID> players = new ArrayList<>(playerCount);
        for (int i = 0; i < playerCount; i++) {
            UUID id = UUID.randomUUID();
            players.add(id);
            runtime.open(id, welcome);
        }

        assertEquals(playerCount, manager.activeSessions().size());

        long startNanos = System.nanoTime();
        for (int tick = 0; tick < 100; tick++) {
            for (int i = 0; i < playerCount; i++) {
                float x = (tick * 17 + i * 13) % 1920;
                float y = (tick * 11 + i * 7) % 1080;
                manager.updatePointer(players.get(i), new PointerState(x / 1920f, y / 1080f, x, y, false, false, System.nanoTime()));
            }
            manager.tickAll();
        }
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

        assertTrue(renderer.renderCalls.get() >= 5000, "Expected >= 5000 rendered frames");
        assertTrue(elapsedMs < 10_000L, "50-session 100-tick benchmark exceeded 10s budget: " + elapsedMs + "ms");

        manager.closeAll(CloseReason.PLUGIN_DISABLE);
        assertEquals(0, manager.activeSessions().size());
        assertEquals(playerCount, manager.getTotalOpened());
        assertEquals(playerCount, manager.getTotalClosed());
    }
}
