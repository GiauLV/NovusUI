package dev.novus.ui.input;

import java.util.Objects;

/**
 * Maps player yaw/pitch deltas into normalized and virtual pointer coordinates.
 * Never mutates or resets player rotation; tracks relative look deltas instead.
 */
public final class AimTracker {

    private AimConfig config;
    private boolean initialized;
    private float lastYaw;
    private float lastPitch;
    private float targetNormX;
    private float targetNormY;
    private float currentNormX;
    private float currentNormY;
    private boolean primaryDown;
    private boolean secondaryDown;
    private long lastTimestampNanos;

    public AimTracker() {
        this(AimConfig.defaults());
    }

    public AimTracker(AimConfig config) {
        this.config = Objects.requireNonNull(config, "config");
        resetToCenter(0L);
    }

    public AimConfig config() {
        return config;
    }

    public void setConfig(AimConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public void resetToCenter(long timestampNanos) {
        this.initialized = false;
        this.targetNormX = 0.5f;
        this.targetNormY = 0.5f;
        this.currentNormX = 0.5f;
        this.currentNormY = 0.5f;
        this.primaryDown = false;
        this.secondaryDown = false;
        this.lastTimestampNanos = timestampNanos;
    }

    public void reset(PointerState state) {
        Objects.requireNonNull(state, "state");
        this.initialized = false;
        this.targetNormX = CanvasSpace.clampNorm(state.normX());
        this.targetNormY = CanvasSpace.clampNorm(state.normY());
        this.currentNormX = this.targetNormX;
        this.currentNormY = this.targetNormY;
        this.primaryDown = state.primaryDown();
        this.secondaryDown = state.secondaryDown();
        this.lastTimestampNanos = state.timestampNanos();
    }

    /**
     * Applies a new look sample (yaw/pitch in degrees) and returns the updated {@link PointerState}.
     * The first sample establishes the rotation baseline without moving the cursor.
     */
    public PointerState updateLook(float yaw, float pitch, long timestampNanos) {
        if (!initialized) {
            this.lastYaw = yaw;
            this.lastPitch = pitch;
            this.initialized = true;
            this.lastTimestampNanos = timestampNanos;
            return currentState();
        }

        float deltaYaw = wrapDegrees(yaw - lastYaw);
        float deltaPitch = pitch - lastPitch;
        this.lastYaw = yaw;
        this.lastPitch = pitch;
        this.lastTimestampNanos = timestampNanos;

        float dxNorm = (deltaYaw / config.yawSpanDegrees()) * config.sensitivityX();
        float dyNorm = (deltaPitch / config.pitchSpanDegrees()) * config.sensitivityY();

        targetNormX = CanvasSpace.clampNorm(targetNormX + dxNorm);
        targetNormY = CanvasSpace.clampNorm(targetNormY + dyNorm);

        if (config.rawMode() || config.smoothing() <= 0f) {
            currentNormX = targetNormX;
            currentNormY = targetNormY;
        } else {
            float alpha = 1.0f - config.smoothing();
            currentNormX = CanvasSpace.clampNorm(currentNormX + (targetNormX - currentNormX) * alpha);
            currentNormY = CanvasSpace.clampNorm(currentNormY + (targetNormY - currentNormY) * alpha);
        }

        return currentState();
    }

    public PointerState updateLook(AimSample sample) {
        Objects.requireNonNull(sample, "sample");
        return updateLook(sample.yaw(), sample.pitch(), sample.timestampNanos());
    }

    /**
     * Advances exponential smoothing toward the target position when no new rotation delta arrived.
     */
    public PointerState stepSmoothing(long timestampNanos) {
        this.lastTimestampNanos = timestampNanos;
        if (config.rawMode() || config.smoothing() <= 0f) {
            currentNormX = targetNormX;
            currentNormY = targetNormY;
        } else {
            float alpha = 1.0f - config.smoothing();
            currentNormX = CanvasSpace.clampNorm(currentNormX + (targetNormX - currentNormX) * alpha);
            currentNormY = CanvasSpace.clampNorm(currentNormY + (targetNormY - currentNormY) * alpha);
        }
        return currentState();
    }

    public PointerState setButtons(boolean primaryDown, boolean secondaryDown, long timestampNanos) {
        this.primaryDown = primaryDown;
        this.secondaryDown = secondaryDown;
        this.lastTimestampNanos = timestampNanos;
        return currentState();
    }

    public PointerState currentState() {
        return config.canvasSpace().fromNormalized(
                currentNormX,
                currentNormY,
                primaryDown,
                secondaryDown,
                lastTimestampNanos
        );
    }

    public float targetNormX() {
        return targetNormX;
    }

    public float targetNormY() {
        return targetNormY;
    }

    public static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0f;
        if (wrapped >= 180.0f) {
            wrapped -= 360.0f;
        }
        if (wrapped < -180.0f) {
            wrapped += 360.0f;
        }
        return wrapped;
    }
}
