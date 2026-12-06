package dev.novus.ui.render.world;

import java.util.UUID;

/**
 * Abstraction over world-space Display Entity spawning, updating, per-viewer visibility, and removal.
 * <p>
 * Decouples {@link WorldRendererBackend} and {@link WorldEntityTracker} from CraftBukkit/Paper
 * internals so unit tests can run deterministically without a live server.
 */
public interface DisplayEntityGateway {

    /**
     * Spawns a Display Entity visible ONLY to {@code viewerId} and returns its handle.
     */
    DisplayEntityHandle spawn(UUID viewerId, UUID worldId, WorldPanelPlane plane, DisplaySpec spec);

    /**
     * Updates an existing Display Entity's metadata/transform in place.
     */
    void update(UUID viewerId, WorldPanelPlane plane, DisplayEntityHandle handle, DisplaySpec spec);

    /**
     * Removes a Display Entity from the world. Must be safe and idempotent if already removed.
     */
    void remove(DisplayEntityHandle handle);

    /**
     * Ensures {@code handle} is visible only to {@code viewerId} (e.g., {@code visibleByDefault(false)}
     * + {@code viewer.showEntity(plugin, entity)}).
     */
    default void enforcePerViewerVisibility(UUID viewerId, DisplayEntityHandle handle) {
        // Implemented by Paper gateway; no-op for in-memory test gateways.
    }
}
