package dev.novus.ui.animation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnimationModuleTest {

    @Test
    void easingCurvesEvaluateBoundaryAndMidpoints() {
        assertEquals(0f, Easings.LINEAR.apply(0f), 1e-5f);
        assertEquals(0.5f, Easings.LINEAR.apply(0.5f), 1e-5f);
        assertEquals(1f, Easings.LINEAR.apply(1f), 1e-5f);

        assertEquals(0.5f, Easings.EASE_IN_OUT.apply(0.5f), 1e-5f);
        assertTrue(Easings.CUBIC_IN.apply(0.5f) < 0.5f);
        assertTrue(Easings.CUBIC_OUT.apply(0.5f) > 0.5f);

        EasingFunction bezier = Easings.cubicBezier(0.25f, 0.1f, 0.25f, 1.0f);
        assertEquals(0f, bezier.apply(0f), 1e-4f);
        assertEquals(1f, bezier.apply(1f), 1e-4f);
        assertTrue(bezier.apply(0.5f) > 0.5f);
    }

    @Test
    void trackSupportsLoopAndPingPong() {
        AnimationTrack pingPong = new AnimationTrack(
                "panel_1",
                "opacity",
                List.of(new Keyframe(0f, 0f), new Keyframe(1f, 1f)),
                LoopMode.PING_PONG
        );
        assertEquals(0.5f, pingPong.evaluate(0.5f, false), 1e-4f);
        assertEquals(1.0f, pingPong.evaluate(1.0f, false), 1e-4f);
        assertEquals(0.5f, pingPong.evaluate(1.5f, false), 1e-4f);
        assertEquals(0.0f, pingPong.evaluate(2.0f, false), 1e-4f);
    }

    @Test
    void controllerEmitsDirtyPropertiesAndHonorsReducedMotion() {
        AnimationController controller = new AnimationController(false);
        controller.animateProperty("fade_in", "card", "opacity", 0f, 1f, 1.0f, Easings.LINEAR);

        List<DirtyProperty> tick1 = controller.tick(0.25f);
        assertEquals(1, tick1.size());
        assertEquals("card", tick1.get(0).componentId());
        assertEquals("opacity", tick1.get(0).property());
        assertEquals(0.25f, tick1.get(0).value(), 1e-4f);

        // Zero-delta tick should not re-emit unchanged property
        List<DirtyProperty> tickNoChange = controller.tick(0f);
        assertTrue(tickNoChange.isEmpty());

        List<DirtyProperty> tickEnd = controller.tick(1.0f);
        assertEquals(1, tickEnd.size());
        assertEquals(1.0f, tickEnd.get(0).value(), 1e-4f);
        assertEquals(0, controller.activeTimelineCount());

        // Reduced motion snaps immediately on first tick
        controller.setReducedMotion(true);
        controller.animateProperty("slide_in", "card", "x", -200f, 0f, 0.5f, Easings.CUBIC_OUT);
        List<DirtyProperty> reduced = controller.tick(0.016f);
        assertEquals(1, reduced.size());
        assertEquals(0f, reduced.get(0).value(), 1e-4f);
        assertEquals(0, controller.activeTimelineCount());
    }
}
