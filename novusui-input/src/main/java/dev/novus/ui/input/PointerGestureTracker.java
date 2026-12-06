package dev.novus.ui.input;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Discriminates between click, hold, and drag gestures using a configurable pixel threshold
 * (default {@code >= 3.0f} virtual pixels) and passes through scroll, key, text, focus, and window events.
 */
public final class PointerGestureTracker {

    public static final float DEFAULT_DRAG_THRESHOLD_PX = 3.0f;
    public static final long DEFAULT_HOLD_THRESHOLD_NANOS = 250_000_000L; // 250ms

    private final float dragThresholdPx;
    private final long holdThresholdNanos;

    private boolean pressed;
    private boolean dragging;
    private boolean holdEmitted;
    private boolean primaryPressed;
    private boolean secondaryPressed;
    private float pressVirtualX;
    private float pressVirtualY;
    private float lastVirtualX;
    private float lastVirtualY;
    private long pressTimestampNanos;

    public PointerGestureTracker() {
        this(DEFAULT_DRAG_THRESHOLD_PX, DEFAULT_HOLD_THRESHOLD_NANOS);
    }

    public PointerGestureTracker(float dragThresholdPx, long holdThresholdNanos) {
        if (dragThresholdPx < 0f || !Float.isFinite(dragThresholdPx)) {
            throw new IllegalArgumentException("dragThresholdPx must be >= 0 and finite");
        }
        if (holdThresholdNanos < 0L) {
            throw new IllegalArgumentException("holdThresholdNanos must be >= 0");
        }
        this.dragThresholdPx = dragThresholdPx;
        this.holdThresholdNanos = holdThresholdNanos;
    }

    public float dragThresholdPx() {
        return dragThresholdPx;
    }

    public long holdThresholdNanos() {
        return holdThresholdNanos;
    }

    public boolean isPressed() {
        return pressed;
    }

    public boolean isDragging() {
        return dragging;
    }

    public void reset() {
        pressed = false;
        dragging = false;
        holdEmitted = false;
        primaryPressed = false;
        secondaryPressed = false;
        pressVirtualX = 0f;
        pressVirtualY = 0f;
        lastVirtualX = 0f;
        lastVirtualY = 0f;
        pressTimestampNanos = 0L;
    }

    public List<GestureEvent> process(InputEvent event) {
        Objects.requireNonNull(event, "event");
        PointerState p = event.pointer();
        List<GestureEvent> out = new ArrayList<>(2);

        switch (event.type()) {
            case PRESS -> handlePress(p, event.timestampNanos(), out);
            case MOVE -> handleMove(p, event.timestampNanos(), out);
            case RELEASE -> handleRelease(p, event.timestampNanos(), out);
            case SCROLL -> out.add(new GestureEvent(
                    GestureType.SCROLL, p,
                    pressVirtualX, pressVirtualY, 0f, 0f, 0f, 0f, 0f,
                    p != null && p.primaryDown(), p != null && p.secondaryDown(),
                    event.keyCode(), event.scrollDelta(), event.text(), event.focused(), event.timestampNanos()
            ));
            case KEY -> out.add(new GestureEvent(
                    GestureType.KEY, p,
                    pressVirtualX, pressVirtualY, 0f, 0f, 0f, 0f, 0f,
                    p != null && p.primaryDown(), p != null && p.secondaryDown(),
                    event.keyCode(), 0f, event.text(), event.focused(), event.timestampNanos()
            ));
            case TEXT -> out.add(new GestureEvent(
                    GestureType.TEXT, p,
                    pressVirtualX, pressVirtualY, 0f, 0f, 0f, 0f, 0f,
                    p != null && p.primaryDown(), p != null && p.secondaryDown(),
                    event.keyCode(), 0f, event.text(), event.focused(), event.timestampNanos()
            ));
            case FOCUS -> {
                if (!event.focused()) {
                    reset();
                }
                out.add(new GestureEvent(
                        GestureType.FOCUS, p,
                        pressVirtualX, pressVirtualY, 0f, 0f, 0f, 0f, 0f,
                        p != null && p.primaryDown(), p != null && p.secondaryDown(),
                        event.keyCode(), 0f, event.text(), event.focused(), event.timestampNanos()
                ));
            }
            case WINDOW -> out.add(new GestureEvent(
                    GestureType.WINDOW, p,
                    pressVirtualX, pressVirtualY, 0f, 0f, 0f, 0f, 0f,
                    p != null && p.primaryDown(), p != null && p.secondaryDown(),
                    event.keyCode(), 0f, event.text(), event.focused(), event.timestampNanos()
            ));
        }

        return out;
    }

