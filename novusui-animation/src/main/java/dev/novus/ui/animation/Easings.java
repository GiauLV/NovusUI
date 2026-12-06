package dev.novus.ui.animation;

/**
 * Standard easing functions and parameterized cubic-bezier curves.
 */
public final class Easings {

    public static final EasingFunction LINEAR = t -> clamp01(t);

    public static final EasingFunction EASE_IN = t -> {
        float c = clamp01(t);
        return c * c;
    };

    public static final EasingFunction EASE_OUT = t -> {
        float c = clamp01(t);
        return 1f - (1f - c) * (1f - c);
    };

    public static final EasingFunction EASE_IN_OUT = t -> {
        float c = clamp01(t);
        return c < 0.5f
                ? 2f * c * c
                : 1f - (float) Math.pow(-2f * c + 2f, 2) / 2f;
    };

    public static final EasingFunction CUBIC_IN = t -> {
        float c = clamp01(t);
        return c * c * c;
    };

    public static final EasingFunction CUBIC_OUT = t -> {
        float c = clamp01(t);
        float inv = 1f - c;
        return 1f - inv * inv * inv;
    };

    public static final EasingFunction CUBIC_IN_OUT = t -> {
        float c = clamp01(t);
        return c < 0.5f
                ? 4f * c * c * c
                : 1f - (float) Math.pow(-2f * c + 2f, 3) / 2f;
    };

    private Easings() {
    }

    public static EasingFunction cubicBezier(float x1, float y1, float x2, float y2) {
        return t -> {
            float targetX = clamp01(t);
            if (targetX <= 0f) return 0f;
            if (targetX >= 1f) return 1f;

            float low = 0f;
            float high = 1f;
            float u = targetX;
            for (int i = 0; i < 16; i++) {
                float x = sampleBezier(u, x1, x2);
                if (Math.abs(x - targetX) < 1e-5f) {
                    break;
                }
                if (x < targetX) {
                    low = u;
                } else {
                    high = u;
                }
                u = (low + high) * 0.5f;
            }
            return sampleBezier(u, y1, y2);
        };
    }

    private static float sampleBezier(float u, float p1, float p2) {
        float inv = 1f - u;
        return 3f * inv * inv * u * p1 + 3f * inv * u * u * p2 + u * u * u;
    }

    static float clamp01(float t) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        return t;
    }
}
