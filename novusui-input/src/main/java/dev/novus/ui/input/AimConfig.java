package dev.novus.ui.input;

/**
 * Configuration for look/aim tracking, coordinate mapping, smoothing, and drag discrimination.
 */
public record AimConfig(
        CanvasSpace canvasSpace,
        float sensitivityX,
        float sensitivityY,
        float yawSpanDegrees,
        float pitchSpanDegrees,
        float smoothing,
        boolean rawMode,
        float dragThresholdPx
) {
    public AimConfig {
        if (canvasSpace == null) {
            throw new IllegalArgumentException("canvasSpace must not be null");
        }
        if (sensitivityX <= 0f || !Float.isFinite(sensitivityX)) {
            throw new IllegalArgumentException("sensitivityX must be positive and finite");
        }
        if (sensitivityY <= 0f || !Float.isFinite(sensitivityY)) {
            throw new IllegalArgumentException("sensitivityY must be positive and finite");
        }
        if (yawSpanDegrees <= 0f || !Float.isFinite(yawSpanDegrees)) {
            throw new IllegalArgumentException("yawSpanDegrees must be positive and finite");
        }
        if (pitchSpanDegrees <= 0f || !Float.isFinite(pitchSpanDegrees)) {
            throw new IllegalArgumentException("pitchSpanDegrees must be positive and finite");
        }
        if (smoothing < 0f || smoothing >= 1f || !Float.isFinite(smoothing)) {
            throw new IllegalArgumentException("smoothing must be in [0.0, 1.0)");
        }
        if (dragThresholdPx < 0f || !Float.isFinite(dragThresholdPx)) {
            throw new IllegalArgumentException("dragThresholdPx must be >= 0");
        }
    }

    public static AimConfig defaults() {
        return new AimConfig(
                CanvasSpace.HD_1080,
                1.0f,
                1.0f,
                90.0f,
                60.0f,
                0.35f,
                false,
                3.0f
        );
    }

    public AimConfig withCanvasSpace(CanvasSpace space) {
        return new AimConfig(space, sensitivityX, sensitivityY, yawSpanDegrees, pitchSpanDegrees, smoothing, rawMode, dragThresholdPx);
    }

    public AimConfig withSensitivity(float sx, float sy) {
        return new AimConfig(canvasSpace, sx, sy, yawSpanDegrees, pitchSpanDegrees, smoothing, rawMode, dragThresholdPx);
    }

    public AimConfig withSmoothing(float value) {
        return new AimConfig(canvasSpace, sensitivityX, sensitivityY, yawSpanDegrees, pitchSpanDegrees, value, rawMode, dragThresholdPx);
    }

    public AimConfig withRawMode(boolean raw) {
        return new AimConfig(canvasSpace, sensitivityX, sensitivityY, yawSpanDegrees, pitchSpanDegrees, smoothing, raw, dragThresholdPx);
    }

    public AimConfig withDragThresholdPx(float thresholdPx) {
        return new AimConfig(canvasSpace, sensitivityX, sensitivityY, yawSpanDegrees, pitchSpanDegrees, smoothing, rawMode, thresholdPx);
    }
}
