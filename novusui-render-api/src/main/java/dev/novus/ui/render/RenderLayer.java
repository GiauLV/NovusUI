package dev.novus.ui.render;

/**
 * Logical render layers for dirty-tracked partial updates.
 */
public enum RenderLayer {
    STATIC,
    DYNAMIC,
    HOVER,
    CURSOR,
    ANIMATION
}
