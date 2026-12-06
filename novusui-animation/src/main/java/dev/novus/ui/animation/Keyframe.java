package dev.novus.ui.animation;

import java.util.Objects;

/**
 * Single keyframe at {@code timeSeconds} holding a scalar {@code value} and easing curve to the next keyframe.
 */
public record Keyframe(float timeSeconds, float value, EasingFunction easing) {

    public Keyframe {
        if (timeSeconds < 0f || !Float.isFinite(timeSeconds)) {
            throw new IllegalArgumentException("timeSeconds must be finite and >= 0, got " + timeSeconds);
        }
        easing = Objects.requireNonNullElse(easing, Easings.LINEAR);
    }

    public Keyframe(float timeSeconds, float value) {
        this(timeSeconds, value, Easings.LINEAR);
    }
}
