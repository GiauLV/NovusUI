package dev.novus.ui.input;

import dev.novus.ui.layout.LayoutNode;
import dev.novus.ui.layout.LayoutTree;
import dev.novus.ui.layout.Rect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Default {@link HitTester} that evaluates visibility, hierarchical {@code clipBounds}
 * intersection, component {@code bounds}, and {@code zOrder} (with paint-order tie breaking).
 */
public final class DefaultHitTester implements HitTester {

    private record Candidate(HitResult result, int orderIndex) {
    }

    @Override
    public Optional<HitResult> hitTest(LayoutTree layout, float virtualX, float virtualY) {
        List<HitResult> hits = hitTestAll(layout, virtualX, virtualY);
        return hits.isEmpty() ? Optional.empty() : Optional.of(hits.get(0));
    }

    /**
     * Returns all matching {@link HitResult}s ordered from topmost to bottommost.
     */
    public List<HitResult> hitTestAll(LayoutTree layout, float virtualX, float virtualY) {
        if (layout == null) {
            return List.of();
        }

        List<Candidate> candidates = new ArrayList<>();
        if (layout.root() != null) {
            collectFromTree(layout.root(), null, virtualX, virtualY, candidates);
        } else if (!layout.zOrdered().isEmpty()) {
            for (LayoutNode node : layout.zOrdered()) {
                if (node == null || !node.visible()) {
                    continue;
                }
                evaluateNode(node, node.clipBounds(), virtualX, virtualY, candidates);
            }
        }

        if (candidates.isEmpty()) {
            return List.of();
        }

        candidates.sort(
                Comparator.comparingInt((Candidate c) -> c.result().zOrder()).reversed()
                        .thenComparing(Comparator.comparingInt(Candidate::orderIndex).reversed())
        );

        List<HitResult> results = new ArrayList<>(candidates.size());
        for (Candidate candidate : candidates) {
            results.add(candidate.result());
        }
        return List.copyOf(results);
    }

    private void collectFromTree(
            LayoutNode node,
            Rect inheritedClip,
            float virtualX,
            float virtualY,
            List<Candidate> candidates
    ) {
        if (node == null || !node.visible()) {
            return;
        }

        Rect effectiveClip = intersectClips(inheritedClip, node.clipBounds());
        if (effectiveClip != null && !effectiveClip.contains(virtualX, virtualY)) {
            return;
        }

        evaluateNode(node, effectiveClip, virtualX, virtualY, candidates);

        for (LayoutNode child : node.children()) {
            collectFromTree(child, effectiveClip, virtualX, virtualY, candidates);
        }
    }

    private void evaluateNode(
            LayoutNode node,
            Rect effectiveClip,
            float virtualX,
            float virtualY,
            List<Candidate> candidates
    ) {
        Rect bounds = node.bounds();
        if (bounds == null || !bounds.contains(virtualX, virtualY)) {
            return;
        }
        if (effectiveClip != null && !effectiveClip.contains(virtualX, virtualY)) {
            return;
        }

        float localX = virtualX - bounds.x();
        float localY = virtualY - bounds.y();
        HitResult result = new HitResult(node.componentId(), bounds, node.zOrder(), localX, localY);
        candidates.add(new Candidate(result, candidates.size()));
    }

    private static Rect intersectClips(Rect parentClip, Rect nodeClip) {
        if (parentClip == null) {
            return nodeClip;
        }
        if (nodeClip == null) {
            return parentClip;
        }
        return parentClip.intersect(nodeClip);
    }
}
