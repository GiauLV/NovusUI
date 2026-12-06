package dev.novus.ui.render.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks active world-space Display Entities per session, per viewer, and per world,
 * guaranteeing idempotent teardown on close, player quit, world change, or plugin disable.
 */
public final class WorldEntityTracker {

    private final DisplayEntityGateway gateway;
    private final Map<UUID, SessionEntities> sessions = new ConcurrentHashMap<>();

    public WorldEntityTracker(DisplayEntityGateway gateway) {
        this.gateway = gateway;
    }

    public void openSession(UUID sessionId, UUID viewerId, UUID worldId, WorldPanelPlane plane) {
        sessions.compute(sessionId, (id, existing) -> {
            if (existing != null) {
                teardownHandles(existing);
            }
            return new SessionEntities(sessionId, viewerId, worldId, plane);
        });
    }

    public Optional<WorldPanelPlane> getPlane(UUID sessionId) {
        SessionEntities state = sessions.get(sessionId);
        return state == null ? Optional.empty() : Optional.of(state.plane);
    }

    public void updatePlane(UUID sessionId, WorldPanelPlane plane) {
        SessionEntities state = sessions.get(sessionId);
        if (state != null) {
            state.plane = plane;
        }
    }

    /**
     * Reconciles the currently spawned entities for {@code sessionId} against {@code desiredSpecs}.
     * Only spawns new entities, updates changed entities, and removes stale entities.
     *
     * @return packet telemetry delta for this reconciliation pass
     */
    public ReconcileResult reconcile(UUID sessionId, List<DisplaySpec> desiredSpecs) {
        SessionEntities state = sessions.get(sessionId);
        if (state == null) {
            return ReconcileResult.EMPTY;
        }

        synchronized (state) {
            Map<String, DisplaySpec> desiredById = new LinkedHashMap<>();
            for (DisplaySpec spec : desiredSpecs) {
                desiredById.put(spec.nodeId(), spec);
            }

            long packets = 0L;
            long packetBytes = 0L;
            int dirtyCount = 0;

            // 1. Remove entities no longer present or whose DisplayKind changed.
            List<String> toRemove = new ArrayList<>();
            for (Map.Entry<String, TrackedEntity> entry : state.entities.entrySet()) {
                DisplaySpec next = desiredById.get(entry.getKey());
                if (next == null || next.kind() != entry.getValue().spec.kind()) {
                    toRemove.add(entry.getKey());
                }
            }
            for (String nodeId : toRemove) {
                TrackedEntity removed = state.entities.remove(nodeId);
                if (removed != null) {
                    gateway.remove(removed.handle);
                    packets += 1;
                    packetBytes += 24; // RemoveEntities packet
                    dirtyCount++;
                }
            }

            // 2. Spawn new or update changed entities.
            for (DisplaySpec spec : desiredSpecs) {
                TrackedEntity existing = state.entities.get(spec.nodeId());
                if (existing == null) {
                    DisplayEntityHandle handle = gateway.spawn(state.viewerId, state.worldId, state.plane, spec);
                    gateway.enforcePerViewerVisibility(state.viewerId, handle);
                    state.entities.put(spec.nodeId(), new TrackedEntity(handle, spec));
                    packets += 2; // AddEntity + SetEntityData
                    packetBytes += spec.estimatedSpawnPacketBytes();
                    dirtyCount++;
                } else if (!existing.spec.equals(spec)) {
                    gateway.update(state.viewerId, state.plane, existing.handle, spec);
                    existing.spec = spec;
                    packets += 1; // SetEntityData / Teleport
                    packetBytes += spec.estimatedUpdatePacketBytes();
                    dirtyCount++;
                }
            }

            return new ReconcileResult(state.entities.size(), dirtyCount, packets, packetBytes);
        }
    }

    /**
     * Idempotently tears down all entities belonging to {@code sessionId}.
     * Safe to call multiple times (subsequent calls are no-ops).
     */
    public int teardownSession(UUID sessionId) {
        SessionEntities removed = sessions.remove(sessionId);
        if (removed == null) {
            return 0;
        }
        return teardownHandles(removed);
    }

    /**
     * Idempotently tears down all sessions/entities for a given player (e.g. on quit or world change).
     */
    public int teardownPlayer(UUID playerId) {
        int removedCount = 0;
        List<UUID> matching = new ArrayList<>();
        for (SessionEntities state : sessions.values()) {
            if (state.viewerId.equals(playerId)) {
                matching.add(state.sessionId);
            }
        }
        for (UUID sessionId : matching) {
            removedCount += teardownSession(sessionId);
        }
        return removedCount;
    }

    /**
     * Idempotently tears down all sessions/entities in a given world (e.g. on world unload).
     */
    public int teardownWorld(UUID worldId) {
        int removedCount = 0;
        List<UUID> matching = new ArrayList<>();
        for (SessionEntities state : sessions.values()) {
            if (state.worldId.equals(worldId)) {
                matching.add(state.sessionId);
            }
        }
        for (UUID sessionId : matching) {
            removedCount += teardownSession(sessionId);
        }
        return removedCount;
    }

    /**
     * Idempotently tears down all tracked sessions and entities (e.g. on plugin disable).
     */
    public int teardownAll() {
        int removedCount = 0;
        List<UUID> allIds = new ArrayList<>(sessions.keySet());
        for (UUID sessionId : allIds) {
            removedCount += teardownSession(sessionId);
        }
        return removedCount;
    }

    public int activeEntityCount(UUID sessionId) {
        SessionEntities state = sessions.get(sessionId);
        return state == null ? 0 : state.entities.size();
    }

    public int totalActiveEntities() {
        int total = 0;
        for (SessionEntities state : sessions.values()) {
            total += state.entities.size();
        }
        return total;
    }

    public boolean isSessionActive(UUID sessionId) {
        return sessions.containsKey(sessionId);
    }

    public Set<DisplayEntityHandle> handlesForSession(UUID sessionId) {
        SessionEntities state = sessions.get(sessionId);
        if (state == null) {
            return Set.of();
        }
        synchronized (state) {
            Set<DisplayEntityHandle> out = new LinkedHashSet<>();
            for (TrackedEntity tracked : state.entities.values()) {
                out.add(tracked.handle);
            }
            return Collections.unmodifiableSet(out);
        }
    }

    private int teardownHandles(SessionEntities state) {
        synchronized (state) {
            int count = state.entities.size();
            for (TrackedEntity tracked : state.entities.values()) {
                gateway.remove(tracked.handle);
            }
            state.entities.clear();
            return count;
        }
    }

    private static final class SessionEntities {
        final UUID sessionId;
        final UUID viewerId;
        final UUID worldId;
        volatile WorldPanelPlane plane;
        final Map<String, TrackedEntity> entities = new LinkedHashMap<>();

        SessionEntities(UUID sessionId, UUID viewerId, UUID worldId, WorldPanelPlane plane) {
            this.sessionId = sessionId;
            this.viewerId = viewerId;
            this.worldId = worldId;
            this.plane = plane;
        }
    }

    private static final class TrackedEntity {
        final DisplayEntityHandle handle;
        DisplaySpec spec;

        TrackedEntity(DisplayEntityHandle handle, DisplaySpec spec) {
            this.handle = handle;
            this.spec = spec;
        }
    }

    public record ReconcileResult(int activeEntityCount, int dirtyCount, long packets, long packetBytes) {
        public static final ReconcileResult EMPTY = new ReconcileResult(0, 0, 0L, 0L);
    }
}
