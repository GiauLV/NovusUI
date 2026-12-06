package dev.novus.ui.render.world;

import dev.novus.ui.input.PointerState;
import dev.novus.ui.layout.Rect;
import dev.novus.ui.render.RenderLayer;
import dev.novus.ui.render.RenderNode;
import dev.novus.ui.render.RenderScene;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Maps backend-neutral {@link RenderNode} trees into {@link DisplaySpec} primitives
 * for world-space {@code TextDisplay}, {@code ItemDisplay}, and {@code BlockDisplay} entities.
 */
public final class DisplayNodeMapper {

    public static final String CURSOR_NODE_ID = "__novusui_world_cursor__";

    private final double zStepMeters;

    public DisplayNodeMapper() {
        this(WorldRendererConfig.DEFAULT.zStepMeters());
    }

    public DisplayNodeMapper(double zStepMeters) {
        if (zStepMeters <= 0.0) {
            throw new IllegalArgumentException("zStepMeters must be positive");
        }
        this.zStepMeters = zStepMeters;
    }

    /**
     * Maps all layers in a {@link RenderScene} into an ordered list of {@link DisplaySpec}s.
     */
    public List<DisplaySpec> mapScene(RenderScene scene, WorldPanelPlane plane, PointerState pointer, boolean includeCursor) {
        List<DisplaySpec> specs = new ArrayList<>();
        Rect viewportClip = new Rect(0f, 0f, plane.virtualWidth(), plane.virtualHeight());

        for (Map.Entry<RenderLayer, List<RenderNode>> entry : scene.layers().entrySet()) {
            int layerBaseZ = entry.getKey().ordinal() * 100;
            for (RenderNode node : entry.getValue()) {
                mapNodeRecursive(node, plane, viewportClip, layerBaseZ, specs);
            }
        }

        if (includeCursor && pointer != null) {
            specs.add(mapCursor(pointer, plane));
        }

        specs.sort(Comparator.comparingInt(DisplaySpec::zOrder));
        return List.copyOf(specs);
    }

    /**
     * Maps a single {@link RenderNode} (without scene layer context) into {@link DisplaySpec}s.
     */
    public List<DisplaySpec> mapNode(RenderNode node, WorldPanelPlane plane) {
        List<DisplaySpec> specs = new ArrayList<>();
        Rect viewportClip = new Rect(0f, 0f, plane.virtualWidth(), plane.virtualHeight());
        mapNodeRecursive(node, plane, viewportClip, 0, specs);
        return List.copyOf(specs);
    }

    public DisplaySpec mapCursor(PointerState pointer, WorldPanelPlane plane) {
        float vx = Math.max(0f, Math.min(plane.virtualWidth(), pointer.virtualX()));
        float vy = Math.max(0f, Math.min(plane.virtualHeight(), pointer.virtualY()));
        int cursorColor = pointer.primaryDown() ? 0xFF38BDF8 : 0xFFFFFFFF;
        int cursorZ = RenderLayer.CURSOR.ordinal() * 100 + 99;
        return new DisplaySpec(
                CURSOR_NODE_ID,
                DisplayKind.TEXT_DISPLAY,
                cursorZ,
                vx,
                vy,
                cursorZ * zStepMeters,
                0.04f,
                0.04f,
                cursorColor,
                "+",
                0.65f,
                null,
                1
        );
    }

