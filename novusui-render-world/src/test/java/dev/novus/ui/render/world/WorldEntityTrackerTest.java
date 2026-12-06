package dev.novus.ui.render.world;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldEntityTrackerTest {

    private final WorldPanelPlane plane = WorldPanelPlane.fromViewerPose(
            new Vec3(0, 64, 0), 0f, 0f, 2.6, 2.4, 1.35, 1920f, 1080f
    );

    @Test
    void reconcileSpawnsUpdatesRemovesAndEnforcesPerViewerVisibility() {
        RecordingGateway gateway = new RecordingGateway();
        WorldEntityTracker tracker = new WorldEntityTracker(gateway);
        UUID sessionId = UUID.randomUUID();
        UUID viewerId = UUID.randomUUID();
        UUID worldId = UUID.randomUUID();

        tracker.openSession(sessionId, viewerId, worldId, plane);

        DisplaySpec s1 = new DisplaySpec("n1", DisplayKind.TEXT_DISPLAY, 1, 100f, 100f, 0.002, 0.5f, 0.2f, 0xFF000000, "A", 1f, null, 1);
        DisplaySpec s2 = new DisplaySpec("n2", DisplayKind.ITEM_DISPLAY, 2, 200f, 200f, 0.004, 0.2f, 0.2f, 0xFFFFFFFF, null, 1f, "APPLE", 1);

        WorldEntityTracker.ReconcileResult r1 = tracker.reconcile(sessionId, List.of(s1, s2));
        assertEquals(2, r1.activeEntityCount());
        assertEquals(2, r1.dirtyCount());
        assertEquals(2, gateway.spawnCount.get());
        assertEquals(2, gateway.visibilityEnforcedCount.get());

        // Second pass with identical specs -> zero dirty updates/packets
        WorldEntityTracker.ReconcileResult r2 = tracker.reconcile(sessionId, List.of(s1, s2));
        assertEquals(2, r2.activeEntityCount());
        assertEquals(0, r2.dirtyCount());
        assertEquals(0L, r2.packets());

        // Third pass: update s1 text, remove s2
        DisplaySpec s1Updated = new DisplaySpec("n1", DisplayKind.TEXT_DISPLAY, 1, 100f, 100f, 0.002, 0.5f, 0.2f, 0xFF000000, "B", 1f, null, 1);
        WorldEntityTracker.ReconcileResult r3 = tracker.reconcile(sessionId, List.of(s1Updated));
        assertEquals(1, r3.activeEntityCount());
        assertEquals(2, r3.dirtyCount());
        assertEquals(1, gateway.updateCount.get());
        assertEquals(1, gateway.removeCount.get());
    }

    @Test
    void teardownIsIdempotentAcrossCloseQuitWorldChangeAndDisable() {
        RecordingGateway gateway = new RecordingGateway();
        WorldEntityTracker tracker = new WorldEntityTracker(gateway);

        UUID viewerA = UUID.randomUUID();
        UUID viewerB = UUID.randomUUID();
        UUID world1 = UUID.randomUUID();
        UUID world2 = UUID.randomUUID();
        UUID sessionA = UUID.randomUUID();
        UUID sessionB = UUID.randomUUID();

        tracker.openSession(sessionA, viewerA, world1, plane);
        tracker.openSession(sessionB, viewerB, world2, plane);

        DisplaySpec spec = new DisplaySpec("panel", DisplayKind.TEXT_DISPLAY, 1, 100f, 100f, 0.002, 1f, 1f, 0xFF111111, " ", 1f, null, 1);
        tracker.reconcile(sessionA, List.of(spec));
        tracker.reconcile(sessionB, List.of(spec));
        assertEquals(2, tracker.totalActiveEntities());

        // Teardown viewerA via quit -> removes sessionA once
        assertEquals(1, tracker.teardownPlayer(viewerA));
        assertFalse(tracker.isSessionActive(sessionA));
        // Calling teardownSession again is a safe no-op
        assertEquals(0, tracker.teardownSession(sessionA));
        assertEquals(1, gateway.removeCount.get());

        // Teardown world2 -> removes sessionB
        assertEquals(1, tracker.teardownWorld(world2));
        assertEquals(0, tracker.totalActiveEntities());
        assertEquals(0, tracker.teardownAll());
        assertEquals(2, gateway.removeCount.get());
    }

    static final class RecordingGateway implements DisplayEntityGateway {
        final AtomicInteger spawnCount = new AtomicInteger();
        final AtomicInteger updateCount = new AtomicInteger();
        final AtomicInteger removeCount = new AtomicInteger();
        final AtomicInteger visibilityEnforcedCount = new AtomicInteger();
        final Map<UUID, UUID> activeEntities = new ConcurrentHashMap<>();
        final Set<UUID> enforcedViewers = ConcurrentHashMap.newKeySet();

        @Override
        public DisplayEntityHandle spawn(UUID viewerId, UUID worldId, WorldPanelPlane plane, DisplaySpec spec) {
            spawnCount.incrementAndGet();
            UUID entityId = UUID.randomUUID();
            activeEntities.put(entityId, viewerId);
            return new DisplayEntityHandle(entityId, spec.nodeId(), spec.kind(), viewerId, worldId);
        }

        @Override
        public void update(UUID viewerId, WorldPanelPlane plane, DisplayEntityHandle handle, DisplaySpec spec) {
            updateCount.incrementAndGet();
        }

        @Override
        public void remove(DisplayEntityHandle handle) {
            if (activeEntities.remove(handle.entityId()) != null) {
                removeCount.incrementAndGet();
            }
        }

        @Override
        public void enforcePerViewerVisibility(UUID viewerId, DisplayEntityHandle handle) {
            visibilityEnforcedCount.incrementAndGet();
            enforcedViewers.add(viewerId);
        }
    }
}
