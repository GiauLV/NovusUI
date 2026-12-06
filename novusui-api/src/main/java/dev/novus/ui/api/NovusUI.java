package dev.novus.ui.api;

import dev.novus.ui.document.UiDocument;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

/**
 * Public Java-first API entry point for NovusUI.
 */
public interface NovusUI {

    UiSession open(Player player, UiDocument document);

    UiSession open(Player player, String pageId);

    void close(Player player);

    Optional<UiSession> getSession(UUID playerId);

    boolean isSessionActive(UUID playerId);

    String getRendererName();

    default void registerDocument(UiDocument document) {
        throw new UnsupportedOperationException("registerDocument is not supported by this runtime");
    }

    default Optional<UiDocument> getDocument(String documentId) {
        return Optional.empty();
    }

    default void registerAction(String actionId, UiAction action) {
        throw new UnsupportedOperationException("registerAction is not supported by this runtime");
    }

    default void unregisterAction(String actionId) {
    }
}
