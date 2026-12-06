package dev.novus.ui.render.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvanceEncoderTest {

    @Test
    void positiveAndNegativeAdvancesRoundTripExactly() {
        int[] offsets = {0, 1, -1, 7, -7, 42, -42, 127, -128, 360, -480, 777, -777, 1024, -1024};
        for (int dx : offsets) {
            String encoded = AdvanceEncoder.encodeAdvance(dx);
            assertEquals(dx, AdvanceEncoder.decodeSpacingAdvance(encoded), "Failed for dx=" + dx);
        }
    }

    @Test
    void encodePlusResetToCenterAlwaysSumsToZero() {
        int[] positions = {-960, -321, -15, 0, 19, 255, 640, 960};
        for (int penX : positions) {
            String move = AdvanceEncoder.encodeAdvance(penX);
            String reset = AdvanceEncoder.resetToCenter(penX);
            int net = AdvanceEncoder.decodeSpacingAdvance(move) + AdvanceEncoder.decodeSpacingAdvance(reset);
            assertEquals(0, net, "Zero-width advance reset failed for penX=" + penX);
        }
    }
}
