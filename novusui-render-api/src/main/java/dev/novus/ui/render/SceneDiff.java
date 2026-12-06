package dev.novus.ui.render;

import java.util.List;

/**
 * Frame-to-frame delta of render nodes for dirty updates.
 */
public record SceneDiff(
        List<RenderNode> added,
        List<RenderNode> updated,
        List<String> removedIds
) {
    public SceneDiff {
        added = added == null ? List.of() : List.copyOf(added);
        updated = updated == null ? List.of() : List.copyOf(updated);
        removedIds = removedIds == null ? List.of() : List.copyOf(removedIds);
    }

    public boolean isEmpty() {
        return added.isEmpty() && updated.isEmpty() && removedIds.isEmpty();
    }
}
