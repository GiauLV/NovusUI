package dev.novus.ui.document;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable {@link UiDocument} implementation.
 */
public final class DocumentModel implements UiDocument {

    private final int schemaVersion;
    private final String id;
    private final Map<String, String> themeTokens;
    private final List<PageModel> pages;

    public DocumentModel(
            int schemaVersion,
            String id,
            Map<String, String> themeTokens,
            List<? extends UiPage> pages
    ) {
        this.schemaVersion = schemaVersion;
        this.id = Objects.requireNonNull(id, "id");
        this.themeTokens = DocumentCollections.immutableMap(themeTokens);
        if (pages == null || pages.isEmpty()) {
            this.pages = List.of();
        } else {
            List<PageModel> copied = new ArrayList<>(pages.size());
            for (UiPage page : pages) {
                copied.add(PageModel.copyOf(page));
            }
            this.pages = List.copyOf(copied);
        }
    }

    public static DocumentModel copyOf(UiDocument source) {
        if (source instanceof DocumentModel model) {
            return model;
        }
        Objects.requireNonNull(source, "document");
        return new DocumentModel(source.schemaVersion(), source.id(), source.themeTokens(), source.pages());
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    @Override
    public int schemaVersion() {
        return schemaVersion;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public Map<String, String> themeTokens() {
        return themeTokens;
    }

    @Override
    public List<? extends UiPage> pages() {
        return pages;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DocumentModel that)) return false;
        return schemaVersion == that.schemaVersion
                && Objects.equals(id, that.id)
                && Objects.equals(themeTokens, that.themeTokens)
                && Objects.equals(pages, that.pages);
    }

    @Override
    public int hashCode() {
        return Objects.hash(schemaVersion, id, themeTokens, pages);
    }

    @Override
    public String toString() {
        return "DocumentModel{schemaVersion=" + schemaVersion + ", id='" + id + "', pages=" + pages.size() + '}';
    }

    public static final class Builder {
        private int schemaVersion = UiDocument.CURRENT_SCHEMA_VERSION;
        private final String id;
        private final Map<String, String> themeTokens = new LinkedHashMap<>();
        private final List<UiPage> pages = new ArrayList<>();

        private Builder(String id) {
            this.id = Objects.requireNonNull(id, "id");
        }

        public Builder schemaVersion(int schemaVersion) {
            this.schemaVersion = schemaVersion;
            return this;
        }

        public Builder themeToken(String key, String value) {
            this.themeTokens.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
            return this;
        }

        public Builder themeTokens(Map<String, String> tokens) {
            if (tokens != null) {
                this.themeTokens.putAll(tokens);
            }
            return this;
        }

        public Builder page(UiPage page) {
            this.pages.add(Objects.requireNonNull(page, "page"));
            return this;
        }

        public Builder pages(List<? extends UiPage> pages) {
            if (pages != null) {
                this.pages.addAll(pages);
            }
            return this;
        }

        public DocumentModel build() {
            return new DocumentModel(schemaVersion, id, themeTokens, pages);
        }
    }
}
