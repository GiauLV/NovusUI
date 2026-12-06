package dev.novus.ui.render.screen;

import dev.novus.ui.render.RenderLayer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetadataColorEncoderTest {

    @Test
    void roundTripsAllTypesLayersAndYOffsetsWithoutGreyCollision() {
        int[] yOffsets = {
                MetadataColorEncoder.MIN_Y_OFFSET,
                -540,
                -1,
                0,
                1,
                270,
                MetadataColorEncoder.MAX_Y_OFFSET
        };
        int[] payloads = {0, 1, 63, 85, 127};

        for (MetadataColorEncoder.PrimitiveType type : MetadataColorEncoder.PrimitiveType.values()) {
            for (RenderLayer layer : RenderLayer.values()) {
                for (int y : yOffsets) {
                    for (int payload : payloads) {
                        int rgb = MetadataColorEncoder.encode(type, layer, y, payload);
                        assertFalse(
                                MetadataColorEncoder.isGreyscale(rgb),
                                () -> String.format("Greyscale collision 0x%06X for %s/%s/y=%d/p=%d", rgb, type, layer, y, payload)
                        );

                        MetadataColorEncoder.DecodedMetadata decoded = MetadataColorEncoder.decode(rgb);
                        assertEquals(type, decoded.type());
                        assertEquals(layer, decoded.layer());
                        assertEquals(y, decoded.yOffset());
                        assertEquals(payload, decoded.payload());
                    }
                }
            }
        }
    }
}
