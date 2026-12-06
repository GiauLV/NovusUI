package dev.novus.ui.render.world;

/**
 * Configuration for the POC-B world-space Display Entity renderer.
 * <p>
 * Note: {@code lockSpectatorMode} defaults to {@code false} so players are never
 * forced into {@code GameMode.SPECTATOR} by default.
 */
public record WorldRendererConfig(
        double panelDistanceMeters,
        double panelWidthMeters,
        double panelHeightMeters,
        double zStepMeters,
        double maxRayDistanceMeters,
        float viewRange,
        boolean lockSpectatorMode,
        boolean renderCursorEntity
) {
    public static final WorldRendererConfig DEFAULT = new WorldRendererConfig(
            2.6,
            2.4,
            1.35,
            0.002,
            16.0,
            1.0f,
            false,
            true
    );

    public WorldRendererConfig {
        if (panelDistanceMeters <= 0.2) {
            throw new IllegalArgumentException("panelDistanceMeters must be > 0.2");
        }
        if (panelWidthMeters <= 0.0 || panelHeightMeters <= 0.0) {
            throw new IllegalArgumentException("Panel dimensions must be positive");
        }
        if (zStepMeters <= 0.0) {
            throw new IllegalArgumentException("zStepMeters must be positive");
        }
    }
}
