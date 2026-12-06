package dev.novus.ui.input;

import dev.novus.ui.layout.LayoutTree;

import java.util.Optional;

/**
 * Hit-tester contract against computed layout geometry.
 */
public interface HitTester {

    Optional<HitResult> hitTest(LayoutTree layout, float virtualX, float virtualY);
}
