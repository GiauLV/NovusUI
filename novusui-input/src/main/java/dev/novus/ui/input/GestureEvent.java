package dev.novus.ui.input;

/**
 * Interpreted input gesture with drag/click discrimination metadata.
 */
public record GestureEvent(
        GestureType type,
        PointerState pointer,
        float pressVirtualX,
        float pressVirtualY,
        float deltaX,
        float deltaY,
        float totalDeltaX,
        float totalDeltaY,
        float distancePx,
        boolean primaryButton,
        boolean secondaryButton,
        int keyCode,
        float scrollDelta,
        String text,
        boolean focused,
        long timestampNanos
) {
}
