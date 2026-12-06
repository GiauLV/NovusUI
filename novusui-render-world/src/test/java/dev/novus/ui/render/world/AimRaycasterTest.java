package dev.novus.ui.render.world;

import dev.novus.ui.input.PointerState;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AimRaycasterTest {

    private static final float DELTA = 1e-3f;

    @Test
    void centerRayHitsPanelCenter() {
        Vec3 eye = new Vec3(0.0, 65.62, 0.0);
        WorldPanelPlane plane = WorldPanelPlane.fromViewerPose(
                eye, 0.0f, 0.0f, 3.0, 2.4, 1.35, 1920f, 1080f
        );
        AimRaycaster raycaster = new AimRaycaster(16.0);

        Optional<AimRaycaster.RayHit> hitOpt = raycaster.raycast(eye, 0.0f, 0.0f, plane);
        assertTrue(hitOpt.isPresent());
        AimRaycaster.RayHit hit = hitOpt.get();
        assertTrue(hit.insidePanel());
        assertEquals(3.0, hit.distanceMeters(), 1e-4);
        assertEquals(0.5f, hit.normX(), DELTA);
        assertEquals(0.5f, hit.normY(), DELTA);
        assertEquals(960.0f, hit.virtualX(), 1.0f);
        assertEquals(540.0f, hit.virtualY(), 1.0f);
    }

    @Test
    void angledRayMapsToTopLeftAndBottomRight() {
        Vec3 eye = new Vec3(10.0, 70.0, 10.0);
        WorldPanelPlane plane = WorldPanelPlane.fromViewerPose(
                eye, 45.0f, -10.0f, 4.0, 2.0, 1.0, 1920f, 1080f
        );
        AimRaycaster raycaster = new AimRaycaster(16.0);

        // Aim at exact virtual (480, 270) = (0.25, 0.25)
        Vec3 target = plane.toWorldPosition(480f, 270f, 0.0);
        Vec3 dir = target.subtract(eye).normalize();

        AimRaycaster.RayHit hit = raycaster.raycast(eye, dir, plane).orElseThrow();
        assertTrue(hit.insidePanel());
        assertEquals(0.25f, hit.normX(), DELTA);
        assertEquals(0.25f, hit.normY(), DELTA);
        assertEquals(480f, hit.virtualX(), 1.0f);
        assertEquals(270f, hit.virtualY(), 1.0f);
    }

    @Test
    void rayPointingAwayOrBeyondMaxDistanceReturnsEmpty() {
        Vec3 eye = new Vec3(0.0, 64.0, 0.0);
        WorldPanelPlane plane = WorldPanelPlane.fromViewerPose(
                eye, 0.0f, 0.0f, 3.0, 2.4, 1.35, 1920f, 1080f
        );
        AimRaycaster shortRange = new AimRaycaster(2.0);
        assertTrue(shortRange.raycast(eye, 0.0f, 0.0f, plane).isEmpty(), "Should miss when beyond maxDistanceMeters");

        AimRaycaster normalRange = new AimRaycaster(16.0);
        assertTrue(normalRange.raycast(eye, 180.0f, 0.0f, plane).isEmpty(), "Should miss when looking away");
    }

    @Test
    void outsidePanelHitRespectsClampFlag() {
        Vec3 eye = new Vec3(0.0, 64.0, 0.0);
        WorldPanelPlane plane = WorldPanelPlane.fromViewerPose(
                eye, 0.0f, 0.0f, 3.0, 2.0, 1.0, 1920f, 1080f
        );
        AimRaycaster raycaster = new AimRaycaster(16.0);

        // Aim far to the right (yaw = -60 deg)
        Optional<AimRaycaster.RayHit> rawHit = raycaster.raycast(eye, -60.0f, 0.0f, plane);
        assertTrue(rawHit.isPresent());
        assertFalse(rawHit.get().insidePanel());

        Optional<PointerState> unclamped = raycaster.toPointerState(
                eye, -60.0f, 0.0f, plane, true, false, false, 100L
        );
        assertTrue(unclamped.isEmpty());

        Optional<PointerState> clamped = raycaster.toPointerState(
                eye, -60.0f, 0.0f, plane, true, false, true, 100L
        );
        assertTrue(clamped.isPresent());
        assertTrue(clamped.get().normX() >= 0.0f && clamped.get().normX() <= 1.0f);
        assertTrue(clamped.get().primaryDown());
    }
}
