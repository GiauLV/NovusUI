package dev.novus.ui.render.screen;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Clean-room zero-width horizontal advance encoder for BossBar screen-space rendering.
 *
 * <p>Uses a power-of-two Private Use Area (PUA) spacing table ({@code U+E100..U+E113})
 * so any signed horizontal pixel offset can be decomposed into minimal glyphs and
 * reset back to {@code 0} (screen center) via {@link #resetToCenter(int)}.
 */
public final class AdvanceEncoder {

    /**
     * Power-of-two magnitudes supported by the spacing glyph table: 512 down to 1.
     */
    private static final int[] POWERS = {512, 256, 128, 64, 32, 16, 8, 4, 2, 1};

    private static final char POSITIVE_BASE = '\uE100';
    private static final char NEGATIVE_BASE = '\uE10A';

    private static final Map<Character, Integer> CHAR_TO_ADVANCE;

    static {
        Map<Character, Integer> map = new HashMap<>();
        for (int i = 0; i < POWERS.length; i++) {
            map.put((char) (POSITIVE_BASE + i), POWERS[i]);
            map.put((char) (NEGATIVE_BASE + i), -POWERS[i]);
        }
        CHAR_TO_ADVANCE = Collections.unmodifiableMap(map);
    }

    private AdvanceEncoder() {
    }

    /**
     * Encodes a signed horizontal pixel delta into a minimal sequence of PUA spacing glyphs.
     */
    public static String encodeAdvance(int deltaPixels) {
        if (deltaPixels == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int remaining = deltaPixels;
        if (remaining > 0) {
            for (int i = 0; i < POWERS.length && remaining > 0; i++) {
                int step = POWERS[i];
                while (remaining >= step) {
                    sb.append((char) (POSITIVE_BASE + i));
                    remaining -= step;
                }
            }
        } else {
            int abs = -remaining;
            for (int i = 0; i < POWERS.length && abs > 0; i++) {
                int step = POWERS[i];
                while (abs >= step) {
                    sb.append((char) (NEGATIVE_BASE + i));
                    abs -= step;
                }
            }
        }
        return sb.toString();
    }

    /**
     * Emits the inverse spacing sequence needed to return {@code currentPenX} back to center ({@code 0}).
     */
    public static String resetToCenter(int currentPenX) {
        return encodeAdvance(-currentPenX);
    }

    /**
     * Computes the net horizontal pixel advance of an encoded spacing string.
     * Non-spacing characters contribute {@code 0} unless accounted for by the caller.
     */
    public static int decodeSpacingAdvance(CharSequence encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < encoded.length(); i++) {
            Integer advance = CHAR_TO_ADVANCE.get(encoded.charAt(i));
            if (advance != null) {
                total += advance;
            }
        }
        return total;
    }

    /**
     * Estimates the horizontal advance in pixels of a visible glyph run using default 6px cell width.
     */
    public static int estimateTextAdvance(String text, float scale) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        float effectiveScale = scale <= 0f ? 1.0f : scale;
        return Math.round(text.length() * 6.0f * effectiveScale);
    }

    /**
     * Returns {@code true} if {@code ch} is one of NovusUI's PUA spacing glyphs.
     */
    public static boolean isSpacingGlyph(char ch) {
        return CHAR_TO_ADVANCE.containsKey(ch);
    }
}
