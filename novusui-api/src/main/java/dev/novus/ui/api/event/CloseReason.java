package dev.novus.ui.api.event;

/**
 * Reason why a {@link dev.novus.ui.api.UiSession} transitioned to {@code CLOSING}/{@code CLOSED}.
 */
public enum CloseReason {
    USER_REQUEST,
    PLUGIN_API,
    PLAYER_QUIT,
    PLAYER_DEATH,
    WORLD_CHANGE,
    TELEPORT,
    PLUGIN_DISABLE,
    RELOAD,
    ERROR
}
