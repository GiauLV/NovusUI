package dev.novus.ui.core;

import dev.novus.ui.api.NovusUI;
import dev.novus.ui.api.UiAction;
import dev.novus.ui.api.UiContext;
import dev.novus.ui.api.UiSession;
import dev.novus.ui.api.event.CloseReason;
import dev.novus.ui.api.event.UiComponentInteractEvent;
import dev.novus.ui.core.session.ManagedUiSession;
import dev.novus.ui.core.session.SessionManager;
import dev.novus.ui.document.UiComponent;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.document.UiPage;
import dev.novus.ui.input.HitResult;
import dev.novus.ui.input.HitTester;
import dev.novus.ui.input.PointerState;
import dev.novus.ui.layout.LayoutTree;
import dev.novus.ui.render.RendererBackend;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central {@link NovusUI} runtime coordinating documents, actions, sessions, input hits, and rendering.
 */
public final class NovusUIRuntime implements NovusUI {

    private final SessionManager sessionManager;
    private final RendererBackend rendererBackend;
    private final HitTester hitTester;
    private final boolean fireBukkitEvents;
    private final Map<String, UiDocument> documents = new ConcurrentHashMap<>();
    private final Map<String, UiAction> actions = new ConcurrentHashMap<>();

    public NovusUIRuntime(
            SessionManager sessionManager,
            RendererBackend rendererBackend,
            HitTester hitTester,
            boolean fireBukkitEvents
    ) {
        this.sessionManager = Objects.requireNonNull(sessionManager, "sessionManager");
        this.rendererBackend = Objects.requireNonNull(rendererBackend, "rendererBackend");
        this.hitTester = Objects.requireNonNull(hitTester, "hitTester");
        this.fireBukkitEvents = fireBukkitEvents;

        registerBuiltInActions();
        registerDocument(DefaultUiDocuments.createWelcomeDocument());
    }

    private void registerBuiltInActions() {
        registerAction("close", ctx -> close(ctx.getPlayerId(), CloseReason.USER_REQUEST));
    }

    @Override
    public UiSession open(Player player, UiDocument document) {
        Objects.requireNonNull(player, "player");
        return open(player.getUniqueId(), document);
    }

    public ManagedUiSession open(UUID playerId, UiDocument document) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(document, "document");
        documents.putIfAbsent(document.id(), document);
        return sessionManager.open(playerId, document);
    }

    @Override
    public UiSession open(Player player, String pageId) {
        Objects.requireNonNull(player, "player");
        return open(player.getUniqueId(), pageId);
    }

    public ManagedUiSession open(UUID playerId, String documentOrPageId) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(documentOrPageId, "documentOrPageId");

        UiDocument exactDoc = documents.get(documentOrPageId);
        if (exactDoc != null) {
            return sessionManager.open(playerId, exactDoc);
        }
        for (UiDocument doc : documents.values()) {
            if (doc.page(documentOrPageId).isPresent()) {
                ManagedUiSession session = sessionManager.open(playerId, doc);
                session.navigate(documentOrPageId);
                return session;
            }
        }
        throw new IllegalArgumentException("Unknown NovusUI document or page: " + documentOrPageId);
    }

    @Override
    public void close(Player player) {
        if (player != null) {
            close(player.getUniqueId(), CloseReason.PLUGIN_API);
        }
    }

    public void close(UUID playerId, CloseReason reason) {
        sessionManager.close(playerId, reason);
    }

    @Override
    public Optional<UiSession> getSession(UUID playerId) {
        return sessionManager.getSession(playerId).map(s -> s);
    }

    @Override
    public boolean isSessionActive(UUID playerId) {
        return sessionManager.isSessionActive(playerId);
    }

    @Override
    public String getRendererName() {
        return rendererBackend.id();
    }

    @Override
    public void registerDocument(UiDocument document) {
        Objects.requireNonNull(document, "document");
        documents.put(document.id(), document);
        for (ManagedUiSession session : sessionManager.activeSessions()) {
            if (document.id().equals(session.getDocument().id())) {
                session.updateDocument(document);
                sessionManager.renderSessionFrame(session);
            }
        }
    }

    @Override
    public Optional<UiDocument> getDocument(String documentId) {
        return Optional.ofNullable(documents.get(documentId));
    }

    public Collection<UiDocument> getDocuments() {
        return Collections.unmodifiableCollection(documents.values());
    }

    @Override
    public void registerAction(String actionId, UiAction action) {
        actions.put(Objects.requireNonNull(actionId, "actionId"), Objects.requireNonNull(action, "action"));
    }

    @Override
    public void unregisterAction(String actionId) {
        if (actionId != null) {
            actions.remove(actionId);
        }
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    /**
     * Dispatches a primary click at the current pointer position for the given player.
     */
    public Optional<HitResult> handleClick(UUID playerId) {
        ManagedUiSession session = sessionManager.getSession(playerId).orElse(null);
        if (session == null) {
            return Optional.empty();
        }
        LayoutTree layout = session.getLastLayout();
        if (layout == null) {
            return Optional.empty();
        }
        PointerState pointer = sessionManager.getPointer(playerId);
        Optional<HitResult> hitOpt = hitTester.hitTest(layout, pointer.virtualX(), pointer.virtualY());
        if (hitOpt.isEmpty()) {
            return Optional.empty();
        }
        HitResult hit = hitOpt.get();
        UiPage page = session.getDocument().page(session.getActivePageId()).orElse(null);
        if (page == null) {
            return hitOpt;
        }
        UiComponent component = findComponent(page.root(), hit.componentId());
        if (component == null) {
            return hitOpt;
        }

        for (String actionId : component.actions()) {
            if (fireBukkitEvents) {
                Player player = Bukkit.getPlayer(playerId);
                if (player != null) {
                    UiComponentInteractEvent event = new UiComponentInteractEvent(
                            player, session, page.id(), component.id(), actionId
                    );
                    Bukkit.getPluginManager().callEvent(event);
                    if (event.isCancelled()) {
                        continue;
                    }
                }
            }
            executeAction(session, page.id(), component.id(), actionId);
        }
        return hitOpt;
    }

    public void executeAction(ManagedUiSession session, String pageId, String componentId, String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return;
        }
        if (actionId.startsWith("page:")) {
            String targetPage = actionId.substring("page:".length());
            session.navigate(targetPage);
            return;
        }
        UiAction action = actions.get(actionId);
        if (action != null) {
            action.execute(new RuntimeUiContext(session, pageId, componentId));
        }
    }

    private static UiComponent findComponent(UiComponent node, String id) {
        if (node == null) {
            return null;
        }
        if (id.equals(node.id())) {
            return node;
        }
        for (UiComponent child : node.children()) {
            UiComponent found = findComponent(child, id);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private record RuntimeUiContext(
            ManagedUiSession session,
            String pageId,
            String componentId
    ) implements UiContext {

        @Override
        public UiSession getSession() {
            return session;
        }

        @Override
        public UUID getPlayerId() {
            return session.getPlayerId();
        }

        @Override
        public UiDocument getDocument() {
            return session.getDocument();
        }

        @Override
        public String getPageId() {
            return pageId;
        }

        @Override
        public String getComponentId() {
            return componentId;
        }

        @Override
        public void setState(String key, Object value) {
            session.setStateValue(key, value);
        }

        @Override
        public <T> Optional<T> getState(String key, Class<T> type) {
            return session.getStateValue(key, type);
        }
    }
}
