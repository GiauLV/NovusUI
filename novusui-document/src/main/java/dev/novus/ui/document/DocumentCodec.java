package dev.novus.ui.document;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.ToNumberPolicy;
import com.google.gson.reflect.TypeToken;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * JSON (Gson) and YAML (SnakeYAML) serializer/deserializer for {@link UiDocument}.
 */
public final class DocumentCodec {

    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();

    private final Gson gson;
    private final Yaml yaml;

    public DocumentCodec() {
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE)
                .create();

        LoaderOptions loaderOptions = new LoaderOptions();
        loaderOptions.setAllowDuplicateKeys(false);
        DumperOptions dumperOptions = new DumperOptions();
        dumperOptions.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        dumperOptions.setPrettyFlow(true);
        dumperOptions.setIndent(2);
        this.yaml = new Yaml(new SafeConstructor(loaderOptions), new org.yaml.snakeyaml.representer.Representer(dumperOptions), dumperOptions, loaderOptions);
    }

    public String toJson(UiDocument document) {
        Objects.requireNonNull(document, "document");
        return gson.toJson(toRawMap(document));
    }

    public String toYaml(UiDocument document) {
        Objects.requireNonNull(document, "document");
        return yaml.dump(toRawMap(document));
    }

    public DocumentModel fromJson(String json) {
        return fromJson(json, null);
    }

    public DocumentModel fromJson(String json, DocumentMigrator migrator) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("JSON input must not be blank");
        }
        Map<String, Object> raw = gson.fromJson(json, MAP_TYPE);
        if (raw == null) {
            throw new IllegalArgumentException("JSON did not decode to an object");
        }
        if (migrator != null) {
            raw = migrator.migrateToCurrent(raw);
        }
        return fromRawMap(raw);
    }

    public DocumentModel fromYaml(String yamlText) {
        return fromYaml(yamlText, null);
    }

    public DocumentModel fromYaml(String yamlText, DocumentMigrator migrator) {
        if (yamlText == null || yamlText.isBlank()) {
            throw new IllegalArgumentException("YAML input must not be blank");
        }
        Object loaded = yaml.load(yamlText);
        if (!(loaded instanceof Map<?, ?> rawMap)) {
            throw new IllegalArgumentException("YAML root must be a mapping");
        }
        Map<String, Object> normalized = normalizeStringKeyMap(rawMap);
        if (migrator != null) {
            normalized = migrator.migrateToCurrent(normalized);
        }
        return fromRawMap(normalized);
    }

    public Map<String, Object> toRawMap(UiDocument document) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("schemaVersion", document.schemaVersion());
        root.put("id", document.id());
        root.put("themeTokens", new LinkedHashMap<>(document.themeTokens()));
        List<Map<String, Object>> pageList = new ArrayList<>(document.pages().size());
        for (UiPage page : document.pages()) {
            pageList.add(pageToRawMap(page));
        }
        root.put("pages", pageList);
        return root;
    }

    public DocumentModel fromRawMap(Map<String, Object> raw) {
        Objects.requireNonNull(raw, "raw");
        int schemaVersion = asInt(raw.get("schemaVersion"), 0);
        String id = asString(raw.get("id"), "");
        Map<String, String> tokens = asStringMap(raw.get("themeTokens"));
        List<PageModel> pages = new ArrayList<>();
        Object rawPages = raw.get("pages");
        if (rawPages instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> pageMap) {
                    pages.add(pageFromRawMap(normalizeStringKeyMap(pageMap)));
                }
            }
        }
        return new DocumentModel(schemaVersion, id, tokens, pages);
    }

    private static Map<String, Object> pageToRawMap(UiPage page) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", page.id());
        map.put("title", page.title());
        map.put("width", page.width());
        map.put("height", page.height());
        if (page.root() != null) {
            map.put("root", componentToRawMap(page.root()));
        }
        return map;
    }

    private static PageModel pageFromRawMap(Map<String, Object> raw) {
        String id = asString(raw.get("id"), "");
        String title = asString(raw.get("title"), id);
        float width = asFloat(raw.get("width"), PageModel.DEFAULT_WIDTH);
        float height = asFloat(raw.get("height"), PageModel.DEFAULT_HEIGHT);
        ComponentModel root = null;
        if (raw.get("root") instanceof Map<?, ?> rootMap) {
            root = componentFromRawMap(normalizeStringKeyMap(rootMap));
        }
        return new PageModel(id, title, width, height, root);
    }

    private static Map<String, Object> componentToRawMap(UiComponent component) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", component.id());
        map.put("type", component.type().name());
        if (!component.layout().isEmpty()) {
            map.put("layout", new LinkedHashMap<>(component.layout()));
        }
        if (!component.style().isEmpty()) {
            map.put("style", new LinkedHashMap<>(component.style()));
        }
        if (!component.properties().isEmpty()) {
            map.put("properties", new LinkedHashMap<>(component.properties()));
        }
        if (!component.actions().isEmpty()) {
            map.put("actions", new ArrayList<>(component.actions()));
        }
        if (!component.children().isEmpty()) {
            List<Map<String, Object>> children = new ArrayList<>(component.children().size());
            for (UiComponent child : component.children()) {
                children.add(componentToRawMap(child));
            }
            map.put("children", children);
        }
        return map;
    }

    private static ComponentModel componentFromRawMap(Map<String, Object> raw) {
        String id = asString(raw.get("id"), "");
        ComponentType type = parseComponentType(raw.get("type"));
        Map<String, Object> layout = asObjectMap(raw.get("layout"));
        Map<String, Object> style = asObjectMap(raw.get("style"));
        Map<String, Object> properties = asObjectMap(raw.get("properties"));
        List<String> actions = asStringList(raw.get("actions"));
        List<ComponentModel> children = new ArrayList<>();
        if (raw.get("children") instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> childMap) {
                    children.add(componentFromRawMap(normalizeStringKeyMap(childMap)));
                }
            }
        }
        return new ComponentModel(id, type, layout, style, properties, actions, children);
    }

    private static ComponentType parseComponentType(Object rawType) {
        if (rawType == null) {
            throw new IllegalArgumentException("Component is missing required 'type' field");
        }
        String normalized = String.valueOf(rawType).trim().toUpperCase(Locale.ROOT);
        return ComponentType.valueOf(normalized);
    }

    private static Map<String, Object> normalizeStringKeyMap(Map<?, ?> input) {
        Map<String, Object> out = new LinkedHashMap<>(input.size());
        for (Map.Entry<?, ?> entry : input.entrySet()) {
            if (entry.getKey() != null) {
                out.put(String.valueOf(entry.getKey()), normalizeValue(entry.getValue()));
            }
        }
        return out;
    }

    private static Object normalizeValue(Object value) {
        if (value instanceof Map<?, ?> m) {
            return normalizeStringKeyMap(m);
        }
        if (value instanceof List<?> l) {
            List<Object> out = new ArrayList<>(l.size());
            for (Object item : l) {
                out.add(normalizeValue(item));
            }
            return out;
        }
        return value;
    }

    private static Map<String, String> asStringMap(Object raw) {
        if (!(raw instanceof Map<?, ?> map)) {
            return Map.of();
        }
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                out.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asObjectMap(Object raw) {
        if (raw instanceof Map<?, ?> map) {
            return normalizeStringKeyMap(map);
        }
        return Map.of();
    }

    private static List<String> asStringList(Object raw) {
        if (!(raw instanceof List<?> list)) {
            return List.of();
        }
        List<String> out = new ArrayList<>(list.size());
        for (Object item : list) {
            if (item != null) {
                out.add(String.valueOf(item));
            }
        }
        return out;
    }

    private static String asString(Object value, String fallback) {
        return value == null ? fallback : String.valueOf(value);
    }

    private static int asInt(Object value, int fallback) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        if (value instanceof String s && !s.isBlank()) {
            return Integer.parseInt(s.trim());
        }
        return fallback;
    }

    private static float asFloat(Object value, float fallback) {
        if (value instanceof Number n) {
            return n.floatValue();
        }
        if (value instanceof String s && !s.isBlank()) {
            return Float.parseFloat(s.trim());
        }
        return fallback;
    }
}
