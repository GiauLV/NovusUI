package dev.novus.ui.render;

import dev.novus.ui.layout.Rect;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SceneDiffEngineTest {

    @Test
    void initialFrameMarksAllNodesAddedAndAllNonEmptyLayersDirty() {
        UUID sessionId = UUID.randomUUID();
        RenderScene scene = RenderSceneBuilder.create(sessionId, "home", 1920f, 1080f)
                .add(RenderLayer.STATIC, new RenderNode.RectNode("bg", 0, new Rect(0, 0, 1920, 1080), 0xFF101010, 0f))
                .add(RenderLayer.DYNAMIC, new RenderNode.GlyphRunNode("title", 1, new Rect(100, 100, 200, 20), "NovusUI", "default", 0xFFFFFFFF, 1f))
                .build();

        SceneDiff diff = SceneDiffEngine.diff(null, scene);
        assertFalse(diff.isEmpty());
        assertEquals(2, diff.added().size());
        assertTrue(diff.updated().isEmpty());
        assertTrue(diff.removedIds().isEmpty());

        Set<RenderLayer> dirty = SceneDiffEngine.dirtyLayers(null, scene);
        assertEquals(Set.of(RenderLayer.STATIC, RenderLayer.DYNAMIC), dirty);
    }

    @Test
    void unchangedSceneProducesEmptyDiffAndNoDirtyLayers() {
        UUID sessionId = UUID.randomUUID();
        RenderScene scene = RenderSceneBuilder.create(sessionId, "home", 1920f, 1080f)
                .add(RenderLayer.STATIC, new RenderNode.RectNode("bg", 0, new Rect(0, 0, 1920, 1080), 0xFF101010, 0f))
                .build();

        SceneDiff diff = SceneDiffEngine.diff(scene, scene);
        assertTrue(diff.isEmpty());
        assertTrue(SceneDiffEngine.dirtyLayers(scene, scene).isEmpty());
    }

    @Test
    void updatingHoverLeavesStaticLayerClean() {
        UUID sessionId = UUID.randomUUID();
        RenderNode staticRect = new RenderNode.RectNode("bg", 0, new Rect(0, 0, 1920, 1080), 0xFF101010, 0f);
        RenderNode hover1 = new RenderNode.RectNode("btn_hover", 5, new Rect(200, 200, 100, 40), 0x80FFFFFF, 4f);
        RenderNode hover2 = new RenderNode.RectNode("btn_hover", 5, new Rect(200, 200, 100, 40), 0xCCFFFFFF, 4f);

        RenderScene frame1 = RenderSceneBuilder.create(sessionId, "home", 1920f, 1080f)
                .add(RenderLayer.STATIC, staticRect)
                .add(RenderLayer.HOVER, hover1)
                .build();

        RenderScene frame2 = RenderSceneBuilder.create(sessionId, "home", 1920f, 1080f)
                .add(RenderLayer.STATIC, staticRect)
                .add(RenderLayer.HOVER, hover2)
                .build();

        SceneDiff diff = SceneDiffEngine.diff(frame1, frame2);
        assertEquals(1, diff.updated().size());
        assertEquals("btn_hover", diff.updated().getFirst().id());
        assertTrue(diff.added().isEmpty());
        assertTrue(diff.removedIds().isEmpty());

        Set<RenderLayer> dirty = SceneDiffEngine.dirtyLayers(frame1, frame2);
        assertEquals(Set.of(RenderLayer.HOVER), dirty);
    }

    @Test
    void nestedClipAndLayerNodesAreFlattenedAndTracked() {
        UUID sessionId = UUID.randomUUID();
        RenderNode child1 = new RenderNode.GlyphRunNode("c1", 1, new Rect(10, 10, 50, 12), "Row 1", "default", 0xFFFFFFFF, 1f);
        RenderNode child2 = new RenderNode.GlyphRunNode("c2", 2, new Rect(10, 24, 50, 12), "Row 2", "default", 0xFFFFFFFF, 1f);
        RenderNode clip1 = new RenderNode.ClipNode("scroll_clip", 0, new Rect(0, 0, 200, 100), List.of(child1, child2));
        RenderNode clip2 = new RenderNode.ClipNode("scroll_clip", 0, new Rect(0, 0, 200, 100), List.of(child1));

        RenderScene frame1 = RenderSceneBuilder.create(sessionId, "list", 1920f, 1080f)
                .add(RenderLayer.DYNAMIC, clip1)
                .build();
        RenderScene frame2 = RenderSceneBuilder.create(sessionId, "list", 1920f, 1080f)
                .add(RenderLayer.DYNAMIC, clip2)
                .build();

        assertEquals(3, SceneDiffEngine.countNodes(frame1));
        SceneDiff diff = SceneDiffEngine.diff(frame1, frame2);
        assertEquals(List.of("c2"), diff.removedIds());
        assertEquals(1, diff.updated().size());
    }

    @Test
    void visibilityFiltersTransparentAndEmptyNodes() {
        assertFalse(SceneDiffEngine.isVisible(new RenderNode.RectNode("r", 0, new Rect(0, 0, 10, 10), 0x00FFFFFF, 0f)));
        assertFalse(SceneDiffEngine.isVisible(new RenderNode.GlyphRunNode("g", 0, new Rect(0, 0, 10, 10), "", "default", 0xFFFFFFFF, 1f)));
        assertFalse(SceneDiffEngine.isVisible(new RenderNode.ItemNode("i", 0, new Rect(0, 0, 16, 16), "minecraft:stone", 0)));
        assertTrue(SceneDiffEngine.isVisible(new RenderNode.RectNode("r2", 0, new Rect(0, 0, 10, 10), 0xFF112233, 0f)));
    }

    @Test
    void metricsTrackerAccumulatesAndResets() {
        RenderMetricsTracker tracker = new RenderMetricsTracker();
        tracker.recordFrame(120_000L, 12, 3, 2, 1024L);
        tracker.recordFrame(80_000L, 12, 1, 1, 256L);

        RenderMetrics snap = tracker.snapshot();
        assertEquals(2L, snap.frameCount());
        assertEquals(80_000L, snap.lastRenderNanos());
        assertEquals(12, snap.nodeCount());
        assertEquals(1, snap.dirtyNodeCount());
        assertEquals(3L, snap.packetCount());
        assertEquals(1280L, snap.packetBytes());

        tracker.reset();
        assertEquals(RenderMetrics.EMPTY, tracker.snapshot());
    }
}
