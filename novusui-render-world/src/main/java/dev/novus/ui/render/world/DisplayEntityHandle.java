package dev.novus.ui.render.world;

import java.util.UUID;

/**
 * Handle to a spawned world-space Display Entity owned by a single viewer session.
 */
public record DisplayEntityHandle(
        UUID entityId,
        String nodeId,
        DisplayKind kind,
        UUID viewerId,
        UUID worldId
) {}
