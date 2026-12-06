package dev.novus.ui.input;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AimTrackerTest {

    @Test
    void firstSampleEstablishesBaselineWithoutMovingCursor() {
        AimTracker tracker = new AimTracker(AimConfig.defaults().withRawMode(true));

        PointerState first = tracker.updateLook(120.0f, -15.0f, 100L);
        assertEquals(0.5f, first.normX(), 1e-5f);
        assertEquals(0.5f, first.normY(), 1e-5f);
        assertEquals(960f, first.virtualX(), 1e-4f);
        assertEquals(540f, first.virtualY(), 1e-4f);
    }

    @Test
    void mapsYawPitchDeltasWithWraparoundAndSensitivity() {
        AimConfig config = AimConfig.defaults()
                .withRawMode(true)
                .withSensitivity(2.0f, 1.0f);
        AimTracker tracker = new AimTracker(config);

        tracker.updateLook(179.0f, 0.0f, 100L);
        // Crossing +180/-180 boundary by +2 degrees clockwise
        PointerState moved = tracker.updateLook(-179.0f, 15.0f, 200L);

        // dxNorm = (2 / 90) * 2.0 = 4/90; dyNorm = (15 / 60) * 1.0 = 0.25
        assertEquals(0.5f + (4.0f / 90.0f), moved.normX(), 1e-4f);
        assertEquals(0.75f, moved.normY(), 1e-4f);
    }

    @Test
    void smoothingGraduallyConvergesTowardTargetWhileRawModeIsImmediate() {
        AimConfig smoothedConfig = AimConfig.defaults()
                .withRawMode(false)
                .withSmoothing(0.5f);
        AimTracker smoothed = new AimTracker(smoothedConfig);

        smoothed.updateLook(0f, 0f, 100L);
        PointerState step1 = smoothed.updateLook(18.0f, 0f, 200L); // target = 0.5 + 18/90 = 0.7
        assertEquals(0.7f, smoothed.targetNormX(), 1e-5f);
        assertEquals(0.6f, step1.normX(), 1e-5f); // 0.5 + (0.7 - 0.5) * 0.5

        PointerState step2 = smoothed.stepSmoothing(300L);
        assertEquals(0.65f, step2.normX(), 1e-5f);
        assertTrue(step2.normX() < smoothed.targetNormX());

        AimTracker raw = new AimTracker(smoothedConfig.withRawMode(true));
        raw.updateLook(0f, 0f, 100L);
        PointerState rawStep = raw.updateLook(18.0f, 0f, 200L);
        assertEquals(0.7f, rawStep.normX(), 1e-5f);
    }
}
