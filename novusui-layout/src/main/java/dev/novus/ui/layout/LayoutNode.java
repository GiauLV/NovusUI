package dev.novus.ui.layout;

import java.util.List;

/**
 * Computed layout geometry for a single component.
 */
public record LayoutNode(
        String componentId,
        Rect bounds,
        Rect clipBounds,
        int zOrder,
        boolean visible,
        List<LayoutNode> children
) {
    public LayoutNode {
        children = children == null ? List.of() : List.copyOf(children);
    }
}
