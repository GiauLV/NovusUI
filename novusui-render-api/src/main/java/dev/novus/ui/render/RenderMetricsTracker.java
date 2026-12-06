package dev.novus.ui.render;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe telemetry accumulator producing immutable {@link RenderMetrics} snapshots.
 */
public final class RenderMetricsTracker {

    private final AtomicLong frameCount = new AtomicLong();
    private final AtomicLong lastRenderNanos = new AtomicLong();
    private final AtomicInteger nodeCount = new AtomicInteger();
    private final AtomicInteger dirtyNodeCount = new AtomicInteger();
    private final AtomicLong packetCount = new AtomicLong();
    private final AtomicLong packetBytes = new AtomicLong();

    /**
     * Records a completed render frame.
     */
    public void recordFrame(long renderNanos, int totalNodes, int dirtyNodes, long packetsSent, long bytesSent) {
        frameCount.incrementAndGet();
        lastRenderNanos.set(Math.max(0L, renderNanos));
        nodeCount.set(Math.max(0, totalNodes));
        dirtyNodeCount.set(Math.max(0, dirtyNodes));
        if (packetsSent > 0) {
            packetCount.addAndGet(packetsSent);
        }
        if (bytesSent > 0) {
            packetBytes.addAndGet(bytesSent);
        }
    }

    /**
     * Returns an immutable {@link RenderMetrics} snapshot of the accumulated counters.
     */
    public RenderMetrics snapshot() {
        return new RenderMetrics(
                frameCount.get(),
                lastRenderNanos.get(),
                nodeCount.get(),
                dirtyNodeCount.get(),
                packetCount.get(),
                packetBytes.get()
        );
    }

    /**
     * Resets all telemetry counters to zero.
     */
    public void reset() {
        frameCount.set(0L);
        lastRenderNanos.set(0L);
        nodeCount.set(0);
        dirtyNodeCount.set(0);
        packetCount.set(0L);
        packetBytes.set(0L);
    }
}
