package dev.novus.ui.input;

/**
 * Backend-neutral pointer state in normalized (0..1) and virtual (e.g., 1920x1080) coordinates.
 */
public record PointerState(
        float normX,
        float normY,
        float virtualX,
        float virtualY,
        boolean primaryDown,
        boolean secondaryDown,
        long timestampNanos
) {
    public static PointerState center(float virtualWidth, float virtualHeight, long timestampNanos) {
        return new PointerState(0.5f, 0.5f, virtualWidth * 0.5f, virtualHeight * 0.5f, false, false, timestampNanos);
    }
}
