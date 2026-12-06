package dev.novus.ui.layout;

import java.util.Locale;

/**
 * Container child arrangement mode.
 */
public enum LayoutMode {
    ABSOLUTE,
    ROW,
    COLUMN,
    GRID;

    public static LayoutMode parse(Object raw, LayoutMode fallback) {
        if (raw == null) {
            return fallback;
        }
        String normalized = String.valueOf(raw).trim().toUpperCase(Locale.ROOT).replace('-', '_');
        return switch (normalized) {
            case "FLEX_ROW", "HORIZONTAL", "ROW" -> ROW;
            case "FLEX_COLUMN", "VERTICAL", "COLUMN", "COL" -> COLUMN;
            case "GRID" -> GRID;
            case "ABSOLUTE", "NONE" -> ABSOLUTE;
            default -> fallback;
        };
    }
}
