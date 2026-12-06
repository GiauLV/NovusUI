package dev.novus.ui.animation;

/**
 * Easing curve mapping normalized progress {@code t in [0, 1]} to an eased factor.
 */
@FunctionalInterface
public interface EasingFunction {

    float apply(float t);
}
