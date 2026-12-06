package dev.novus.ui.render.world;

/**
 * 3D rectangular UI panel plane in world space.
 * <p>
 * {@code origin} is the top-left corner of the virtual canvas ({@code virtualX = 0, virtualY = 0}).
 * {@code right} is a unit vector pointing along +virtualX, {@code down} is a unit vector pointing
 * along +virtualY, and {@code normal} points toward the viewer.
 */
public record WorldPanelPlane(
        Vec3 origin,
        Vec3 right,
        Vec3 down,
        Vec3 normal,
        double widthMeters,
        double heightMeters,
        float virtualWidth,
        float virtualHeight,
        float yawDeg,
        float pitchDeg
) {

    public WorldPanelPlane {
        if (widthMeters <= 0.0 || heightMeters <= 0.0) {
            throw new IllegalArgumentException("Panel physical dimensions must be positive");
        }
        if (virtualWidth <= 0.0f || virtualHeight <= 0.0f) {
            throw new IllegalArgumentException("Panel virtual dimensions must be positive");
        }
        right = right.normalize();
        down = down.normalize();
        normal = normal.normalize();
    }

    /**
     * Places a flat panel {@code distanceMeters} in front of a viewer's eye pose, facing the viewer.
     */
    public static WorldPanelPlane fromViewerPose(
            Vec3 eyePos,
            float yawDeg,
            float pitchDeg,
            double distanceMeters,
            double widthMeters,
            double heightMeters,
            float virtualWidth,
            float virtualHeight
    ) {
        Vec3 forward = Vec3.fromYawPitch(yawDeg, pitchDeg);
        Vec3 worldUp = new Vec3(0.0, 1.0, 0.0);

        // If looking nearly straight up/down, fall back to horizontal yaw for right axis.
        Vec3 right = forward.cross(worldUp);
        if (right.lengthSquared() < 1e-6) {
            double yawRad = Math.toRadians(yawDeg);
            right = new Vec3(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
        }
        right = right.normalize();

        // Screen +Y points down in 2D UI space: forward x right = down.
        Vec3 down = forward.cross(right).normalize();
        Vec3 normal = forward.scale(-1.0).normalize();

        Vec3 center = eyePos.add(forward.scale(distanceMeters));
        Vec3 origin = center
                .subtract(right.scale(widthMeters * 0.5))
                .subtract(down.scale(heightMeters * 0.5));

        return new WorldPanelPlane(
                origin,
                right,
                down,
                normal,
                widthMeters,
                heightMeters,
                virtualWidth,
                virtualHeight,
                yawDeg,
                pitchDeg
        );
    }

    /**
     * Maps a 2D virtual canvas coordinate and a viewer-facing z-offset (in meters)
     * into a 3D world-space coordinate.
     */
    public Vec3 toWorldPosition(float virtualX, float virtualY, double zOffsetMeters) {
        double nx = virtualX / virtualWidth;
        double ny = virtualY / virtualHeight;
        return origin
                .add(right.scale(nx * widthMeters))
                .add(down.scale(ny * heightMeters))
                .add(normal.scale(zOffsetMeters));
    }

    public double metersPerVirtualX() {
        return widthMeters / virtualWidth;
    }

    public double metersPerVirtualY() {
        return heightMeters / virtualHeight;
    }
}
