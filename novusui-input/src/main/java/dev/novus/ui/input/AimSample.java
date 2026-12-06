package dev.novus.ui.input;

/**
 * Immutable player look sample captured from vanilla polling or PacketEvents.
 */
public record AimSample(float yaw, float pitch, long timestampNanos) {
}
