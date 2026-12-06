package dev.novus.ui.document;

import java.util.Map;

/**
 * Hook for migrating a raw document map from {@link #fromVersion()} to {@link #toVersion()}.
 */
public interface SchemaMigration {

    int fromVersion();

    int toVersion();

    Map<String, Object> migrate(Map<String, Object> rawDocument);
}
