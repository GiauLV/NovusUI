package dev.novus.ui.input;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PointerGestureTrackerTest {

    private static final CanvasSpace SPACE = CanvasSpace.HD_1080;

    @Test
    void movementBelowThresholdProducesClickOnRelease() {
        PointerGestureTracker tracker = new PointerGestureTracker();

        PointerState p0 = SPACE.fromVirtual(500f, 500f, true, false, 1_000_000L);
        List<GestureEvent> pressEvents = tracker.process(new InputEvent(InputEventType.PRESS, p0, 0, 0f, null, true, 1_000_000L));
        assertEquals(GestureType.PRESS, pressEvents.get(0).type());

        // Move 2.0px (< 3.0px threshold)
        PointerState p1 = SPACE.fromVirtual(502f, 500f, true, false, 2_000_000L);
        List<GestureEvent> moveEvents = tracker.process(new InputEvent(InputEventType.MOVE, p1, 0, 0f, null, true, 2_000_000L));
        assertEquals(GestureType.MOVE, moveEvents.get(0).type());
        assertFalse(tracker.isDragging());

        PointerState p2 = SPACE.fromVirtual(502f, 500f, false, false, 3_000_000L);
        List<GestureEvent> releaseEvents = tracker.process(new InputEvent(InputEventType.RELEASE, p2, 0, 0f, null, true, 3_000_000L));
        assertEquals(List.of(GestureType.CLICK, GestureType.RELEASE),
                releaseEvents.stream().map(GestureEvent::type).toList());
    }

    @Test
    void movementAtOrAbove3PxProducesDragSequence() {
        PointerGestureTracker tracker = new PointerGestureTracker();

        PointerState p0 = SPACE.fromVirtual(100f, 100f, true, false, 10L);
        tracker.process(new InputEvent(InputEventType.PRESS, p0, 0, 0f, null, true, 10L));

        // Move exactly 3.0px -> DRAG_START
        PointerState p1 = SPACE.fromVirtual(103f, 100f, true, false, 20L);
        List<GestureEvent> dragStart = tracker.process(new InputEvent(InputEventType.MOVE, p1, 0, 0f, null, true, 20L));
        assertEquals(GestureType.DRAG_START, dragStart.get(0).type());
        assertTrue(tracker.isDragging());
        assertEquals(3.0f, dragStart.get(0).distancePx(), 1e-4f);

        // Subsequent move -> DRAG_MOVE
        PointerState p2 = SPACE.fromVirtual(110f, 104f, true, false, 30L);
        List<GestureEvent> dragMove = tracker.process(new InputEvent(InputEventType.MOVE, p2, 0, 0f, null, true, 30L));
        assertEquals(GestureType.DRAG_MOVE, dragMove.get(0).type());
        assertEquals(7f, dragMove.get(0).deltaX(), 1e-4f);
        assertEquals(4f, dragMove.get(0).deltaY(), 1e-4f);

        // Release -> DRAG_END + RELEASE (not CLICK)
        PointerState p3 = SPACE.fromVirtual(110f, 104f, false, false, 40L);
        List<GestureEvent> release = tracker.process(new InputEvent(InputEventType.RELEASE, p3, 0, 0f, null, true, 40L));
        assertEquals(List.of(GestureType.DRAG_END, GestureType.RELEASE),
                release.stream().map(GestureEvent::type).toList());
        assertFalse(tracker.isDragging());
    }

    @Test
    void emitsHoldAndForwardsScrollAndFocusReset() {
        PointerGestureTracker tracker = new PointerGestureTracker();
        PointerState p0 = SPACE.fromVirtual(200f, 200f, true, false, 0L);
        tracker.process(new InputEvent(InputEventType.PRESS, p0, 0, 0f, null, true, 0L));

        PointerState p1 = SPACE.fromVirtual(201f, 200f, true, false, 300_000_000L);
        List<GestureEvent> holdMove = tracker.process(new InputEvent(InputEventType.MOVE, p1, 0, 0f, null, true, 300_000_000L));
        assertEquals(List.of(GestureType.HOLD, GestureType.MOVE),
                holdMove.stream().map(GestureEvent::type).toList());

        List<GestureEvent> scroll = tracker.process(new InputEvent(InputEventType.SCROLL, p1, 0, -2.5f, null, true, 310_000_000L));
        assertEquals(GestureType.SCROLL, scroll.get(0).type());
        assertEquals(-2.5f, scroll.get(0).scrollDelta(), 1e-5f);

        List<GestureEvent> focusLost = tracker.process(new InputEvent(InputEventType.FOCUS, p1, 0, 0f, null, false, 320_000_000L));
        assertEquals(GestureType.FOCUS, focusLost.get(0).type());
        assertFalse(tracker.isPressed());
    }
}
