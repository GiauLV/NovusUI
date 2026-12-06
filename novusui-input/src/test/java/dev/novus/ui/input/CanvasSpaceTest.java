package dev.novus.ui.input;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CanvasSpaceTest {

    @Test
    void mapsNormalizedTo1920x1080AndBack() {
        CanvasSpace space = CanvasSpace.HD_1080;
        PointerState state = space.fromNormalized(0.25f, 0.5f, true, false, 123L);

        assertEquals(0.25f, state.normX(), 1e-5f);
        assertEquals(0.5f, state.normY(), 1e-5f);
        assertEquals(480f, state.virtualX(), 1e-4f);
        assertEquals(540f, state.virtualY(), 1e-4f);
        assertTrue(state.primaryDown());
        assertFalse(state.secondaryDown());
        assertEquals(123L, state.timestampNanos());

        PointerState roundTrip = space.fromVirtual(960f, 270f, false, true, 456L);
        assertEquals(0.5f, roundTrip.normX(), 1e-5f);
        assertEquals(0.25f, roundTrip.normY(), 1e-5f);
    }

    @Test
    void supports1024HeightSpaceAndClamping() {
        CanvasSpace space1024 = CanvasSpace.HEIGHT_1024_4_3;
        assertEquals(1024f, space1024.height(), 1e-4f);
        assertEquals(1024f * 4f / 3f, space1024.width(), 1e-3f);

        PointerState clamped = space1024.fromNormalized(-0.5f, 1.8f, false, false, 1L);
        assertEquals(0f, clamped.normX(), 1e-5f);
        assertEquals(1f, clamped.normY(), 1e-5f);
        assertEquals(0f, clamped.virtualX(), 1e-5f);
        assertEquals(1024f, clamped.virtualY(), 1e-4f);
    }
}
