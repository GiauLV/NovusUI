package dev.novus.ui.layout;

import dev.novus.ui.document.ComponentModel;
import dev.novus.ui.document.PageModel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayoutEngineTest {

    @Test
    void computesDeterministicAnchorsAndEdgeConstraints() {
        PageModel page = PageModel.builder("p1")
                .size(1000f, 500f)
                .root(ComponentModel.panel("root")
                        .child(ComponentModel.panel("centered")
                                .layout("anchor", "CENTER")
                                .layout("width", 200)
                                .layout("height", 100)
                                .build())
                        .child(ComponentModel.panel("stretched")
                                .layout("left", 50)
                                .layout("right", 50)
                                .layout("top", 20)
                                .layout("height", "50%")
                                .build())
                        .build())
                .build();

        LayoutEngine engine = new DefaultLayoutEngine(ScaleMode.NONE);
        LayoutTree first = engine.compute(page, 1000f, 500f);
        LayoutTree second = engine.compute(page, 1000f, 500f);
        assertEquals(first, second);

        Rect centered = first.findById("centered").orElseThrow().bounds();
        assertEquals(400f, centered.x(), 0.01f);
        assertEquals(200f, centered.y(), 0.01f);
        assertEquals(200f, centered.width(), 0.01f);
        assertEquals(100f, centered.height(), 0.01f);

        Rect stretched = first.findById("stretched").orElseThrow().bounds();
        assertEquals(50f, stretched.x(), 0.01f);
        assertEquals(20f, stretched.y(), 0.01f);
        assertEquals(900f, stretched.width(), 0.01f);
        assertEquals(250f, stretched.height(), 0.01f);
    }

    @Test
    void computesFlexRowWithFlexGrowAndGridLayout() {
        PageModel page = PageModel.builder("flex_grid")
                .size(1000f, 600f)
                .root(ComponentModel.panel("root")
                        .layout("mode", "COLUMN")
                        .layout("gap", 20)
                        .child(ComponentModel.panel("row")
                                .layout("mode", "ROW")
                                .layout("width", 1000)
                                .layout("height", 100)
                                .layout("gap", 10)
                                .child(ComponentModel.button("a", "A").layout("width", 100).layout("height", 50).build())
                                .child(ComponentModel.button("b", "B").layout("flexGrow", 1).layout("height", 50).build())
                                .build())
                        .child(ComponentModel.panel("grid")
                                .layout("mode", "GRID")
                                .layout("width", 500)
                                .layout("height", 300)
                                .layout("columns", 2)
                                .layout("columnGap", 20)
                                .layout("rowGap", 10)
                                .layout("cellHeight", 80)
                                .child(ComponentModel.panel("g1").build())
                                .child(ComponentModel.panel("g2").build())
                                .child(ComponentModel.panel("g3").build())
                                .build())
                        .build())
                .build();

        LayoutTree tree = new DefaultLayoutEngine(ScaleMode.NONE).compute(page, 1000f, 600f);
        Rect b = tree.findById("b").orElseThrow().bounds();
        assertEquals(110f, b.x(), 0.01f);
        assertEquals(890f, b.width(), 0.01f);

        Rect g1 = tree.findById("g1").orElseThrow().bounds();
        Rect g2 = tree.findById("g2").orElseThrow().bounds();
        Rect g3 = tree.findById("g3").orElseThrow().bounds();
        assertEquals(240f, g1.width(), 0.01f);
        assertEquals(260f, g2.x(), 0.01f);
        assertEquals(g1.y() + 90f, g3.y(), 0.01f);
    }

    @Test
    void appliesViewportFitScalingScrollOffsetClippingAndVisibility() {
        PageModel page = PageModel.builder("scroll")
                .size(1000f, 500f)
                .root(ComponentModel.panel("root")
                        .child(ComponentModel.scrollContainer("scroller")
                                .layout("x", 100)
                                .layout("y", 50)
                                .layout("width", 400)
                                .layout("height", 200)
                                .layout("scrollY", 30)
                                .child(ComponentModel.panel("item")
                                        .layout("x", 10)
                                        .layout("y", 40)
                                        .layout("width", 100)
                                        .layout("height", 50)
                                        .build())
                                .build())
                        .child(ComponentModel.panel("hidden_parent")
                                .property("visible", false)
                                .child(ComponentModel.text("hidden_child", "Hidden").build())
                                .build())
                        .build())
                .build();

        // Viewport 500x500 with 1000x500 page -> FIT scale = 0.5, offsetX = 0, offsetY = 125
        LayoutTree tree = new DefaultLayoutEngine(ScaleMode.FIT).compute(page, 500f, 500f);
        LayoutNode item = tree.findById("item").orElseThrow();
        // Design: x = 100 + 10 = 110, y = 50 + 40 - 30 = 60 -> scaled by 0.5, + offsetY 125
        assertEquals(55f, item.bounds().x(), 0.01f);
        assertEquals(155f, item.bounds().y(), 0.01f);
        // Clip bounds match scroller in viewport space: (50, 150, 200, 100)
        assertEquals(50f, item.clipBounds().x(), 0.01f);
        assertEquals(150f, item.clipBounds().y(), 0.01f);
        assertEquals(200f, item.clipBounds().width(), 0.01f);
        assertEquals(100f, item.clipBounds().height(), 0.01f);

        assertFalse(tree.findById("hidden_parent").orElseThrow().visible());
        assertFalse(tree.findById("hidden_child").orElseThrow().visible());
        assertTrue(tree.zOrdered().size() >= 4);
    }
}
