package dev.novus.ui.document;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Registry and runner for sequential document schema migrations.
 */
public final class DocumentMigrator {

    private final Map<Integer, SchemaMigration> migrations = new HashMap<>();

    public DocumentMigrator() {
        register(new LegacyV0ToV1Migration());
    }

    public DocumentMigrator register(SchemaMigration migration) {
        Objects.requireNonNull(migration, "migration");
        if (migration.toVersion() <= migration.fromVersion()) {
            throw new IllegalArgumentException("Migration must advance version: "
                    + migration.fromVersion() + " -> " + migration.toVersion());
        }
        migrations.put(migration.fromVersion(), migration);
        return this;
    }

    public Map<String, Object> migrateToCurrent(Map<String, Object> rawDocument) {
        return migrateTo(rawDocument, UiDocument.CURRENT_SCHEMA_VERSION);
    }

    public Map<String, Object> migrateTo(Map<String, Object> rawDocument, int targetVersion) {
        if (rawDocument == null) {
            throw new IllegalArgumentException("rawDocument must not be null");
        }
        Map<String, Object> current = new LinkedHashMap<>(rawDocument);
        int version = extractVersion(current.get("schemaVersion"));

        if (version > targetVersion) {
            throw new IllegalStateException("Document schemaVersion " + version
                    + " is newer than supported version " + targetVersion);
        }

        int guard = 0;
        while (version < targetVersion) {
            SchemaMigration migration = migrations.get(version);
            if (migration == null) {
                throw new IllegalStateException("No schema migration registered from version "
                        + version + " toward " + targetVersion);
            }
            current = new LinkedHashMap<>(migration.migrate(current));
            current.put("schemaVersion", migration.toVersion());
            version = migration.toVersion();
            if (++guard > 100) {
                throw new IllegalStateException("Schema migration cycle detected");
            }
        }
        return current;
    }

    private static int extractVersion(Object value) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        if (value instanceof String s && !s.isBlank()) {
            return Integer.parseInt(s.trim());
        }
        return 0;
    }

    private static final class LegacyV0ToV1Migration implements SchemaMigration {
        @Override
        public int fromVersion() {
            return 0;
        }

        @Override
        public int toVersion() {
            return 1;
        }

        @Override
        public Map<String, Object> migrate(Map<String, Object> rawDocument) {
            Map<String, Object> out = new LinkedHashMap<>(rawDocument);
            out.put("schemaVersion", 1);
            out.putIfAbsent("themeTokens", Map.of());
            out.putIfAbsent("pages", List.of());
            return out;
        }
    }
}
