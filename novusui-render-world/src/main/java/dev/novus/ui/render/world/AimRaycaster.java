package dev.novus.ui.render.world;

import dev.novus.ui.input.PointerState;

import java.util.Optional;

/**
 * Pure-math ray-plane intersection pointer for POC-B world-space panels.
 * <p>
 * Computes where a player's aim ray intersects a {@link WorldPanelPlane} without
 * forcing {@code GameMode.SPECTATOR} or locking client camera rotation.
 */
public final class AimRaycaster {

    private static final double EPSILON = 1e-7;

    private final double maxDistanceMeters;

    public AimRaycaster() {
        this(16.0);
    }

    public AimRaycaster(double maxDistanceMeters) {
        if (maxDistanceMeters <= 0.0) {
            throw new IllegalArgumentException("maxDistanceMeters must be positive");
        }
        this.maxDistanceMeters = maxDistanceMeters;
    }

    public double maxDistanceMeters() {
        return maxDistanceMeters;
    }

    /**
     * Intersects an eye ray (from {@code yawDeg}, {@code pitchDeg}) with {@code plane}.
     */
    public Optional<RayHit> raycast(Vec3 rayOrigin, float yawDeg, float pitchDeg, WorldPanelPlane plane) {
        return raycast(rayOrigin, Vec3.fromYawPitch(yawDeg, pitchDeg), plane);
    }

    /**
     * Intersects a ray {@code rayOrigin + t * rayDirection} with {@code plane}.
     * Returns empty if the ray is parallel to the plane, points away, or exceeds {@code maxDistanceMeters}.
     */
    public Optional<RayHit> raycast(Vec3 rayOrigin, Vec3 rayDirection, WorldPanelPlane plane) {
        Vec3 dir = rayDirection.normalize();
        double denom = dir.dot(plane.normal());
        if (Math.abs(denom) < EPSILON) {
            return Optional.empty();
        }

        double t = plane.origin().subtract(rayOrigin).dot(plane.normal()) / denom;
        if (t < 0.0 || t > maxDistanceMeters) {
            return Optional.empty();
        }

        Vec3 hitPoint = rayOrigin.add(dir.scale(t));
        Vec3 local = hitPoint.subtract(plane.origin());

        double uMeters = local.dot(plane.right());
        double vMeters = local.dot(plane.down());

        float normX = (float) (uMeters / plane.widthMeters());
        float normY = (float) (vMeters / plane.heightMeters());
        boolean inside = normX >= 0.0f && normX <= 1.0f && normY >= 0.0f && normY <= 1.0f;

        float virtualX = normX * plane.virtualWidth();
        float virtualY = normY * plane.virtualHeight();

        return Optional.of(new RayHit(t, hitPoint, normX, normY, virtualX, virtualY, inside));
    }

    /**
     * Raycasts against {@code plane} and converts the hit into a {@link PointerState}.
     * When {@code clampToPanel} is true, hits outside the panel rectangle are clamped to {@code [0..1]}.
     * When {@code clampToPanel} is false, hits outside the panel return empty.
     */
    public Optional<PointerState> toPointerState(
            Vec3 rayOrigin,
            float yawDeg,
            float pitchDeg,
            WorldPanelPlane plane,
            boolean primaryDown,
            boolean secondaryDown,
            boolean clampToPanel,
            long timestampNanos
    ) {
        Optional<RayHit> hitOpt = raycast(rayOrigin, yawDeg, pitchDeg, plane);
        if (hitOpt.isEmpty()) {
            return Optional.empty();
        }
        RayHit hit = hitOpt.get();
        if (!hit.insidePanel() && !clampToPanel) {
            return Optional.empty();
        }

        float nx = Math.max(0.0f, Math.min(1.0f, hit.normX()));
        float ny = Math.max(0.0f, Math.min(1.0f, hit.normY()));
        float vx = nx * plane.virtualWidth();
        float vy = ny * plane.virtualHeight();
        return Optional.of(new PointerState(nx, ny, vx, vy, primaryDown, secondaryDown, timestampNanos));
    }

    /**
     * Result of intersecting an aim ray with a {@link WorldPanelPlane}.
     */
    public record RayHit(
            double distanceMeters,
            Vec3 worldPoint,
            float normX,
            float normY,
            float virtualX,
            float virtualY,
            boolean insidePanel
    ) {}
}
