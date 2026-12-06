package dev.novus.ui.api;

import dev.novus.ui.document.UiDocument;

import java.util.Optional;
import java.util.UUID;

/**
 * Execution context passed to {@link UiAction} callbacks.
 */
public interface UiContext {

    UiSession getSession();

    UUID getPlayerId();

    UiDocument getDocument();

    String getPageId();

    String getComponentId();

    void setState(String key, Object value);

    <T> Optional<T> getState(String key, Class<T> type);
}
