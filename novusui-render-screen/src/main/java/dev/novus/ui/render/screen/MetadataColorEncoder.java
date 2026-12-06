package dev.novus.ui.render.screen;

import dev.novus.ui.render.RenderLayer;

import java.util.Objects;

/**
 * Clean-room 24-bit RGB metadata channel encoder for NovusUI screen-space shaders.
 *
 * <p>Bit layout (24-bit {@code 0xRRGGBB}):
 * <ul>
 *   <li>Bits 23..22 (2 bits): {@link PrimitiveType} ({@code 0..3})</li>
 *   <li>Bits 21..19 (3 bits): {@link RenderLayer} ordinal ({@code 0..4})</li>
 *   <li>Bits 18..8  (11 bits): signed virtual Y offset ({@code -1024..+1023}, biased by {@code +1024})</li>
 *   <li>Bits 7..1   (7 bits): 7-bit auxiliary payload ({@code 0..127})</li>
 *   <li>Bit 0       (1 bit): anti-grey parity bit guaranteeing {@code !(R == G && G == B)}</li>
 * </ul>
 */
public final class MetadataColorEncoder {

    public static final int MIN_Y_OFFSET = -1024;
    public static final int MAX_Y_OFFSET = 1023;
    public static final int MAX_PAYLOAD = 127;

    private static final int Y_BIAS = 1024;

    public enum PrimitiveType {
        RECT,
        GLYPH,
        SPRITE,
        CURSOR
    }

    public record DecodedMetadata(
            PrimitiveType type,
            RenderLayer layer,
            int yOffset,
            int payload
    ) {}

    private MetadataColorEncoder() {
    }

    /**
     * Encodes screen-space metadata into a 24-bit RGB integer ({@code 0x000000..0xFFFFFF})
     * guaranteed never to produce a greyscale triple ({@code R == G == B}).
     */
    public static int encode(PrimitiveType type, RenderLayer layer, int yOffset, int payload) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(layer, "layer");

        int clampedY = Math.max(MIN_Y_OFFSET, Math.min(MAX_Y_OFFSET, yOffset));
        int biasedY = clampedY + Y_BIAS;
        int clampedPayload = Math.max(0, Math.min(MAX_PAYLOAD, payload));

        int raw = ((type.ordinal() & 0x3) << 22)
                | ((layer.ordinal() & 0x7) << 19)
                | ((biasedY & 0x7FF) << 8)
                | ((clampedPayload & 0x7F) << 1);

        int r = (raw >>> 16) & 0xFF;
        int g = (raw >>> 8) & 0xFF;
        int bBase = raw & 0xFE;

        // Guarantee R, G, B are never all equal (avoids vanilla grey/white text collision)
        int antiGreyBit = (r == g && (g & 0xFE) == bBase) ? ((g & 1) ^ 1) : 0;
        return raw | antiGreyBit;
    }

    /**
     * Decodes a 24-bit RGB value produced by {@link #encode(PrimitiveType, RenderLayer, int, int)}.
     */
    public static DecodedMetadata decode(int rgb) {
        int masked = rgb & 0xFFFFFF;
        int typeOrd = (masked >>> 22) & 0x3;
        int layerOrd = (masked >>> 19) & 0x7;
        int biasedY = (masked >>> 8) & 0x7FF;
        int payload = (masked >>> 1) & 0x7F;

        PrimitiveType[] types = PrimitiveType.values();
        RenderLayer[] layers = RenderLayer.values();

        PrimitiveType type = types[Math.min(typeOrd, types.length - 1)];
        RenderLayer layer = layers[Math.min(layerOrd, layers.length - 1)];
        return new DecodedMetadata(type, layer, biasedY - Y_BIAS, payload);
    }

    /**
     * Returns {@code true} if the given 24-bit RGB color is a greyscale triple ({@code R == G == B}).
     */
    public static boolean isGreyscale(int rgb) {
        int r = (rgb >>> 16) & 0xFF;
        int g = (rgb >>> 8) & 0xFF;
        int b = rgb & 0xFF;
        return r == g && g == b;
    }
}
