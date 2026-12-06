package dev.novus.ui.api;

/**
 * Functional callback for UI component interactions.
 */
@FunctionalInterface
public interface UiAction {

    void execute(UiContext context);
}
