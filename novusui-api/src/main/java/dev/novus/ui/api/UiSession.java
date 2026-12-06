package dev.novus.ui.api;

import dev.novus.ui.document.UiDocument;

import java.util.UUID;

/**
 * Isolated per-player UI session handle.
 */
public interface UiSession {

    UUID getSessionId();

    UUID getPlayerId();

    SessionState getState();

    UiDocument getDocument();

    String getActivePageId();

    void navigate(String pageId);

    void suspend();

    void resume();

    void close();
}
