package dev.novus.ui.render;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Dirty-tracking diff engine for {@link RenderScene} and {@link RenderNode} trees.
 */
public final class SceneDiffEngine {

    private SceneDiffEngine() {
    }

    /**
     * Computes a flat {@link SceneDiff} across all layers between {@code previous} and {@code current}.
     *
     * @param previous previous frame scene, or {@code null} for an initial frame
     * @param current  current frame scene, must not be {@code null}
     * @return frame-to-frame {@link SceneDiff}
     */
    public static SceneDiff diff(RenderScene previous, RenderScene current) {
        Objects.requireNonNull(current, "current");
        List<RenderNode> prevNodes = previous == null ? List.of() : flattenScene(previous);
        List<RenderNode> currNodes = flattenScene(current);
        return diffNodes(prevNodes, currNodes);
    }

    /**
     * Computes a {@link SceneDiff} between two node lists (flattening nested {@code ClipNode}/{@code LayerNode} trees).
     */
    public static SceneDiff diffNodes(List<RenderNode> previous, List<RenderNode> current) {
        Map<String, RenderNode> prevById = indexById(previous);
        Map<String, RenderNode> currById = indexById(current);

        List<RenderNode> added = new ArrayList<>();
        List<RenderNode> updated = new ArrayList<>();
        List<String> removedIds = new ArrayList<>();

        for (Map.Entry<String, RenderNode> entry : currById.entrySet()) {
            String id = entry.getKey();
            RenderNode curr = entry.getValue();
            RenderNode prev = prevById.get(id);
            if (prev == null) {
                added.add(curr);
            } else if (!prev.equals(curr)) {
                updated.add(curr);
            }
        }

        for (String prevId : prevById.keySet()) {
            if (!currById.containsKey(prevId)) {
                removedIds.add(prevId);
            }
        }

        return new SceneDiff(added, updated, removedIds);
    }

    /**
     * Computes per-layer {@link SceneDiff}s between {@code previous} and {@code current}.
     */
    public static Map<RenderLayer, SceneDiff> diffByLayer(RenderScene previous, RenderScene current) {
        Objects.requireNonNull(current, "current");
        Map<RenderLayer, SceneDiff> result = new EnumMap<>(RenderLayer.class);
        for (RenderLayer layer : RenderLayer.values()) {
            List<RenderNode> prevList = previous == null
                    ? List.of()
                    : previous.layers().getOrDefault(layer, List.of());
            List<RenderNode> currList = current.layers().getOrDefault(layer, List.of());
            SceneDiff layerDiff = diffNodes(prevList, currList);
            if (!layerDiff.isEmpty() || (previous == null && !currList.isEmpty())) {
                result.put(layer, layerDiff);
            }
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * Returns the set of {@link RenderLayer}s whose node trees changed between {@code previous} and {@code current}.
     * If {@code previous} is {@code null} or the {@code pageId}/viewport changed, all non-empty layers (and any previously
     * non-empty layers) are marked dirty.
     */
    public static Set<RenderLayer> dirtyLayers(RenderScene previous, RenderScene current) {
        Objects.requireNonNull(current, "current");
        EnumSet<RenderLayer> dirty = EnumSet.noneOf(RenderLayer.class);

        boolean fullInvalidate = previous == null
                || !Objects.equals(previous.pageId(), current.pageId())
                || Float.compare(previous.viewportWidth(), current.viewportWidth()) != 0
                || Float.compare(previous.viewportHeight(), current.viewportHeight()) != 0;

        for (RenderLayer layer : RenderLayer.values()) {
            List<RenderNode> prevList = previous == null
                    ? List.of()
                    : previous.layers().getOrDefault(layer, List.of());
            List<RenderNode> currList = current.layers().getOrDefault(layer, List.of());
            if (fullInvalidate) {
                if (!prevList.isEmpty() || !currList.isEmpty()) {
                    dirty.add(layer);
                }
            } else if (!prevList.equals(currList)) {
                dirty.add(layer);
            }
        }
        return Collections.unmodifiableSet(dirty);
    }

    /**
     * Flattens all layers of a {@link RenderScene} into a single list of {@link RenderNode}s.
     */
    public static List<RenderNode> flattenScene(RenderScene scene) {
        if (scene == null || scene.layers().isEmpty()) {
            return List.of();
        }
        List<RenderNode> all = new ArrayList<>();
        for (RenderLayer layer : RenderLayer.values()) {
            List<RenderNode> nodes = scene.layers().get(layer);
            if (nodes != null && !nodes.isEmpty()) {
                flattenInto(nodes, all);
            }
        }
        return List.copyOf(all);
    }

    /**
     * Flattens a list of {@link RenderNode}s, recursively expanding {@link RenderNode.ClipNode} and {@link RenderNode.LayerNode}.
     */
    public static List<RenderNode> flatten(List<RenderNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return List.of();
        }
        List<RenderNode> out = new ArrayList<>();
        flattenInto(nodes, out);
        return List.copyOf(out);
    }

    /**
     * Counts all nodes (including nested children) in {@code scene}.
     */
    public static int countNodes(RenderScene scene) {
        return flattenScene(scene).size();
    }

    /**
     * Returns {@code true} if the node has non-zero opacity / non-empty content.
     */
    public static boolean isVisible(RenderNode node) {
        if (node == null) {
            return false;
        }
        return switch (node) {
            case RenderNode.RectNode r -> ((r.argbColor() >>> 24) & 0xFF) > 0
                    && r.bounds().width() > 0f && r.bounds().height() > 0f;
            case RenderNode.GlyphRunNode g -> ((g.argbColor() >>> 24) & 0xFF) > 0
                    && g.text() != null && !g.text().isEmpty();
            case RenderNode.SpriteNode s -> ((s.tintArgb() >>> 24) & 0xFF) > 0
                    && s.assetId() != null && !s.assetId().isEmpty()
                    && s.bounds().width() > 0f && s.bounds().height() > 0f;
            case RenderNode.ItemNode i -> i.amount() > 0
                    && i.materialKey() != null && !i.materialKey().isEmpty();
            case RenderNode.ClipNode c -> !c.children().isEmpty()
                    && c.clipBounds().width() > 0f && c.clipBounds().height() > 0f;
            case RenderNode.LayerNode l -> !l.children().isEmpty();
        };
    }

    private static void flattenInto(List<RenderNode> nodes, List<RenderNode> out) {
        for (RenderNode node : nodes) {
            if (node == null) {
                continue;
            }
            out.add(node);
            switch (node) {
                case RenderNode.ClipNode clip -> flattenInto(clip.children(), out);
                case RenderNode.LayerNode layer -> flattenInto(layer.children(), out);
                case RenderNode.RectNode _, RenderNode.GlyphRunNode _, RenderNode.SpriteNode _, RenderNode.ItemNode _ -> {
                }
            }
        }
    }

    private static Map<String, RenderNode> indexById(List<RenderNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return Map.of();
        }
        Map<String, RenderNode> map = new LinkedHashMap<>();
        for (RenderNode node : flatten(nodes)) {
            map.put(node.id(), node);
        }
        return map;
    }
}
