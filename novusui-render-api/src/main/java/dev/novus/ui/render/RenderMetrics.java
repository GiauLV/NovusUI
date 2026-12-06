package dev.novus.ui.render;

/**
 * Per-session telemetry metrics reported by a {@link RendererBackend}.
 */
public record RenderMetrics(
        long frameCount,
        long lastRenderNanos,
        int nodeCount,
        int dirtyNodeCount,
        long packetCount,
        long packetBytes
) {
    public static final RenderMetrics EMPTY = new RenderMetrics(0L, 0L, 0, 0, 0L, 0L);
}
