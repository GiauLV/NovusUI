package dev.novus.ui.pack;

/**
 * Minecraft resource pack format constants for NovusUI's multi-overlay {@code pack.mcmeta}.
 */
public final class PackFormatSpec {
    public static final int FORMAT_1_21_11 = 75;
    public static final int FORMAT_26_1 = 84;
    public static final int FORMAT_26_2 = 88;
    public static final int FORMAT_26_3_EXPERIMENTAL = 97;

    public static final int MIN_FORMAT = FORMAT_1_21_11;
    public static final int MAX_FORMAT = FORMAT_26_3_EXPERIMENTAL;

    public static final String OVERLAY_1_21_11 = "overlay_1_21_11";
    public static final String OVERLAY_26_1_2 = "overlay_26_1_2";
    public static final String OVERLAY_26_3 = "overlay_26_3";

    private PackFormatSpec() {
    }
}
