package dev.novus.ui.render.world;

import dev.novus.ui.api.UiSession;
import dev.novus.ui.input.PointerState;
import dev.novus.ui.render.RenderMetrics;
import dev.novus.ui.render.RenderScene;
import dev.novus.ui.render.RendererBackend;
import dev.novus.ui.render.SceneDiff;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * POC-B {@link RendererBackend}: Clean-room world-space Display Entity renderer.
 * <p>
 * Renders UI scenes as per-viewer {@code TextDisplay}, {@code ItemDisplay}, and {@code BlockDisplay}
 * entities positioned on a {@link WorldPanelPlane} in front of the player, with ray-plane aim pointer
 * support ({@link AimRaycaster}) and without forcing {@code GameMode.SPECTATOR} lock by default.
 */
public final class WorldRendererBackend implements RendererBackend {

    public static final String BACKEND_ID = "world-display";

    private static final float DEFAULT_VIRTUAL_WIDTH = 1920.0f;
    private static final float DEFAULT_VIRTUAL_HEIGHT = 1080.0f;

    private final WorldRendererConfig config;
    private final WorldEntityTracker tracker;
    private final DisplayNodeMapper mapper;
    private final ViewerPoseProvider poseProvider;
    private final AimRaycaster raycaster;
    private final Map<UUID, RenderMetrics> metricsBySession = new ConcurrentHashMap<>();

    public WorldRendererBackend(
            WorldRendererConfig config,
            DisplayEntityGateway gateway,
            ViewerPoseProvider poseProvider
    ) {
        this.config = config;
        this.tracker = new WorldEntityTracker(gateway);
        this.mapper = new DisplayNodeMapper(config.zStepMeters());
        this.poseProvider = poseProvider;
        this.raycaster = new AimRaycaster(config.maxRayDistanceMeters());
    }

    @Override
    public String id() {
        return BACKEND_ID;
    }

    public WorldRendererConfig config() {
        return config;
    }

    public WorldEntityTracker tracker() {
        return tracker;
    }

    public AimRaycaster raycaster() {
        return raycaster;
    }

    @Override
    public void openSession(UiSession session) {
        ViewerPoseProvider.ViewerPose pose = poseProvider.getPose(session.getPlayerId())
                .orElse(new ViewerPoseProvider.ViewerPose(
                        new UUID(0L, 0L),
                        new Vec3(0.0, 64.0, 0.0),
                        0.0f,
                        0.0f
                ));

        WorldPanelPlane plane = WorldPanelPlane.fromViewerPose(
                pose.eyePosition(),
                pose.yawDeg(),
                pose.pitchDeg(),
                config.panelDistanceMeters(),
                config.panelWidthMeters(),
                config.panelHeightMeters(),
                DEFAULT_VIRTUAL_WIDTH,
                DEFAULT_VIRTUAL_HEIGHT
        );

        tracker.openSession(session.getSessionId(), session.getPlayerId(), pose.worldId(), plane);
        metricsBySession.put(session.getSessionId(), RenderMetrics.EMPTY);
    }

    @Override
    public void render(UiSession session, RenderScene scene, SceneDiff diff, PointerState pointer) {
        long startNanos = System.nanoTime();
        UUID sessionId = session.getSessionId();

        Optional<WorldPanelPlane> planeOpt = tracker.getPlane(sessionId);
        if (planeOpt.isEmpty()) {
            openSession(session);
            planeOpt = tracker.getPlane(sessionId);
        }
        WorldPanelPlane plane = planeOpt.orElseThrow();

        // Update virtual dimensions if the scene specifies a custom viewport.
        if (Math.abs(plane.virtualWidth() - scene.viewportWidth()) > 0.01f
                || Math.abs(plane.virtualHeight() - scene.viewportHeight()) > 0.01f) {
            plane = new WorldPanelPlane(
                    plane.origin(),
                    plane.right(),
                    plane.down(),
                    plane.normal(),
                    plane.widthMeters(),
                    plane.heightMeters(),
                    scene.viewportWidth(),
                    scene.viewportHeight(),
                    plane.yawDeg(),
                    plane.pitchDeg()
            );
            tracker.updatePlane(sessionId, plane);
        }

        List<DisplaySpec> specs = mapper.mapScene(scene, plane, pointer, config.renderCursorEntity());
        WorldEntityTracker.ReconcileResult result = tracker.reconcile(sessionId, specs);

        long elapsedNanos = System.nanoTime() - startNanos;
        RenderMetrics prev = metricsBySession.getOrDefault(sessionId, RenderMetrics.EMPTY);
        metricsBySession.put(sessionId, new RenderMetrics(
                prev.frameCount() + 1L,
                elapsedNanos,
                result.activeEntityCount(),
                result.dirtyCount(),
                prev.packetCount() + result.packets(),
                prev.packetBytes() + result.packetBytes()
        ));
    }

    /**
     * Computes a {@link PointerState} from the viewer's current aim ray against the session's panel.
     * Does NOT lock or mutate the player's {@code GameMode}.
     */
    public Optional<PointerState> sampleAimPointer(
            UUID sessionId,
            UUID playerId,
            boolean primaryDown,
            boolean secondaryDown,
            boolean clampToPanel
    ) {
        Optional<WorldPanelPlane> planeOpt = tracker.getPlane(sessionId);
        Optional<ViewerPoseProvider.ViewerPose> poseOpt = poseProvider.getPose(playerId);
        if (planeOpt.isEmpty() || poseOpt.isEmpty()) {
            return Optional.empty();
        }
        ViewerPoseProvider.ViewerPose pose = poseOpt.get();
        return raycaster.toPointerState(
                pose.eyePosition(),
                pose.yawDeg(),
                pose.pitchDeg(),
                planeOpt.get(),
                primaryDown,
                secondaryDown,
                clampToPanel,
                System.nanoTime()
        );
    }

    @Override
    public void closeSession(UUID sessionId) {
        tracker.teardownSession(sessionId);
        metricsBySession.remove(sessionId);
    }

    public void onPlayerQuit(UUID playerId) {
        tracker.teardownPlayer(playerId);
    }

    public void onPlayerChangedWorld(UUID playerId) {
        tracker.teardownPlayer(playerId);
    }

    public void onWorldUnload(UUID worldId) {
        tracker.teardownWorld(worldId);
    }

    public void shutdown() {
        tracker.teardownAll();
        metricsBySession.clear();
    }

    @Override
    public RenderMetrics metrics(UUID sessionId) {
        return metricsBySession.getOrDefault(sessionId, RenderMetrics.EMPTY);
    }
}
