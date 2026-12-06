package dev.novus.ui.layout;

/**
 * Viewport scaling strategies for mapping page design coordinates to viewport coordinates.
 */
public enum ScaleMode {
    /** Uniformly scale to fit inside the viewport, preserving aspect ratio and centering. */
    FIT,
    /** Uniformly scale to cover the entire viewport, preserving aspect ratio and centering. */
    FILL,
    /** Non-uniformly stretch to fill the exact viewport dimensions. */
    STRETCH,
    /** No scaling; 1:1 page coordinates. */
    NONE
}
