package dev.novus.ui.layout;

import dev.novus.ui.document.UiPage;

/**
 * Deterministic layout engine contract.
 */
public interface LayoutEngine {

    LayoutTree compute(UiPage page, float viewportWidth, float viewportHeight);
}
