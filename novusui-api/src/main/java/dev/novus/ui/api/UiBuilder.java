package dev.novus.ui.api;

import dev.novus.ui.document.ComponentType;
import dev.novus.ui.document.UiComponent;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.document.UiPage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Fluent Java-first builder for constructing immutable {@link UiDocument},
 * {@link UiPage}, and {@link UiComponent} trees without depending on internal modules.
 */
public final class UiBuilder {

    private UiBuilder() {
    }

    public static DocumentBuilder document(String id) {
        return new DocumentBuilder(id);
    }

    public static PageBuilder page(String id) {
        return new PageBuilder(id);
    }

    public static ComponentBuilder component(String id, ComponentType type) {
        return new ComponentBuilder(id, type);
    }

    public static ComponentBuilder panel(String id) {
        return component(id, ComponentType.PANEL);
    }

    public static ComponentBuilder text(String id, String text) {
        return component(id, ComponentType.TEXT).prop("text", text);
    }

    public static ComponentBuilder image(String id, String assetId) {
        return component(id, ComponentType.IMAGE).prop("asset", assetId);
    }

    public static ComponentBuilder item(String id, String itemId) {
        return component(id, ComponentType.ITEM).prop("item", itemId);
    }

    public static ComponentBuilder button(String id, String label) {
        return component(id, ComponentType.BUTTON).prop("text", label);
    }

    public static ComponentBuilder list(String id) {
        return component(id, ComponentType.LIST_CONTAINER);
    }

    public static ComponentBuilder scroll(String id) {
        return component(id, ComponentType.SCROLL_CONTAINER);
    }

    public static ComponentBuilder input(String id, String placeholder) {
        return component(id, ComponentType.INPUT_BOX).prop("placeholder", placeholder);
    }

    public static final class DocumentBuilder {
        private final String id;
        private int schemaVersion = UiDocument.CURRENT_SCHEMA_VERSION;
        private final Map<String, String> themeTokens = new LinkedHashMap<>();
        private final List<UiPage> pages = new ArrayList<>();

        private DocumentBuilder(String id) {
            this.id = Objects.requireNonNull(id, "id");
        }

        public DocumentBuilder schemaVersion(int schemaVersion) {
            if (schemaVersion <= 0) {
                throw new IllegalArgumentException("schemaVersion must be positive");
            }
            this.schemaVersion = schemaVersion;
            return this;
        }

        public DocumentBuilder themeToken(String key, String value) {
            this.themeTokens.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
            return this;
        }

        public DocumentBuilder themeTokens(Map<String, String> tokens) {
            Objects.requireNonNull(tokens, "tokens").forEach(this::themeToken);
            return this;
        }

        public DocumentBuilder page(UiPage page) {
            this.pages.add(Objects.requireNonNull(page, "page"));
            return this;
        }

        public DocumentBuilder page(String pageId, Consumer<PageBuilder> customizer) {
            PageBuilder builder = UiBuilder.page(pageId);
            Objects.requireNonNull(customizer, "customizer").accept(builder);
            this.pages.add(builder.build());
            return this;
        }

        public UiDocument build() {
            return new BuiltDocument(
                    schemaVersion,
                    id,
                    Collections.unmodifiableMap(new LinkedHashMap<>(themeTokens)),
                    List.copyOf(pages)
            );
        }
    }

    public static final class PageBuilder {
        private final String id;
        private String title;
        private float width = 1920f;
        private float height = 1080f;
        private UiComponent root;

        private PageBuilder(String id) {
            this.id = Objects.requireNonNull(id, "id");
            this.title = id;
        }

        public PageBuilder title(String title) {
            this.title = Objects.requireNonNull(title, "title");
            return this;
        }

        public PageBuilder size(float width, float height) {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Page width and height must be positive");
            }
            this.width = width;
            this.height = height;
            return this;
        }

        public PageBuilder root(UiComponent root) {
            this.root = Objects.requireNonNull(root, "root");
            return this;
        }

        public PageBuilder root(Consumer<ComponentBuilder> customizer) {
            ComponentBuilder builder = UiBuilder.panel("root").bounds(0f, 0f, width, height);
            Objects.requireNonNull(customizer, "customizer").accept(builder);
            this.root = builder.build();
            return this;
        }

