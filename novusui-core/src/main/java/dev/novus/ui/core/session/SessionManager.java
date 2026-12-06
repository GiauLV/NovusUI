package dev.novus.ui.core.session;

import dev.novus.ui.api.SessionState;
import dev.novus.ui.api.event.CloseReason;
import dev.novus.ui.api.event.UiSessionCloseEvent;
import dev.novus.ui.api.event.UiSessionOpenEvent;
import dev.novus.ui.api.event.UiSessionOpenedEvent;
import dev.novus.ui.api.event.UiSessionPageChangeEvent;
import dev.novus.ui.core.render.SceneCompiler;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.document.UiPage;
import dev.novus.ui.input.InputSource;
import dev.novus.ui.input.PointerState;
import dev.novus.ui.layout.LayoutEngine;
import dev.novus.ui.layout.LayoutTree;
import dev.novus.ui.render.RenderScene;
import dev.novus.ui.render.RendererBackend;
import dev.novus.ui.render.SceneDiff;
import dev.novus.ui.render.SceneDiffEngine;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Manages UUID-isolated {@link ManagedUiSession} instances, lifecycle transitions,
 * render ticks, and idempotent cleanup.
 */
public final class SessionManager {

    private final Map<UUID, ManagedUiSession> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, RenderScene> lastScenes = new ConcurrentHashMap<>();
    private final Map<UUID, PointerState> pointers = new ConcurrentHashMap<>();

    private final LayoutEngine layoutEngine;
    private final RendererBackend rendererBackend;
    private final InputSource inputSource;
    private final boolean fireBukkitEvents;

    private final AtomicLong totalOpened = new AtomicLong();
    private final AtomicLong totalClosed = new AtomicLong();

    public SessionManager(
            LayoutEngine layoutEngine,
            RendererBackend rendererBackend,
            InputSource inputSource,
            boolean fireBukkitEvents
    ) {
        this.layoutEngine = Objects.requireNonNull(layoutEngine, "layoutEngine");
        this.rendererBackend = Objects.requireNonNull(rendererBackend, "rendererBackend");
        this.inputSource = inputSource;
        this.fireBukkitEvents = fireBukkitEvents;
    }

    public ManagedUiSession open(UUID playerId, UiDocument document) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(document, "document");
        if (document.pages().isEmpty()) {
            throw new IllegalArgumentException("Document '" + document.id() + "' has no pages");
        }

        // Idempotently close any existing session for this player first.
        close(playerId, CloseReason.PLUGIN_API);

        String firstPageId = document.pages().getFirst().id();
        ManagedUiSession session = new ManagedUiSession(
                playerId,
                document,
                firstPageId,
                () -> teardownSession(playerId),
                this::handlePageChange
        );

        if (!session.beginOpening()) {
            throw new IllegalStateException("Unable to transition new session to OPENING");
        }

        if (fireBukkitEvents) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                UiSessionOpenEvent openEvent = new UiSessionOpenEvent(player, session, document);
                Bukkit.getPluginManager().callEvent(openEvent);
                if (openEvent.isCancelled()) {
                    session.close();
                    return session;
                }
            }
        }

        sessions.put(playerId, session);
        pointers.put(playerId, PointerState.center(1920f, 1080f, System.nanoTime()));
        rendererBackend.openSession(session);
        if (inputSource != null) {
            inputSource.start(playerId);
        }
        session.registerCleanup(() -> rendererBackend.closeSession(session.getSessionId()));
        if (inputSource != null) {
            session.registerCleanup(() -> inputSource.stop(playerId));
        }

        session.markActive();
        totalOpened.incrementAndGet();

        if (fireBukkitEvents) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                Bukkit.getPluginManager().callEvent(new UiSessionOpenedEvent(player, session));
            }
        }

        renderSessionFrame(session);
        return session;
    }

    public void close(UUID playerId, CloseReason reason) {
        if (playerId == null) {
            return;
        }
        ManagedUiSession session = sessions.remove(playerId);
        if (session == null) {
            return;
        }
        if (fireBukkitEvents) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                Bukkit.getPluginManager().callEvent(new UiSessionCloseEvent(player, session, reason));
            }
        }
        session.close();
        totalClosed.incrementAndGet();
    }

    public void closeAll(CloseReason reason) {
        for (UUID playerId : sessions.keySet().toArray(UUID[]::new)) {
            close(playerId, reason);
        }
    }

    public Optional<ManagedUiSession> getSession(UUID playerId) {
        return Optional.ofNullable(sessions.get(playerId));
    }

    public boolean isSessionActive(UUID playerId) {
        ManagedUiSession session = sessions.get(playerId);
        return session != null && session.getState() == SessionState.ACTIVE;
    }

    public Collection<ManagedUiSession> activeSessions() {
        return Collections.unmodifiableCollection(sessions.values());
    }

    public void updatePointer(UUID playerId, PointerState pointer) {
        if (playerId != null && pointer != null) {
            pointers.put(playerId, pointer);
            ManagedUiSession session = sessions.get(playerId);
            if (session != null) {
                session.markDirty();
            }
        }
    }

    public PointerState getPointer(UUID playerId) {
        return pointers.getOrDefault(playerId, PointerState.center(1920f, 1080f, System.nanoTime()));
    }

    public void tickAll() {
        for (ManagedUiSession session : sessions.values()) {
            if (session.getState() != SessionState.ACTIVE) {
                continue;
            }
            if (inputSource != null) {
                inputSource.poll(session.getPlayerId());
            }
            if (session.consumeDirty()) {
                renderSessionFrame(session);
            }
        }
    }

    public void renderSessionFrame(ManagedUiSession session) {
        UiPage page = session.getDocument().page(session.getActivePageId()).orElse(null);
        if (page == null) {
            return;
        }
        LayoutTree layout = layoutEngine.compute(page, page.width(), page.height());
        session.setLastLayout(layout);

        RenderScene scene = SceneCompiler.compile(session.getSessionId(), page, layout);
        RenderScene previous = lastScenes.put(session.getPlayerId(), scene);
        SceneDiff diff = SceneDiffEngine.diff(previous, scene);
        PointerState pointer = getPointer(session.getPlayerId());

        rendererBackend.render(session, scene, diff, pointer);
    }

    public long getTotalOpened() {
        return totalOpened.get();
    }

    public long getTotalClosed() {
        return totalClosed.get();
    }

    private void teardownSession(UUID playerId) {
        sessions.remove(playerId);
        lastScenes.remove(playerId);
        pointers.remove(playerId);
    }

    private boolean handlePageChange(ManagedUiSession session, String previousPageId, String nextPageId) {
        if (!fireBukkitEvents) {
            return true;
        }
        Player player = Bukkit.getPlayer(session.getPlayerId());
        if (player == null) {
            return true;
        }
        UiSessionPageChangeEvent event = new UiSessionPageChangeEvent(player, session, previousPageId, nextPageId);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }
}
