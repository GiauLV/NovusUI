package dev.novus.ui.render.screen;

import dev.novus.ui.api.UiSession;
import dev.novus.ui.input.PointerState;
import dev.novus.ui.render.RenderLayer;
import dev.novus.ui.render.RenderMetrics;
import dev.novus.ui.render.RenderMetricsTracker;
import dev.novus.ui.render.RenderNode;
import dev.novus.ui.render.RenderScene;
import dev.novus.ui.render.RendererBackend;
import dev.novus.ui.render.SceneDiff;
import dev.novus.ui.render.SceneDiffEngine;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * POC-A: Clean-room BossBar screen-space {@link RendererBackend}.
 *
 * <p>Partitions rendering across dedicated {@link BossBar.Color#WHITE} bars per {@link RenderLayer}
 * ({@code STATIC}, {@code DYNAMIC}, {@code HOVER}, {@code CURSOR}, {@code ANIMATION}) so cursor
 * and hover updates never retransmit static page glyphs.
 */
public final class BossBarScreenRenderer implements RendererBackend {

    public static final String BACKEND_ID = "novusui:screen-bossbar";

    private final BossBarTransport transport;
    private final BossBarLayerEncoder encoder;
    private final BossBarGuard guard;
    private final Map<UUID, SessionRenderState> sessions = new ConcurrentHashMap<>();

    public BossBarScreenRenderer() {
        this(new PaperBossBarTransport(), new BossBarLayerEncoder(), new BossBarGuard());
    }

    public BossBarScreenRenderer(BossBarTransport transport, BossBarLayerEncoder encoder, BossBarGuard guard) {
        this.transport = Objects.requireNonNull(transport, "transport");
        this.encoder = Objects.requireNonNull(encoder, "encoder");
        this.guard = Objects.requireNonNull(guard, "guard");
    }

    @Override
    public String id() {
        return BACKEND_ID;
    }

    public BossBarGuard guard() {
        return guard;
    }

    @Override
    public void openSession(UiSession session) {
        Objects.requireNonNull(session, "session");
        UUID sessionId = session.getSessionId();
        sessions.computeIfAbsent(sessionId, _ -> new SessionRenderState(session.getPlayerId()));
        guard.setFullScreenActive(session.getPlayerId(), true);
    }

    @Override
    public void render(UiSession session, RenderScene scene, SceneDiff diff, PointerState pointer) {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(scene, "scene");

        long startNanos = System.nanoTime();
        SessionRenderState state = sessions.computeIfAbsent(
                session.getSessionId(),
                _ -> new SessionRenderState(session.getPlayerId())
        );

        Set<RenderLayer> dirty = SceneDiffEngine.dirtyLayers(state.lastScene, scene);
        // Cursor layer always updates when pointer moves even if scene nodes are unchanged
        if (pointer != null && !pointer.equals(state.lastPointer)) {
            dirty = addCursorLayer(dirty);
        }

        long packetsSent = 0L;
        long bytesSent = 0L;
        int dirtyNodeCount = diff == null
                ? SceneDiffEngine.countNodes(scene)
                : diff.added().size() + diff.updated().size() + diff.removedIds().size();

        for (RenderLayer layer : dirty) {
            List<RenderNode> layerNodes = scene.layers().getOrDefault(layer, List.of());
            BossBarLayerEncoder.EncodedLayer encoded = encoder.encode(
                    layer,
                    layerNodes,
                    scene.viewportWidth(),
                    scene.viewportHeight(),
                    layer == RenderLayer.CURSOR ? pointer : null
            );

            BossBar bar = state.bars.get(layer);
            if (encoded.isEmpty()) {
                if (bar != null && state.shownBars.remove(layer)) {
                    transport.hideBossBar(state.playerId, bar);
                    packetsSent++;
                }
                continue;
            }

            if (bar == null) {
                bar = BossBar.bossBar(
                        encoded.title(),
                        0.0f,
                        BossBar.Color.WHITE,
                        BossBar.Overlay.PROGRESS
                );
                state.bars.put(layer, bar);
            } else {
                bar.name(encoded.title());
            }

            if (state.shownBars.add(layer)) {
                transport.showBossBar(state.playerId, bar);
            }
            packetsSent++;
            bytesSent += encoded.utf8Bytes();
        }

        state.lastScene = scene;
        state.lastPointer = pointer;

        long elapsed = System.nanoTime() - startNanos;
        state.metrics.recordFrame(
                elapsed,
                SceneDiffEngine.countNodes(scene),
                dirtyNodeCount,
                packetsSent,
                bytesSent
        );
    }

    @Override
    public void closeSession(UUID sessionId) {
        if (sessionId == null) {
            return;
        }
        SessionRenderState state = sessions.remove(sessionId);
        if (state == null) {
            return;
        }
        for (RenderLayer layer : List.copyOf(state.shownBars)) {
            BossBar bar = state.bars.get(layer);
            if (bar != null) {
                transport.hideBossBar(state.playerId, bar);
            }
        }
        state.shownBars.clear();
        state.bars.clear();
        guard.setFullScreenActive(state.playerId, false);
        guard.drainSuppressedBars(state.playerId);
    }

    @Override
    public RenderMetrics metrics(UUID sessionId) {
        if (sessionId == null) {
            return RenderMetrics.EMPTY;
        }
        SessionRenderState state = sessions.get(sessionId);
        return state == null ? RenderMetrics.EMPTY : state.metrics.snapshot();
    }

    private static Set<RenderLayer> addCursorLayer(Set<RenderLayer> dirty) {
        java.util.EnumSet<RenderLayer> copy = java.util.EnumSet.noneOf(RenderLayer.class);
        copy.addAll(dirty);
        copy.add(RenderLayer.CURSOR);
        return copy;
    }

    private static final class SessionRenderState {
        final UUID playerId;
        final Map<RenderLayer, BossBar> bars = new EnumMap<>(RenderLayer.class);
        final Set<RenderLayer> shownBars = java.util.EnumSet.noneOf(RenderLayer.class);
        final RenderMetricsTracker metrics = new RenderMetricsTracker();
        RenderScene lastScene;
        PointerState lastPointer;

        SessionRenderState(UUID playerId) {
            this.playerId = Objects.requireNonNull(playerId, "playerId");
        }
    }
}
