package dev.novus.ui.render.world;

/**
 * Immutable 3D vector in world-space meters.
 */
public record Vec3(double x, double y, double z) {

    public static final Vec3 ZERO = new Vec3(0.0, 0.0, 0.0);

    public Vec3 add(Vec3 other) {
        return new Vec3(x + other.x, y + other.y, z + other.z);
    }

    public Vec3 subtract(Vec3 other) {
        return new Vec3(x - other.x, y - other.y, z - other.z);
    }

    public Vec3 scale(double factor) {
        return new Vec3(x * factor, y * factor, z * factor);
    }

    public double dot(Vec3 other) {
        return x * other.x + y * other.y + z * other.z;
    }

    public Vec3 cross(Vec3 other) {
        return new Vec3(
                y * other.z - z * other.y,
                z * other.x - x * other.z,
                x * other.y - y * other.x
        );
    }

    public double lengthSquared() {
        return x * x + y * y + z * z;
    }

    public double length() {
        return Math.sqrt(lengthSquared());
    }

    public Vec3 normalize() {
        double len = length();
        if (len < 1e-9) {
            return ZERO;
        }
        return scale(1.0 / len);
    }

    /**
     * Converts Minecraft yaw (degrees, 0 = +Z, 90 = -X) and pitch (degrees, +90 = down, -90 = up)
     * into a unit forward look vector.
     */
    public static Vec3 fromYawPitch(float yawDeg, float pitchDeg) {
        double yawRad = Math.toRadians(yawDeg);
        double pitchRad = Math.toRadians(pitchDeg);
        double cosPitch = Math.cos(pitchRad);
        double vx = -Math.sin(yawRad) * cosPitch;
        double vy = -Math.sin(pitchRad);
        double vz = Math.cos(yawRad) * cosPitch;
        return new Vec3(vx, vy, vz).normalize();
    }
}
