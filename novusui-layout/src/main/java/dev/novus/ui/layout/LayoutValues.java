package dev.novus.ui.layout;

import java.util.Map;

/**
 * Internal parsing helpers for layout attributes.
 */
final class LayoutValues {

    private LayoutValues() {
    }

    static float asFloat(Object raw, float fallback) {
        if (raw instanceof Number n) {
            return n.floatValue();
        }
        if (raw instanceof String s) {
            String trimmed = s.trim();
            if (!trimmed.isEmpty() && !trimmed.endsWith("%")) {
                try {
                    return Float.parseFloat(trimmed);
                } catch (NumberFormatException ignored) {
                    return fallback;
                }
            }
        }
        return fallback;
    }

    static Float asDimension(Object raw, float parentExtent) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number n) {
            return n.floatValue();
        }
        if (raw instanceof String s) {
            String trimmed = s.trim();
            if (trimmed.endsWith("%")) {
                try {
                    float pct = Float.parseFloat(trimmed.substring(0, trimmed.length() - 1).trim());
                    return parentExtent * (pct / 100f);
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
            try {
                return Float.parseFloat(trimmed);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    static int asInt(Object raw, int fallback) {
        if (raw instanceof Number n) {
            return n.intValue();
        }
        if (raw instanceof String s && !s.isBlank()) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    static boolean asBoolean(Object raw, boolean fallback) {
        if (raw instanceof Boolean b) {
            return b;
        }
        if (raw instanceof String s && !s.isBlank()) {
            return Boolean.parseBoolean(s.trim());
        }
        return fallback;
    }

    static Object firstNonNull(Map<String, Object> map, String... keys) {
        if (map == null || map.isEmpty()) {
            return null;
        }
        for (String key : keys) {
            if (map.containsKey(key) && map.get(key) != null) {
                return map.get(key);
            }
        }
        return null;
    }
}
