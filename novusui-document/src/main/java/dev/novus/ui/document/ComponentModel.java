package dev.novus.ui.document;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable {@link UiComponent} implementation with fluent builder and typed factory helpers.
 */
public final class ComponentModel implements UiComponent {

    private final String id;
    private final ComponentType type;
    private final Map<String, Object> layout;
    private final Map<String, Object> style;
    private final Map<String, Object> properties;
    private final List<String> actions;
    private final List<ComponentModel> children;

    public ComponentModel(
            String id,
            ComponentType type,
            Map<String, Object> layout,
            Map<String, Object> style,
            Map<String, Object> properties,
            List<String> actions,
            List<? extends UiComponent> children
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.type = Objects.requireNonNull(type, "type");
        this.layout = DocumentCollections.immutableMap(layout);
        this.style = DocumentCollections.immutableMap(style);
        this.properties = DocumentCollections.immutableMap(properties);
        this.actions = DocumentCollections.immutableList(actions);
        if (children == null || children.isEmpty()) {
            this.children = List.of();
        } else {
            List<ComponentModel> copied = new ArrayList<>(children.size());
            for (UiComponent child : children) {
                copied.add(copyOf(child));
            }
            this.children = List.copyOf(copied);
        }
    }

    public static ComponentModel copyOf(UiComponent source) {
        if (source instanceof ComponentModel model) {
            return model;
        }
        Objects.requireNonNull(source, "component");
        return new ComponentModel(
                source.id(),
                source.type(),
                source.layout(),
                source.style(),
                source.properties(),
                source.actions(),
                source.children()
        );
    }

    public static Builder builder(String id, ComponentType type) {
        return new Builder(id, type);
    }

    public static Builder panel(String id) {
        return builder(id, ComponentType.PANEL);
    }

    public static Builder text(String id, String text) {
        return builder(id, ComponentType.TEXT).property("text", text);
    }

    public static Builder image(String id, String assetId) {
        return builder(id, ComponentType.IMAGE).property("asset", assetId);
    }

    public static Builder item(String id, String itemId) {
        return builder(id, ComponentType.ITEM).property("item", itemId);
    }

    public static Builder listContainer(String id) {
        return builder(id, ComponentType.LIST_CONTAINER);
    }

    public static Builder scrollContainer(String id) {
        return builder(id, ComponentType.SCROLL_CONTAINER);
    }

    public static Builder inputBox(String id) {
        return builder(id, ComponentType.INPUT_BOX);
    }

    public static Builder button(String id, String label) {
        return builder(id, ComponentType.BUTTON).property("text", label);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public ComponentType type() {
        return type;
    }

    @Override
    public Map<String, Object> layout() {
        return layout;
    }

    @Override
    public Map<String, Object> style() {
        return style;
    }

    @Override
    public Map<String, Object> properties() {
        return properties;
    }

    @Override
    public List<String> actions() {
        return actions;
    }

    @Override
    public List<? extends UiComponent> children() {
        return children;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ComponentModel that)) return false;
        return Objects.equals(id, that.id)
                && type == that.type
                && Objects.equals(layout, that.layout)
                && Objects.equals(style, that.style)
                && Objects.equals(properties, that.properties)
                && Objects.equals(actions, that.actions)
                && Objects.equals(children, that.children);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, layout, style, properties, actions, children);
    }

    @Override
    public String toString() {
        return "ComponentModel{id='" + id + "', type=" + type + ", children=" + children.size() + '}';
    }

    public static final class Builder {
        private final String id;
        private final ComponentType type;
        private final Map<String, Object> layout = new LinkedHashMap<>();
        private final Map<String, Object> style = new LinkedHashMap<>();
        private final Map<String, Object> properties = new LinkedHashMap<>();
        private final List<String> actions = new ArrayList<>();
        private final List<UiComponent> children = new ArrayList<>();

        private Builder(String id, ComponentType type) {
            this.id = Objects.requireNonNull(id, "id");
            this.type = Objects.requireNonNull(type, "type");
        }

        public Builder layout(String key, Object value) {
            this.layout.put(Objects.requireNonNull(key, "key"), value);
            return this;
        }

        public Builder layoutAll(Map<String, Object> entries) {
            if (entries != null) {
                this.layout.putAll(entries);
            }
            return this;
        }

        public Builder style(String key, Object value) {
            this.style.put(Objects.requireNonNull(key, "key"), value);
            return this;
        }

        public Builder styleAll(Map<String, Object> entries) {
            if (entries != null) {
                this.style.putAll(entries);
            }
            return this;
        }

        public Builder property(String key, Object value) {
            this.properties.put(Objects.requireNonNull(key, "key"), value);
            return this;
        }

        public Builder propertiesAll(Map<String, Object> entries) {
            if (entries != null) {
                this.properties.putAll(entries);
            }
            return this;
        }

        public Builder action(String action) {
            this.actions.add(Objects.requireNonNull(action, "action"));
            return this;
        }

        public Builder child(UiComponent child) {
            this.children.add(Objects.requireNonNull(child, "child"));
            return this;
        }

        public Builder children(List<? extends UiComponent> children) {
            if (children != null) {
                this.children.addAll(children);
            }
            return this;
        }

        public ComponentModel build() {
            return new ComponentModel(id, type, layout, style, properties, actions, children);
        }
    }
}
