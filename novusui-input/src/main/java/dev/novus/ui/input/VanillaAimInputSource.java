package dev.novus.ui.input;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

/**
 * Vanilla server-thread look/aim polling {@link InputSource}.
 * Reads player yaw/pitch via a caller-supplied sampler and converts deltas into {@link InputEvent}s.
 */
public final class VanillaAimInputSource extends AbstractAimInputSource {

    public static final String ID = "vanilla-aim";

    private final Function<UUID, AimSample> lookSampler;

    public VanillaAimInputSource(
            AimConfig defaultConfig,
            Function<UUID, AimSample> lookSampler,
            InputEventSink sink
    ) {
        super(defaultConfig, sink);
        this.lookSampler = Objects.requireNonNull(lookSampler, "lookSampler");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void poll(UUID playerId) {
        if (playerId == null || tracker(playerId).isEmpty()) {
            return;
        }
        AimSample sample = lookSampler.apply(playerId);
        if (sample != null) {
            applyLookSample(playerId, sample);
        } else {
            stepSmoothing(playerId, System.nanoTime());
        }
    }
}
