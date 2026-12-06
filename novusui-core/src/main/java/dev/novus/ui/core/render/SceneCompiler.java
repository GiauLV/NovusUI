package dev.novus.ui.core.render;

import dev.novus.ui.document.ComponentType;
import dev.novus.ui.document.UiComponent;
import dev.novus.ui.document.UiPage;
import dev.novus.ui.layout.LayoutNode;
import dev.novus.ui.layout.LayoutTree;
import dev.novus.ui.layout.Rect;
import dev.novus.ui.render.RenderLayer;
import dev.novus.ui.render.RenderNode;
import dev.novus.ui.render.RenderScene;
import dev.novus.ui.render.RenderSceneBuilder;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Compiles a {@link UiPage} and its computed {@link LayoutTree} into a backend-neutral {@link RenderScene}.
 */
public final class SceneCompiler {

    private SceneCompiler() {
    }

    public static RenderScene compile(UUID sessionId, UiPage page, LayoutTree layout) {
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(page, "page");
        Objects.requireNonNull(layout, "layout");

        RenderSceneBuilder builder = RenderSceneBuilder.create(
                        sessionId,
                        page.id(),
                        layout.viewportWidth(),
                        layout.viewportHeight())
                .sortByZOrder(true);

        emitComponent(builder, page.root(), layout);
        return builder.build();
    }

    private static void emitComponent(RenderSceneBuilder builder, UiComponent component, LayoutTree layout) {
        if (component == null) {
            return;
        }
        LayoutNode layoutNode = layout.findById(component.id()).orElse(null);
        if (layoutNode == null || !layoutNode.visible()) {
            return;
        }

        Rect bounds = layoutNode.bounds();
        int z = layoutNode.zOrder();
        Map<String, Object> style = component.style();
        Map<String, Object> props = component.properties();

        RenderLayer layer = isDynamic(component) ? RenderLayer.DYNAMIC : RenderLayer.STATIC;

        switch (component.type()) {
            case PANEL, LIST_CONTAINER, SCROLL_CONTAINER -> {
                int bg = parseArgb(style.get("background"), component.type() == ComponentType.PANEL ? 0xCC131A2A : 0x661E293B);
                float radius = parseFloat(style.get("cornerRadius"), 4f);
                builder.add(layer, new RenderNode.RectNode(component.id() + ":bg", z, bounds, bg, radius));
            }
            case TEXT -> {
                String text = stringProp(props, "text", "");
                int color = parseArgb(style.get("color"), 0xFFF8FAFC);
                float scale = parseFloat(style.get("fontSize"), 20f) / 20f;
                builder.add(layer, new RenderNode.GlyphRunNode(component.id() + ":txt", z, bounds, text, "default", color, scale));
            }
            case IMAGE -> {
                String assetId = stringProp(props, "asset", "novusui:missing");
                int tint = parseArgb(style.get("color"), 0xFFFFFFFF);
                builder.add(layer, new RenderNode.SpriteNode(component.id() + ":img", z, bounds, assetId, tint));
            }
            case ITEM -> {
                String itemKey = stringProp(props, "item", "minecraft:stone");
                int amount = (int) parseFloat(props.get("amount"), 1f);
                builder.add(layer, new RenderNode.ItemNode(component.id() + ":item", z, bounds, itemKey, Math.max(1, amount)));
            }
            case BUTTON, INPUT_BOX -> {
                int bg = parseArgb(style.get("background"), component.type() == ComponentType.BUTTON ? 0xFF0284C7 : 0xFF0F172A);
                float radius = parseFloat(style.get("cornerRadius"), 4f);
                builder.add(RenderLayer.DYNAMIC, new RenderNode.RectNode(component.id() + ":bg", z, bounds, bg, radius));

                String text = component.type() == ComponentType.BUTTON
                        ? stringProp(props, "text", component.id())
                        : stringProp(props, "text", stringProp(props, "placeholder", ""));
                int color = parseArgb(style.get("color"), 0xFFFFFFFF);
                float scale = parseFloat(style.get("fontSize"), 20f) / 20f;
                builder.add(RenderLayer.DYNAMIC, new RenderNode.GlyphRunNode(component.id() + ":txt", z + 1, bounds, text, "default", color, scale));
            }
        }

        for (UiComponent child : component.children()) {
            emitComponent(builder, child, layout);
        }
    }

    private static boolean isDynamic(UiComponent component) {
        return component.type() == ComponentType.BUTTON
                || component.type() == ComponentType.INPUT_BOX
                || !component.actions().isEmpty();
    }

    private static String stringProp(Map<String, Object> props, String key, String fallback) {
        if (props == null) {
            return fallback;
        }
        Object v = props.get(key);
        return v == null ? fallback : String.valueOf(v);
    }

    private static float parseFloat(Object raw, float fallback) {
        if (raw instanceof Number n) {
            return n.floatValue();
        }
        if (raw instanceof String s) {
            try {
                return Float.parseFloat(s);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public static int parseArgb(Object raw, int fallback) {
        if (raw instanceof Number n) {
            return n.intValue();
        }
        if (!(raw instanceof String s)) {
            return fallback;
        }
        String hex = s.trim();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }
        try {
            if (hex.length() == 6) {
                return (int) (0xFF000000L | Long.parseLong(hex, 16));
            }
            if (hex.length() == 8) {
                // CSS RRGGBBAA -> ARGB
                long rrggbbaa = Long.parseLong(hex, 16);
                long rgb = (rrggbbaa >>> 8) & 0xFFFFFFL;
                long a = rrggbbaa & 0xFFL;
                return (int) ((a << 24) | rgb);
            }
        } catch (NumberFormatException ignored) {
            return fallback;
        }
        return fallback;
    }
}
