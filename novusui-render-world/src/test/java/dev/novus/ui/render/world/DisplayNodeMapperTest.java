package dev.novus.ui.render.world;

import dev.novus.ui.input.PointerState;
import dev.novus.ui.layout.Rect;
import dev.novus.ui.render.RenderLayer;
import dev.novus.ui.render.RenderNode;
import dev.novus.ui.render.RenderScene;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DisplayNodeMapperTest {

    private final WorldPanelPlane plane = WorldPanelPlane.fromViewerPose(
            new Vec3(0, 64, 0), 0f, 0f, 2.6, 2.4, 1.35, 1920f, 1080f
    );
    private final DisplayNodeMapper mapper = new DisplayNodeMapper(0.002);

    @Test
    void mapsAllPrimitiveRenderNodesToExpectedDisplayKinds() {
        RenderNode.RectNode rect = new RenderNode.RectNode("bg", 1, new Rect(0, 0, 960, 540), 0xCC111827, 4f);
        RenderNode.GlyphRunNode text = new RenderNode.GlyphRunNode("title", 2, new Rect(40, 40, 400, 60), "NovusUI", "default", 0xFFFFFFFF, 1.5f);
        RenderNode.ItemNode item = new RenderNode.ItemNode("icon", 3, new Rect(100, 120, 64, 64), "DIAMOND_SWORD", 1);
        RenderNode.SpriteNode sprite = new RenderNode.SpriteNode("badge", 4, new Rect(200, 120, 64, 64), "EMERALD_BLOCK", 0xFFFFFFFF);

        RenderScene scene = new RenderScene(
                UUID.randomUUID(),
                "home",
                1920f,
                1080f,
                Map.of(RenderLayer.STATIC, List.of(rect, text, item, sprite))
        );

        List<DisplaySpec> specs = mapper.mapScene(scene, plane, PointerState.center(1920f, 1080f, 1L), true);
        assertEquals(5, specs.size(), "4 nodes + 1 cursor");

        DisplaySpec rectSpec = specs.stream().filter(s -> s.nodeId().equals("bg")).findFirst().orElseThrow();
        assertEquals(DisplayKind.TEXT_DISPLAY, rectSpec.kind());
        assertEquals(0xCC111827, rectSpec.argbColor());

        DisplaySpec textSpec = specs.stream().filter(s -> s.nodeId().equals("title")).findFirst().orElseThrow();
        assertEquals(DisplayKind.TEXT_DISPLAY, textSpec.kind());
        assertEquals("NovusUI", textSpec.text());

        DisplaySpec itemSpec = specs.stream().filter(s -> s.nodeId().equals("icon")).findFirst().orElseThrow();
        assertEquals(DisplayKind.ITEM_DISPLAY, itemSpec.kind());
        assertEquals("DIAMOND_SWORD", itemSpec.materialKey());

        DisplaySpec spriteSpec = specs.stream().filter(s -> s.nodeId().equals("badge")).findFirst().orElseThrow();
        assertEquals(DisplayKind.BLOCK_DISPLAY, spriteSpec.kind());

        DisplaySpec cursorSpec = specs.stream().filter(s -> s.nodeId().equals(DisplayNodeMapper.CURSOR_NODE_ID)).findFirst().orElseThrow();
        assertEquals(DisplayKind.TEXT_DISPLAY, cursorSpec.kind());
        assertTrue(cursorSpec.zOrder() > spriteSpec.zOrder());
    }

    @Test
    void clipNodeCullsOutOfBoundsChildren() {
        RenderNode.RectNode inside = new RenderNode.RectNode("inside", 1, new Rect(100, 100, 100, 100), 0xFFFFFFFF, 0f);
        RenderNode.RectNode outside = new RenderNode.RectNode("outside", 2, new Rect(600, 600, 100, 100), 0xFFFFFFFF, 0f);
        RenderNode.ClipNode clip = new RenderNode.ClipNode("clip", 0, new Rect(0, 0, 500, 500), List.of(inside, outside));

        List<DisplaySpec> specs = mapper.mapNode(clip, plane);
        assertEquals(1, specs.size());
        assertEquals("inside", specs.getFirst().nodeId());
    }
}
