package dev.novus.ui.assets;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe registry mapping logical {@code asset:} identifiers to validated {@link AssetEntry} records.
 */
public final class AssetRegistry {
    public static final String ASSET_SCHEME = "asset:";

    private final Map<String, AssetEntry> entries = new ConcurrentHashMap<>();

    /**
     * Normalizes a logical asset ID into canonical {@code asset:<project>/<path>} form.
     */
    public static String normalizeLogicalId(String rawId) {
        Objects.requireNonNull(rawId, "rawId");
        String trimmed = rawId.trim().replace('\\', '/');
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Asset ID must not be empty");
        }
        String withoutScheme = trimmed.startsWith(ASSET_SCHEME)
            ? trimmed.substring(ASSET_SCHEME.length())
            : trimmed;
        if (withoutScheme.contains(":") && !withoutScheme.startsWith("/")) {
            int colon = withoutScheme.indexOf(':');
            String ns = withoutScheme.substring(0, colon);
            String path = withoutScheme.substring(colon + 1);
            withoutScheme = ns + "/" + path;
        }
        while (withoutScheme.startsWith("/")) {
            withoutScheme = withoutScheme.substring(1);
        }
        int dot = withoutScheme.lastIndexOf('.');
        int slash = withoutScheme.lastIndexOf('/');
        if (dot > slash) {
            withoutScheme = withoutScheme.substring(0, dot);
        }
        return ASSET_SCHEME + withoutScheme.toLowerCase(Locale.ROOT);
    }

    public static String toLogicalId(String project, String relativePath) {
        String cleanProject = Objects.requireNonNull(project, "project").trim().toLowerCase(Locale.ROOT);
        String cleanRel = Objects.requireNonNull(relativePath, "relativePath").replace('\\', '/');
        if (cleanRel.startsWith("assets/")) {
            cleanRel = cleanRel.substring("assets/".length());
        }
        return normalizeLogicalId(cleanProject + "/" + cleanRel);
    }

    public void register(AssetEntry entry) {
        Objects.requireNonNull(entry, "entry");
        entries.put(normalizeLogicalId(entry.logicalId()), entry);
    }

    public void registerAll(Collection<AssetEntry> newEntries) {
        for (AssetEntry entry : newEntries) {
            register(entry);
        }
    }

    public Optional<AssetEntry> resolve(String logicalId) {
        if (logicalId == null || logicalId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(entries.get(normalizeLogicalId(logicalId)));
    }

    public List<AssetEntry> findByProject(String project) {
        String target = Objects.requireNonNull(project, "project").trim().toLowerCase(Locale.ROOT);
        return entries.values().stream()
            .filter(e -> e.project().equalsIgnoreCase(target))
            .toList();
    }

    public Collection<AssetEntry> all() {
        return List.copyOf(entries.values());
    }

    public void clearProject(String project) {
        String target = Objects.requireNonNull(project, "project").trim().toLowerCase(Locale.ROOT);
        entries.entrySet().removeIf(e -> e.getValue().project().equalsIgnoreCase(target));
    }

    public void clear() {
        entries.clear();
    }
}
