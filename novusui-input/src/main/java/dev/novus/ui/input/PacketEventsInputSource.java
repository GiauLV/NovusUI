package dev.novus.ui.input;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Optional PacketEvents-backed {@link InputSource}.
 * A PacketEvents {@code MONITOR} listener on {@code PLAYER_ROTATION} /
 * {@code PLAYER_POSITION_AND_ROTATION} calls {@link #offerRotation(UUID, float, float, long)}
 * into a lock-free per-player atomic slot, which is drained on {@link #poll(UUID)}.
 */
public final class PacketEventsInputSource extends AbstractAimInputSource {

    public static final String ID = "packetevents-aim";

    private final Map<UUID, AtomicReference<AimSample>> latestSlots = new ConcurrentHashMap<>();

    public PacketEventsInputSource(AimConfig defaultConfig, InputEventSink sink) {
        super(defaultConfig, sink);
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void start(UUID playerId) {
        latestSlots.put(playerId, new AtomicReference<>());
        super.start(playerId);
    }

    @Override
    public void stop(UUID playerId) {
        latestSlots.remove(playerId);
        super.stop(playerId);
    }

    /**
     * Thread-safe, lock-free rotation sample ingestion for PacketEvents netty listeners.
     */
    public void offerRotation(UUID playerId, float yaw, float pitch, long timestampNanos) {
        if (playerId == null) {
            return;
        }
        AtomicReference<AimSample> slot = latestSlots.get(playerId);
        if (slot != null) {
            slot.set(new AimSample(yaw, pitch, timestampNanos));
        }
    }

    @Override
    public void poll(UUID playerId) {
        if (playerId == null || tracker(playerId).isEmpty()) {
            return;
        }
        AtomicReference<AimSample> slot = latestSlots.get(playerId);
        AimSample sample = slot != null ? slot.getAndSet(null) : null;
        if (sample != null) {
            applyLookSample(playerId, sample);
        } else {
            stepSmoothing(playerId, System.nanoTime());
        }
    }
}
