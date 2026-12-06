package dev.novus.ui.document;

import java.util.Objects;

/**
 * Immutable {@link UiPage} implementation.
 */
public final class PageModel implements UiPage {

    public static final float DEFAULT_WIDTH = 1920f;
    public static final float DEFAULT_HEIGHT = 1080f;

    private final String id;
    private final String title;
    private final float width;
    private final float height;
    private final ComponentModel root;

    public PageModel(String id, String title, float width, float height, UiComponent root) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = title == null ? id : title;
        this.width = width;
        this.height = height;
        this.root = root == null ? null : ComponentModel.copyOf(root);
    }

    public static PageModel copyOf(UiPage source) {
        if (source instanceof PageModel model) {
            return model;
        }
        Objects.requireNonNull(source, "page");
        return new PageModel(source.id(), source.title(), source.width(), source.height(), source.root());
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public float width() {
        return width;
    }

    @Override
    public float height() {
        return height;
    }

    @Override
    public UiComponent root() {
        return root;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PageModel that)) return false;
        return Float.compare(that.width, width) == 0
                && Float.compare(that.height, height) == 0
                && Objects.equals(id, that.id)
                && Objects.equals(title, that.title)
                && Objects.equals(root, that.root);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, width, height, root);
    }

    @Override
    public String toString() {
        return "PageModel{id='" + id + "', width=" + width + ", height=" + height + '}';
    }

    public static final class Builder {
        private final String id;
        private String title;
        private float width = DEFAULT_WIDTH;
        private float height = DEFAULT_HEIGHT;
        private UiComponent root;

        private Builder(String id) {
            this.id = Objects.requireNonNull(id, "id");
            this.title = id;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder size(float width, float height) {
            this.width = width;
            this.height = height;
            return this;
        }

        public Builder root(UiComponent root) {
            this.root = root;
            return this;
        }

        public PageModel build() {
            return new PageModel(id, title, width, height, root);
        }
    }
}
