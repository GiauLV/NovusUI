package dev.novus.ui.layout;

import java.util.Map;

/**
 * Edge insets (padding or margin) in page design coordinates.
 */
public record LayoutInsets(float top, float right, float bottom, float left) {

    public static final LayoutInsets ZERO = new LayoutInsets(0f, 0f, 0f, 0f);

    public float horizontal() {
        return left + right;
    }

    public float vertical() {
        return top + bottom;
    }

    public static LayoutInsets parse(Map<String, Object> layout, String prefix) {
        if (layout == null || layout.isEmpty()) {
            return ZERO;
        }
        float base = LayoutValues.asFloat(layout.get(prefix), 0f);
        Object rawObj = layout.get(prefix);
        if (rawObj instanceof Map<?, ?> m) {
            float top = LayoutValues.asFloat(m.get("top"), 0f);
            float right = LayoutValues.asFloat(m.get("right"), 0f);
            float bottom = LayoutValues.asFloat(m.get("bottom"), 0f);
            float left = LayoutValues.asFloat(m.get("left"), 0f);
            return new LayoutInsets(top, right, bottom, left);
        }
        float top = LayoutValues.asFloat(layout.get(prefix + "Top"), base);
        float right = LayoutValues.asFloat(layout.get(prefix + "Right"), base);
        float bottom = LayoutValues.asFloat(layout.get(prefix + "Bottom"), base);
        float left = LayoutValues.asFloat(layout.get(prefix + "Left"), base);
        return new LayoutInsets(top, right, bottom, left);
    }
}
