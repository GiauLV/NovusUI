package dev.novus.ui.input;

/**
 * High-level pointer and input gesture types produced by {@link PointerGestureTracker}.
 */
public enum GestureType {
    MOVE,
    PRESS,
    HOLD,
    CLICK,
    DRAG_START,
    DRAG_MOVE,
    DRAG_END,
    RELEASE,
    SCROLL,
    KEY,
    TEXT,
    FOCUS,
    WINDOW
}
