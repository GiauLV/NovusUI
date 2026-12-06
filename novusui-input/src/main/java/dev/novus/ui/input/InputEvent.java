package dev.novus.ui.input;

/**
 * Immutable input event delivered to the UI runtime.
 */
public record InputEvent(
        InputEventType type,
        PointerState pointer,
        int keyCode,
        float scrollDelta,
        String text,
        boolean focused,
        long timestampNanos
) {
}
