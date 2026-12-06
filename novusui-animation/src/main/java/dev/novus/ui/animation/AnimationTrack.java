package dev.novus.ui.animation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Keyframed scalar animation track targeting a single {@code (componentId, property)} pair.
 */
public final class AnimationTrack {

    private final String componentId;
    private final String property;
    private final List<Keyframe> keyframes;
    private final LoopMode loopMode;
    private final float durationSeconds;

    public AnimationTrack(String componentId, String property, List<Keyframe> keyframes) {
        this(componentId, property, keyframes, LoopMode.ONCE);
    }

    public AnimationTrack(String componentId, String property, List<Keyframe> keyframes, LoopMode loopMode) {
        this.componentId = Objects.requireNonNull(componentId, "componentId");
        this.property = Objects.requireNonNull(property, "property");
        Objects.requireNonNull(keyframes, "keyframes");
        if (keyframes.isEmpty()) {
            throw new IllegalArgumentException("AnimationTrack requires at least one keyframe");
        }
        List<Keyframe> sorted = new ArrayList<>(keyframes);
        sorted.sort(Comparator.comparingDouble(Keyframe::timeSeconds));
        this.keyframes = List.copyOf(sorted);
        this.loopMode = Objects.requireNonNullElse(loopMode, LoopMode.ONCE);
        this.durationSeconds = this.keyframes.get(this.keyframes.size() - 1).timeSeconds();
    }

    public String componentId() {
        return componentId;
    }

    public String property() {
        return property;
    }

    public List<Keyframe> keyframes() {
        return keyframes;
    }

    public LoopMode loopMode() {
        return loopMode;
    }

    public float durationSeconds() {
        return durationSeconds;
    }

    public float evaluate(float elapsedSeconds, boolean reducedMotion) {
        if (keyframes.size() == 1 || reducedMotion || durationSeconds <= 0f) {
            return keyframes.get(keyframes.size() - 1).value();
        }
        float localTime = mapTime(Math.max(0f, elapsedSeconds));
        if (localTime <= keyframes.get(0).timeSeconds()) {
            return keyframes.get(0).value();
        }
        if (localTime >= durationSeconds) {
            return keyframes.get(keyframes.size() - 1).value();
        }

        for (int i = 0; i < keyframes.size() - 1; i++) {
            Keyframe k0 = keyframes.get(i);
            Keyframe k1 = keyframes.get(i + 1);
            if (localTime >= k0.timeSeconds() && localTime <= k1.timeSeconds()) {
                float span = k1.timeSeconds() - k0.timeSeconds();
                if (span <= 0f) {
                    return k1.value();
                }
                float t = (localTime - k0.timeSeconds()) / span;
                float eased = k0.easing().apply(t);
                return k0.value() + (k1.value() - k0.value()) * eased;
            }
        }
        return keyframes.get(keyframes.size() - 1).value();
    }

    private float mapTime(float elapsed) {
        return switch (loopMode) {
            case ONCE -> Math.min(elapsed, durationSeconds);
            case LOOP -> elapsed % durationSeconds;
            case PING_PONG -> {
                float cycle = durationSeconds * 2f;
                float mod = elapsed % cycle;
                yield mod <= durationSeconds ? mod : cycle - mod;
            }
        };
    }
}