    private void mapNodeRecursive(
            RenderNode node,
            WorldPanelPlane plane,
            Rect activeClip,
            int layerBaseZ,
            List<DisplaySpec> out
    ) {
        int zOrder = layerBaseZ + node.zOrder();
        double zOffset = zOrder * zStepMeters;

        switch (node) {
            case RenderNode.RectNode rect -> {
                Rect clipped = rect.bounds().intersect(activeClip);
                if (clipped.width() <= 0f || clipped.height() <= 0f) {
                    return;
                }
                float cx = clipped.x() + clipped.width() * 0.5f;
                float cy = clipped.y() + clipped.height() * 0.5f;
                float wMeters = (float) (clipped.width() * plane.metersPerVirtualX());
                float hMeters = (float) (clipped.height() * plane.metersPerVirtualY());
                // TextDisplay with background ARGB color renders crisp flat quads without block texture seams.
                out.add(new DisplaySpec(
                        rect.id(),
                        DisplayKind.TEXT_DISPLAY,
                        zOrder,
                        cx,
                        cy,
                        zOffset,
                        wMeters,
                        hMeters,
                        rect.argbColor(),
                        " ",
                        1.0f,
                        null,
                        1
                ));
            }
            case RenderNode.GlyphRunNode glyph -> {
                Rect clipped = glyph.bounds().intersect(activeClip);
                if (clipped.width() <= 0f || clipped.height() <= 0f) {
                    return;
                }
                float cx = clipped.x() + clipped.width() * 0.5f;
                float cy = clipped.y() + clipped.height() * 0.5f;
                float wMeters = (float) (clipped.width() * plane.metersPerVirtualX());
                float hMeters = (float) (clipped.height() * plane.metersPerVirtualY());
                out.add(new DisplaySpec(
                        glyph.id(),
                        DisplayKind.TEXT_DISPLAY,
                        zOrder,
                        cx,
                        cy,
                        zOffset,
                        wMeters,
                        hMeters,
                        glyph.argbColor(),
                        glyph.text(),
                        glyph.scale(),
                        null,
                        1
                ));
            }
            case RenderNode.SpriteNode sprite -> {
                Rect clipped = sprite.bounds().intersect(activeClip);
                if (clipped.width() <= 0f || clipped.height() <= 0f) {
                    return;
                }
                float cx = clipped.x() + clipped.width() * 0.5f;
                float cy = clipped.y() + clipped.height() * 0.5f;
                float wMeters = (float) (clipped.width() * plane.metersPerVirtualX());
                float hMeters = (float) (clipped.height() * plane.metersPerVirtualY());
                // Sprites map to BlockDisplay/TextDisplay placeholder in POC-B; BlockDisplay gives solid 3D panel feel.
                out.add(new DisplaySpec(
                        sprite.id(),
                        DisplayKind.BLOCK_DISPLAY,
                        zOrder,
                        cx,
                        cy,
                        zOffset,
                        wMeters,
                        hMeters,
                        sprite.tintArgb(),
                        null,
                        1.0f,
                        sprite.assetId(),
                        1
                ));
            }
            case RenderNode.ItemNode item -> {
                Rect clipped = item.bounds().intersect(activeClip);
                if (clipped.width() <= 0f || clipped.height() <= 0f) {
                    return;
                }
                float cx = clipped.x() + clipped.width() * 0.5f;
                float cy = clipped.y() + clipped.height() * 0.5f;
                float wMeters = (float) (clipped.width() * plane.metersPerVirtualX());
                float hMeters = (float) (clipped.height() * plane.metersPerVirtualY());
                out.add(new DisplaySpec(
                        item.id(),
                        DisplayKind.ITEM_DISPLAY,
                        zOrder,
                        cx,
                        cy,
                        zOffset,
                        wMeters,
                        hMeters,
                        0xFFFFFFFF,
                        null,
                        1.0f,
                        item.materialKey(),
                        item.amount()
                ));
            }
            case RenderNode.ClipNode clip -> {
                Rect nextClip = activeClip.intersect(clip.clipBounds());
                if (nextClip.width() <= 0f || nextClip.height() <= 0f) {
                    return;
                }
                for (RenderNode child : clip.children()) {
                    mapNodeRecursive(child, plane, nextClip, layerBaseZ, out);
                }
            }
            case RenderNode.LayerNode layer -> {
                int nestedBase = layer.layer().ordinal() * 100;
                for (RenderNode child : layer.children()) {
                    mapNodeRecursive(child, plane, activeClip, nestedBase, out);
                }
            }
        }
    }
}
