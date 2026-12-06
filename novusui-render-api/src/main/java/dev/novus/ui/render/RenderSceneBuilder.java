package dev.novus.ui.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Fluent builder for constructing immutable {@link RenderScene} snapshots.
 */
public final class RenderSceneBuilder {

    private final UUID sessionId;
    private final String pageId;
    private final float viewportWidth;
    private final float viewportHeight;
    private final Map<RenderLayer, List<RenderNode>> layers = new EnumMap<>(RenderLayer.class);
    private boolean sortByZOrder;

    private RenderSceneBuilder(UUID sessionId, String pageId, float viewportWidth, float viewportHeight) {
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId");
        this.pageId = Objects.requireNonNull(pageId, "pageId");
        this.viewportWidth = viewportWidth;
        this.viewportHeight = viewportHeight;
    }

    public static RenderSceneBuilder create(UUID sessionId, String pageId, float viewportWidth, float viewportHeight) {
        return new RenderSceneBuilder(sessionId, pageId, viewportWidth, viewportHeight);
    }

    public RenderSceneBuilder add(RenderLayer layer, RenderNode node) {
        Objects.requireNonNull(layer, "layer");
        Objects.requireNonNull(node, "node");
        layers.computeIfAbsent(layer, _ -> new ArrayList<>()).add(node);
        return this;
    }

    public RenderSceneBuilder addAll(RenderLayer layer, List<RenderNode> nodes) {
        Objects.requireNonNull(layer, "layer");
        if (nodes != null && !nodes.isEmpty()) {
            layers.computeIfAbsent(layer, _ -> new ArrayList<>()).addAll(nodes);
        }
        return this;
    }

    public RenderSceneBuilder sortByZOrder(boolean sort) {
        this.sortByZOrder = sort;
        return this;
    }

    public RenderScene build() {
        Map<RenderLayer, List<RenderNode>> frozen = new EnumMap<>(RenderLayer.class);
        for (Map.Entry<RenderLayer, List<RenderNode>> entry : layers.entrySet()) {
            List<RenderNode> list = new ArrayList<>(entry.getValue());
            if (sortByZOrder) {
                list.sort(Comparator.comparingInt(RenderNode::zOrder));
            }
            frozen.put(entry.getKey(), List.copyOf(list));
        }
        return new RenderScene(sessionId, pageId, viewportWidth, viewportHeight, frozen);
    }
}
