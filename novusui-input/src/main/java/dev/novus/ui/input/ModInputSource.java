package dev.novus.ui.input;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Mod-ready {@link InputSource} hook for an optional companion client mod.
 * Accepts direct pointer/key/text/scroll/window events and drains them on {@link #poll(UUID)}.
 */
public final class ModInputSource implements InputSource {

    public static final String ID = "companion-mod";

    private final CanvasSpace canvasSpace;
    private final InputEventSink sink;
    private final Map<UUID, ConcurrentLinkedQueue<InputEvent>> queues = new ConcurrentHashMap<>();

    public ModInputSource(CanvasSpace canvasSpace, InputEventSink sink) {
        this.canvasSpace = Objects.requireNonNull(canvasSpace, "canvasSpace");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void start(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        queues.put(playerId, new ConcurrentLinkedQueue<>());
    }

    @Override
    public void stop(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        queues.remove(playerId);
    }

    public void pushPointerMove(
            UUID playerId,
            float normX,
            float normY,
            boolean primaryDown,
            boolean secondaryDown,
            long timestampNanos
    ) {
        PointerState pointer = canvasSpace.fromNormalized(normX, normY, primaryDown, secondaryDown, timestampNanos);
        pushEvent(playerId, new InputEvent(InputEventType.MOVE, pointer, 0, 0f, null, true, timestampNanos));
    }

    public void pushEvent(UUID playerId, InputEvent event) {
        if (playerId == null || event == null) {
            return;
        }
        ConcurrentLinkedQueue<InputEvent> queue = queues.get(playerId);
        if (queue != null) {
            queue.add(event);
        }
    }

    @Override
    public void poll(UUID playerId) {
        if (playerId == null) {
            return;
        }
        ConcurrentLinkedQueue<InputEvent> queue = queues.get(playerId);
        if (queue == null) {
            return;
        }
        InputEvent event;
        while ((event = queue.poll()) != null) {
            sink.onInputEvent(playerId, event);
        }
    }
}
