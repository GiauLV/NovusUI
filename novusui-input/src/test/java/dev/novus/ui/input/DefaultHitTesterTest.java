package dev.novus.ui.input;

import dev.novus.ui.layout.LayoutNode;
import dev.novus.ui.layout.LayoutTree;
import dev.novus.ui.layout.Rect;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultHitTesterTest {

    private final DefaultHitTester hitTester = new DefaultHitTester();

    @Test
    void respectsZOrderAndLocalCoordinates() {
        LayoutNode background = new LayoutNode("bg", new Rect(0f, 0f, 1920f, 1080f), null, 0, true, List.of());
        LayoutNode panel = new LayoutNode("panel", new Rect(100f, 100f, 400f, 300f), null, 5, true, List.of());
        LayoutNode overlay = new LayoutNode("overlay", new Rect(200f, 150f, 200f, 100f), null, 10, true, List.of());
        LayoutNode root = new LayoutNode("root", new Rect(0f, 0f, 1920f, 1080f), null, 0, true, List.of(background, panel, overlay));

        LayoutTree tree = new LayoutTree(
                "main",
                1920f,
                1080f,
                root,
                Map.of("root", root, "bg", background, "panel", panel, "overlay", overlay),
                List.of(root, background, panel, overlay)
        );

        Optional<HitResult> hit = hitTester.hitTest(tree, 250f, 180f);
        assertTrue(hit.isPresent());
        assertEquals("overlay", hit.get().componentId());
        assertEquals(10, hit.get().zOrder());
        assertEquals(50f, hit.get().localX(), 1e-4f);
        assertEquals(30f, hit.get().localY(), 1e-4f);

        List<HitResult> allHits = hitTester.hitTestAll(tree, 250f, 180f);
        assertEquals(List.of("overlay", "panel", "bg", "root"),
                allHits.stream().map(HitResult::componentId).toList());
    }

    @Test
    void respectsInheritedClipBoundsAndVisibility() {
        LayoutNode clippedButton = new LayoutNode("clipped-btn", new Rect(100f, 100f, 200f, 200f), null, 5, true, List.of());
        LayoutNode scrollContainer = new LayoutNode(
                "scroll",
                new Rect(100f, 100f, 200f, 100f),
                new Rect(100f, 100f, 200f, 100f),
                2,
                true,
                List.of(clippedButton)
        );
        LayoutNode hiddenModal = new LayoutNode("hidden-modal", new Rect(0f, 0f, 500f, 500f), null, 100, false, List.of());
        LayoutNode root = new LayoutNode("root", new Rect(0f, 0f, 1920f, 1080f), null, 0, true, List.of(scrollContainer, hiddenModal));

        LayoutTree tree = new LayoutTree("page", 1920f, 1080f, root, Map.of(), List.of());

        // Inside clip (y=150): hits clipped-btn
        Optional<HitResult> insideClip = hitTester.hitTest(tree, 150f, 150f);
        assertTrue(insideClip.isPresent());
        assertEquals("clipped-btn", insideClip.get().componentId());

        // Outside scroll clip (y=250): clipped-btn is clipped out, falls back to root
        Optional<HitResult> outsideClip = hitTester.hitTest(tree, 150f, 250f);
        assertTrue(outsideClip.isPresent());
        assertEquals("root", outsideClip.get().componentId());
    }
}
