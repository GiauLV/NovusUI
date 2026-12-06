package dev.novus.ui.document;

/**
 * Immutable contract for a single page inside a {@link UiDocument}.
 */
public interface UiPage {

    String id();

    String title();

    float width();

    float height();

    UiComponent root();
}
