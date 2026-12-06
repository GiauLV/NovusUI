package dev.novus.ui.render;

import dev.novus.ui.layout.Rect;

import java.util.List;

/**
 * Backend-neutral render primitive tree.
 */
public sealed interface RenderNode permits
        RenderNode.RectNode,
        RenderNode.GlyphRunNode,
        RenderNode.SpriteNode,
        RenderNode.ItemNode,
        RenderNode.ClipNode,
        RenderNode.LayerNode {

    String id();

    int zOrder();

    record RectNode(String id, int zOrder, Rect bounds, int argbColor, float cornerRadius) implements RenderNode {}

    record GlyphRunNode(String id, int zOrder, Rect bounds, String text, String fontId, int argbColor, float scale) implements RenderNode {}

    record SpriteNode(String id, int zOrder, Rect bounds, String assetId, int tintArgb) implements RenderNode {}

    record ItemNode(String id, int zOrder, Rect bounds, String materialKey, int amount) implements RenderNode {}

    record ClipNode(String id, int zOrder, Rect clipBounds, List<RenderNode> children) implements RenderNode {
        public ClipNode {
            children = children == null ? List.of() : List.copyOf(children);
        }
    }

    record LayerNode(String id, int zOrder, RenderLayer layer, List<RenderNode> children) implements RenderNode {
        public LayerNode {
            children = children == null ? List.of() : List.copyOf(children);
        }
    }
}
