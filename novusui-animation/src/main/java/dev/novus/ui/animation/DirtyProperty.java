package dev.novus.ui.animation;

/**
 * Interpolated property change emitted only when the property value changed on a tick.
 */
public record DirtyProperty(String componentId, String property, float value) {
}
