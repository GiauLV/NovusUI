package dev.novus.ui.api;

/**
 * Idempotent lifecycle states for a player's {@link UiSession}.
 */
public enum SessionState {
    CLOSED,
    OPENING,
    ACTIVE,
    SUSPENDED,
    CLOSING
}
