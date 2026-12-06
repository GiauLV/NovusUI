package dev.novus.ui.input;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared base for look/aim-driven {@link InputSource} implementations.
 * Manages per-player {@link AimTracker} instances and common discrete event emission.
 */
public abstract class AbstractAimInputSource implements InputSource {

    private final Map<UUID, AimTracker> trackers = new ConcurrentHashMap<>();
    private final AimConfig defaultConfig;
    private final InputEventSink sink;

    protected AbstractAimInputSource(AimConfig defaultConfig, InputEventSink sink) {
        this.defaultConfig = Objects.requireNonNull(defaultConfig, "defaultConfig");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    @Override
    public void start(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        AimTracker tracker = new AimTracker(defaultConfig);
        trackers.put(playerId, tracker);
        emit(playerId, new InputEvent(
                InputEventType.FOCUS,
                tracker.currentState(),
                0,
                0f,
                null,
                true,
                System.nanoTime()
        ));
    }

    @Override
    public void stop(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        AimTracker removed = trackers.remove(playerId);
        if (removed != null) {
            emit(playerId, new InputEvent(
                    InputEventType.FOCUS,
                    removed.currentState(),
                    0,
                    0f,
                    null,
                    false,
                    System.nanoTime()
            ));
        }
    }

    public Optional<AimTracker> tracker(UUID playerId) {
        return playerId == null ? Optional.empty() : Optional.ofNullable(trackers.get(playerId));
    }

    public void setConfig(UUID playerId, AimConfig config) {
        AimTracker tracker = trackers.get(playerId);
        if (tracker != null) {
            tracker.setConfig(config);
        }
    }

    public void emitPress(UUID playerId, boolean primary, boolean secondary, long timestampNanos) {
        AimTracker tracker = trackers.get(playerId);
        if (tracker == null) {
            return;
        }
        PointerState state = tracker.setButtons(primary, secondary, timestampNanos);
        emit(playerId, new InputEvent(InputEventType.PRESS, state, 0, 0f, null, true, timestampNanos));
    }

    public void emitRelease(UUID playerId, long timestampNanos) {
        AimTracker tracker = trackers.get(playerId);
        if (tracker == null) {
            return;
        }
        PointerState state = tracker.setButtons(false, false, timestampNanos);
        emit(playerId, new InputEvent(InputEventType.RELEASE, state, 0, 0f, null, true, timestampNanos));
    }

    public void emitScroll(UUID playerId, float scrollDelta, long timestampNanos) {
        AimTracker tracker = trackers.get(playerId);
        if (tracker == null) {
            return;
        }
        emit(playerId, new InputEvent(InputEventType.SCROLL, tracker.currentState(), 0, scrollDelta, null, true, timestampNanos));
    }

    public void emitKey(UUID playerId, int keyCode, long timestampNanos) {
        AimTracker tracker = trackers.get(playerId);
        if (tracker == null) {
            return;
        }
        emit(playerId, new InputEvent(InputEventType.KEY, tracker.currentState(), keyCode, 0f, null, true, timestampNanos));
    }

    public void emitText(UUID playerId, String text, long timestampNanos) {
        AimTracker tracker = trackers.get(playerId);
        if (tracker == null || text == null) {
            return;
        }
        emit(playerId, new InputEvent(InputEventType.TEXT, tracker.currentState(), 0, 0f, text, true, timestampNanos));
    }

    public void emitWindowResize(UUID playerId, CanvasSpace newSpace, long timestampNanos) {
        AimTracker tracker = trackers.get(playerId);
        if (tracker == null || newSpace == null) {
            return;
        }
        tracker.setConfig(tracker.config().withCanvasSpace(newSpace));
        emit(playerId, new InputEvent(InputEventType.WINDOW, tracker.currentState(), 0, 0f, null, true, timestampNanos));
    }

    protected void applyLookSample(UUID playerId, AimSample sample) {
        AimTracker tracker = trackers.get(playerId);
        if (tracker == null || sample == null) {
            return;
        }
        PointerState prev = tracker.currentState();
        PointerState next = tracker.updateLook(sample);
        if (hasMoved(prev, next)) {
            emit(playerId, new InputEvent(InputEventType.MOVE, next, 0, 0f, null, true, sample.timestampNanos()));
        }
    }

    protected void stepSmoothing(UUID playerId, long timestampNanos) {
        AimTracker tracker = trackers.get(playerId);
        if (tracker == null) {
            return;
        }
        PointerState prev = tracker.currentState();
        PointerState next = tracker.stepSmoothing(timestampNanos);
        if (hasMoved(prev, next)) {
            emit(playerId, new InputEvent(InputEventType.MOVE, next, 0, 0f, null, true, timestampNanos));
        }
    }

    protected void emit(UUID playerId, InputEvent event) {
        sink.onInputEvent(playerId, event);
    }

    private static boolean hasMoved(PointerState prev, PointerState next) {
        return Math.abs(prev.virtualX() - next.virtualX()) > 1e-4f
                || Math.abs(prev.virtualY() - next.virtualY()) > 1e-4f;
    }
}