    private void handlePress(PointerState p, long timestampNanos, List<GestureEvent> out) {
        float x = p != null ? p.virtualX() : 0f;
        float y = p != null ? p.virtualY() : 0f;
        boolean primary = p == null || p.primaryDown() || !p.secondaryDown();
        boolean secondary = p != null && p.secondaryDown();

        this.pressed = true;
        this.dragging = false;
        this.holdEmitted = false;
        this.primaryPressed = primary;
        this.secondaryPressed = secondary;
        this.pressVirtualX = x;
        this.pressVirtualY = y;
        this.lastVirtualX = x;
        this.lastVirtualY = y;
        this.pressTimestampNanos = timestampNanos;

        out.add(new GestureEvent(
                GestureType.PRESS, p,
                pressVirtualX, pressVirtualY, 0f, 0f, 0f, 0f, 0f,
                primaryPressed, secondaryPressed,
                0, 0f, null, true, timestampNanos
        ));
    }

    private void handleMove(PointerState p, long timestampNanos, List<GestureEvent> out) {
        if (p == null) {
            return;
        }
        float x = p.virtualX();
        float y = p.virtualY();
        float dx = x - lastVirtualX;
        float dy = y - lastVirtualY;
        lastVirtualX = x;
        lastVirtualY = y;

        if (!pressed) {
            out.add(new GestureEvent(
                    GestureType.MOVE, p,
                    x, y, dx, dy, 0f, 0f, 0f,
                    p.primaryDown(), p.secondaryDown(),
                    0, 0f, null, true, timestampNanos
            ));
            return;
        }

        float totalDx = x - pressVirtualX;
        float totalDy = y - pressVirtualY;
        float distance = (float) Math.hypot(totalDx, totalDy);

        if (!dragging && distance >= dragThresholdPx) {
            dragging = true;
            out.add(new GestureEvent(
                    GestureType.DRAG_START, p,
                    pressVirtualX, pressVirtualY, dx, dy, totalDx, totalDy, distance,
                    primaryPressed, secondaryPressed,
                    0, 0f, null, true, timestampNanos
            ));
        } else if (dragging) {
            out.add(new GestureEvent(
                    GestureType.DRAG_MOVE, p,
                    pressVirtualX, pressVirtualY, dx, dy, totalDx, totalDy, distance,
                    primaryPressed, secondaryPressed,
                    0, 0f, null, true, timestampNanos
            ));
        } else {
            if (!holdEmitted && (timestampNanos - pressTimestampNanos) >= holdThresholdNanos) {
                holdEmitted = true;
                out.add(new GestureEvent(
                        GestureType.HOLD, p,
                        pressVirtualX, pressVirtualY, dx, dy, totalDx, totalDy, distance,
                        primaryPressed, secondaryPressed,
                        0, 0f, null, true, timestampNanos
                ));
            }
            out.add(new GestureEvent(
                    GestureType.MOVE, p,
                    pressVirtualX, pressVirtualY, dx, dy, totalDx, totalDy, distance,
                    primaryPressed, secondaryPressed,
                    0, 0f, null, true, timestampNanos
            ));
        }
    }

    private void handleRelease(PointerState p, long timestampNanos, List<GestureEvent> out) {
        float x = p != null ? p.virtualX() : lastVirtualX;
        float y = p != null ? p.virtualY() : lastVirtualY;
        float dx = x - lastVirtualX;
        float dy = y - lastVirtualY;
        float totalDx = x - pressVirtualX;
        float totalDy = y - pressVirtualY;
        float distance = (float) Math.hypot(totalDx, totalDy);

        boolean wasPressed = pressed;
        boolean wasDragging = dragging || (wasPressed && distance >= dragThresholdPx);
        boolean wasPrimary = primaryPressed;
        boolean wasSecondary = secondaryPressed;
        float anchorX = pressVirtualX;
        float anchorY = pressVirtualY;

        reset();

        if (wasPressed) {
            if (wasDragging) {
                out.add(new GestureEvent(
                        GestureType.DRAG_END, p,
                        anchorX, anchorY, dx, dy, totalDx, totalDy, distance,
                        wasPrimary, wasSecondary,
                        0, 0f, null, true, timestampNanos
                ));
            } else {
                out.add(new GestureEvent(
                        GestureType.CLICK, p,
                        anchorX, anchorY, dx, dy, totalDx, totalDy, distance,
                        wasPrimary, wasSecondary,
                        0, 0f, null, true, timestampNanos
                ));
            }
        }

        out.add(new GestureEvent(
                GestureType.RELEASE, p,
                anchorX, anchorY, dx, dy, totalDx, totalDy, distance,
                wasPrimary, wasSecondary,
                0, 0f, null, true, timestampNanos
        ));
    }
}
