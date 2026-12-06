package dev.novus.ui.document;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Immutable contract for a versioned NovusUI document.
 */
public interface UiDocument {

    int CURRENT_SCHEMA_VERSION = 1;

    int schemaVersion();

    String id();

    Map<String, String> themeTokens();

    List<? extends UiPage> pages();

    default Optional<? extends UiPage> page(String pageId) {
        if (pageId == null) {
            return Optional.empty();
        }
        return pages().stream()
                .filter(p -> pageId.equals(p.id()))
                .findFirst();
    }
}
