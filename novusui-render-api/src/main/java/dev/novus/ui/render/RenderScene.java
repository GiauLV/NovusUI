package dev.novus.ui.render;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Backend-neutral render scene snapshot for a single session frame.
 */
public record RenderScene(
        UUID sessionId,
        String pageId,
        float viewportWidth,
        float viewportHeight,
        Map<RenderLayer, List<RenderNode>> layers
) {
    public RenderScene {
        layers = layers == null ? Map.of() : Map.copyOf(layers);
    }
}
