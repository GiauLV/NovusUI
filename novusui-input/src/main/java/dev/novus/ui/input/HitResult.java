package dev.novus.ui.input;

import dev.novus.ui.layout.Rect;

/**
 * Result of hit-testing a pointer against a {@link dev.novus.ui.layout.LayoutTree}.
 */
public record HitResult(
        String componentId,
        Rect bounds,
        int zOrder,
        float localX,
        float localY
) {
}
