package dev.novus.ui.layout;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Deterministic layout output for a {@link dev.novus.ui.document.UiPage}.
 */
public record LayoutTree(
        String pageId,
        float viewportWidth,
        float viewportHeight,
        LayoutNode root,
        Map<String, LayoutNode> byId,
        List<LayoutNode> zOrdered
) {
    public LayoutTree {
        byId = byId == null ? Map.of() : Map.copyOf(byId);
        zOrdered = zOrdered == null ? List.of() : List.copyOf(zOrdered);
    }

    public Optional<LayoutNode> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(byId.get(id));
    }
}
