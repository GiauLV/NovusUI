package dev.novus.ui.render.world;

import java.util.Optional;
import java.util.UUID;

/**
 * Provides a viewer's current world ID and eye pose for placing a {@link WorldPanelPlane}
 * and computing {@link AimRaycaster} intersections.
 */
@FunctionalInterface
public interface ViewerPoseProvider {

    Optional<ViewerPose> getPose(UUID playerId);

    record ViewerPose(UUID worldId, Vec3 eyePosition, float yawDeg, float pitchDeg) {}
}
