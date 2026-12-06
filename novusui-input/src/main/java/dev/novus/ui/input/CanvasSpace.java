package dev.novus.ui.input;

/**
 * Defines a virtual canvas coordinate space and maps between normalized {@code 0..1}
 * coordinates and virtual pixel coordinates (e.g. {@code 1920x1080} or {@code 1024}-height).
 */
public record CanvasSpace(float width, float height) {

    public static final CanvasSpace HD_1080 = new CanvasSpace(1920f, 1080f);
    public static final CanvasSpace HEIGHT_1024_16_9 = fromHeight(1024f, 16f / 9f);
    public static final CanvasSpace HEIGHT_1024_4_3 = fromHeight(1024f, 4f / 3f);

    public CanvasSpace {
        if (width <= 0f || !Float.isFinite(width)) {
            throw new IllegalArgumentException("width must be positive and finite: " + width);
        }
        if (height <= 0f || !Float.isFinite(height)) {
            throw new IllegalArgumentException("height must be positive and finite: " + height);
        }
    }

    public static CanvasSpace fromHeight(float height, float aspectRatio) {
        if (aspectRatio <= 0f || !Float.isFinite(aspectRatio)) {
            throw new IllegalArgumentException("aspectRatio must be positive and finite: " + aspectRatio);
        }
        return new CanvasSpace(height * aspectRatio, height);
    }

    public float toVirtualX(float normX) {
        return clampNorm(normX) * width;
    }

    public float toVirtualY(float normY) {
        return clampNorm(normY) * height;
    }

    public float toNormX(float virtualX) {
        return clampNorm(virtualX / width);
    }

    public float toNormY(float virtualY) {
        return clampNorm(virtualY / height);
    }

    public PointerState fromNormalized(
            float normX,
            float normY,
            boolean primaryDown,
            boolean secondaryDown,
            long timestampNanos
    ) {
        float nx = clampNorm(normX);
        float ny = clampNorm(normY);
        return new PointerState(nx, ny, nx * width, ny * height, primaryDown, secondaryDown, timestampNanos);
    }

    public PointerState fromVirtual(
            float virtualX,
            float virtualY,
            boolean primaryDown,
            boolean secondaryDown,
            long timestampNanos
    ) {
        float nx = toNormX(virtualX);
        float ny = toNormY(virtualY);
        return new PointerState(nx, ny, nx * width, ny * height, primaryDown, secondaryDown, timestampNanos);
    }

    public PointerState center(long timestampNanos) {
        return PointerState.center(width, height, timestampNanos);
    }

    public static float clampNorm(float value) {
        if (Float.isNaN(value)) {
            return 0.5f;
        }
        return Math.max(0f, Math.min(1f, value));
    }
}
