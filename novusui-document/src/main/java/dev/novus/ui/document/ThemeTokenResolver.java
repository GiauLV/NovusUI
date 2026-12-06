package dev.novus.ui.document;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves theme token references ({@code ${token}} or {@code token:name}) against a document's token table.
 */
public final class ThemeTokenResolver {

    private static final Pattern DOLLAR_TOKEN = Pattern.compile("\\$\\{([a-zA-Z0-9_.-]+)}");
    private static final String PREFIX = "token:";

    private ThemeTokenResolver() {
    }

    public static String resolveString(String value, Map<String, String> tokens) {
        if (value == null || tokens == null || tokens.isEmpty()) {
            return value;
        }
        if (value.startsWith(PREFIX)) {
            String key = value.substring(PREFIX.length());
            return tokens.getOrDefault(key, value);
        }
        Matcher matcher = DOLLAR_TOKEN.matcher(value);
        if (!matcher.find()) {
            return value;
        }
        StringBuilder sb = new StringBuilder();
        matcher.reset();
        while (matcher.find()) {
            String key = matcher.group(1);
            String replacement = tokens.getOrDefault(key, matcher.group(0));
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    public static Object resolveValue(Object value, Map<String, String> tokens) {
        if (value == null || tokens == null || tokens.isEmpty()) {
            return value;
        }
        if (value instanceof String s) {
            return resolveString(s, tokens);
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> resolved = new LinkedHashMap<>(map.size());
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null) {
                    resolved.put(String.valueOf(entry.getKey()), resolveValue(entry.getValue(), tokens));
                }
            }
            return resolved;
        }
        if (value instanceof List<?> list) {
            List<Object> resolved = new ArrayList<>(list.size());
            for (Object item : list) {
                resolved.add(resolveValue(item, tokens));
            }
            return resolved;
        }
        return value;
    }

    public static DocumentModel resolveDocument(UiDocument document) {
        Map<String, String> tokens = document.themeTokens();
        if (tokens == null || tokens.isEmpty()) {
            return DocumentModel.copyOf(document);
        }
        List<PageModel> resolvedPages = new ArrayList<>(document.pages().size());
        for (UiPage page : document.pages()) {
            ComponentModel resolvedRoot = page.root() == null ? null : resolveComponent(page.root(), tokens);
            resolvedPages.add(new PageModel(page.id(), resolveString(page.title(), tokens), page.width(), page.height(), resolvedRoot));
        }
        return new DocumentModel(document.schemaVersion(), document.id(), tokens, resolvedPages);
    }

    private static ComponentModel resolveComponent(UiComponent component, Map<String, String> tokens) {
        @SuppressWarnings("unchecked")
        Map<String, Object> layout = (Map<String, Object>) resolveValue(component.layout(), tokens);
        @SuppressWarnings("unchecked")
        Map<String, Object> style = (Map<String, Object>) resolveValue(component.style(), tokens);
        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) resolveValue(component.properties(), tokens);

        List<ComponentModel> children = new ArrayList<>(component.children().size());
        for (UiComponent child : component.children()) {
            children.add(resolveComponent(child, tokens));
        }
        return new ComponentModel(
                component.id(),
                component.type(),
                layout,
                style,
                props,
                component.actions(),
                children
        );
    }
}