        public UiPage build() {
            UiComponent effectiveRoot = root != null
                    ? root
                    : UiBuilder.panel("root").bounds(0f, 0f, width, height).build();
            return new BuiltPage(id, title, width, height, effectiveRoot);
        }
    }

    public static final class ComponentBuilder {
        private final String id;
        private final ComponentType type;
        private final Map<String, Object> layout = new LinkedHashMap<>();
        private final Map<String, Object> style = new LinkedHashMap<>();
        private final Map<String, Object> properties = new LinkedHashMap<>();
        private final List<String> actions = new ArrayList<>();
        private final List<UiComponent> children = new ArrayList<>();

        private ComponentBuilder(String id, ComponentType type) {
            this.id = Objects.requireNonNull(id, "id");
            this.type = Objects.requireNonNull(type, "type");
        }

        public ComponentBuilder pos(float x, float y) {
            layout.put("x", x);
            layout.put("y", y);
            return this;
        }

        public ComponentBuilder size(float width, float height) {
            layout.put("width", width);
            layout.put("height", height);
            return this;
        }

        public ComponentBuilder bounds(float x, float y, float width, float height) {
            return pos(x, y).size(width, height);
        }

        public ComponentBuilder anchor(String anchor) {
            layout.put("anchor", Objects.requireNonNull(anchor, "anchor"));
            return this;
        }

        public ComponentBuilder flex(String direction, float gap) {
            layout.put("flex", Objects.requireNonNull(direction, "direction"));
            layout.put("gap", gap);
            return this;
        }

        public ComponentBuilder padding(float padding) {
            layout.put("padding", padding);
            return this;
        }

        public ComponentBuilder zOrder(int zOrder) {
            layout.put("zOrder", zOrder);
            return this;
        }

        public ComponentBuilder layout(String key, Object value) {
            layout.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
            return this;
        }

        public ComponentBuilder background(String color) {
            style.put("background", Objects.requireNonNull(color, "color"));
            return this;
        }

        public ComponentBuilder color(String color) {
            style.put("color", Objects.requireNonNull(color, "color"));
            return this;
        }

        public ComponentBuilder border(String color, float width) {
            style.put("borderColor", Objects.requireNonNull(color, "color"));
            style.put("borderWidth", width);
            return this;
        }

        public ComponentBuilder opacity(float opacity) {
            style.put("opacity", opacity);
            return this;
        }

        public ComponentBuilder fontSize(float fontSize) {
            style.put("fontSize", fontSize);
            return this;
        }

        public ComponentBuilder style(String key, Object value) {
            style.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
            return this;
        }

        public ComponentBuilder prop(String key, Object value) {
            properties.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
            return this;
        }

        public ComponentBuilder text(String text) {
            return prop("text", text);
        }

        public ComponentBuilder asset(String assetId) {
            return prop("asset", assetId);
        }

        public ComponentBuilder item(String itemId) {
            return prop("item", itemId);
        }

        public ComponentBuilder visible(boolean visible) {
            return prop("visible", visible);
        }

        public ComponentBuilder action(String actionId) {
            actions.add(Objects.requireNonNull(actionId, "actionId"));
            return this;
        }

        public ComponentBuilder actions(List<String> actionIds) {
            Objects.requireNonNull(actionIds, "actionIds").forEach(this::action);
            return this;
        }

        public ComponentBuilder child(UiComponent child) {
            children.add(Objects.requireNonNull(child, "child"));
            return this;
        }

        public ComponentBuilder child(ComponentBuilder childBuilder) {
            children.add(Objects.requireNonNull(childBuilder, "childBuilder").build());
            return this;
        }

        public UiComponent build() {
            return new BuiltComponent(
                    id,
                    type,
                    Collections.unmodifiableMap(new LinkedHashMap<>(layout)),
                    Collections.unmodifiableMap(new LinkedHashMap<>(style)),
                    Collections.unmodifiableMap(new LinkedHashMap<>(properties)),
                    List.copyOf(actions),
                    List.copyOf(children)
            );
        }
    }

    private record BuiltDocument(
            int schemaVersion,
            String id,
            Map<String, String> themeTokens,
            List<? extends UiPage> pages
    ) implements UiDocument {
    }

    private record BuiltPage(
            String id,
            String title,
            float width,
            float height,
            UiComponent root
    ) implements UiPage {
    }

    private record BuiltComponent(
            String id,
            ComponentType type,
            Map<String, Object> layout,
            Map<String, Object> style,
            Map<String, Object> properties,
            List<String> actions,
            List<? extends UiComponent> children
    ) implements UiComponent {
    }
}
