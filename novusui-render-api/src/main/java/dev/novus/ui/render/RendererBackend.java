package dev.novus.ui.render;

import dev.novus.ui.api.UiSession;
import dev.novus.ui.input.PointerState;

import java.util.UUID;

/**
 * Service provider interface for NovusUI rendering backends (POC-A screen, POC-B world).
 */
public interface RendererBackend {

    String id();

    void openSession(UiSession session);

    void render(UiSession session, RenderScene scene, SceneDiff diff, PointerState pointer);

    void closeSession(UUID sessionId);

    RenderMetrics metrics(UUID sessionId);
}
