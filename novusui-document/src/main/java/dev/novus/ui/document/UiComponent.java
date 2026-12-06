package dev.novus.ui.document;

import java.util.List;
import java.util.Map;

/**
 * Immutable contract for a UI component node within a {@link UiPage}.
 */
public interface UiComponent {

    String id();

    ComponentType type();

    Map<String, Object> layout();

    Map<String, Object> style();

    Map<String, Object> properties();

    List<String> actions();

    List<? extends UiComponent> children();
}
