package dev.novus.ui.core.session;

import dev.novus.ui.api.SessionState;
import dev.novus.ui.api.UiSession;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.layout.LayoutTree;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe, UUID-isolated {@link UiSession} implementation with idempotent lifecycle transitions.
 */
public final class ManagedUiSession implements UiSession {

    private final UUID sessionId;
    private final UUID playerId;
    private final AtomicReference<SessionState> state = new AtomicReference<>(SessionState.CLOSED);
    private final AtomicReference<UiDocument> document;
    private final AtomicReference<String> activePageId;
    private final Map<String, Object> sessionData = new ConcurrentHashMap<>();
    private final SessionCleanupRegistry cleanupRegistry = new SessionCleanupRegistry();
    private final AtomicBoolean dirty = new AtomicBoolean(true);
    private volatile LayoutTree lastLayout;
    private final Runnable closeCallback;
    private final PageChangeHook pageChangeHook;

    @FunctionalInterface
    public interface PageChangeHook {
        boolean onPageChanging(ManagedUiSession session, String previousPageId, String nextPageId);
    }

    public ManagedUiSession(
            UUID playerId,
            UiDocument document,
            String initialPageId,
            Runnable closeCallback,
            PageChangeHook pageChangeHook
    ) {
        this.sessionId = UUID.randomUUID();
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.document = new AtomicReference<>(Objects.requireNonNull(document, "document"));
        this.activePageId = new AtomicReference<>(initialPageId);
        this.closeCallback = closeCallback != null ? closeCallback : () -> {};
        this.pageChangeHook = pageChangeHook;
    }

    @Override
    public UUID getSessionId() {
        return sessionId;
    }

    @Override
    public UUID getPlayerId() {
        return playerId;
    }

    @Override
    public SessionState getState() {
        return state.get();
    }

    @Override
    public UiDocument getDocument() {
        return document.get();
    }

    public void updateDocument(UiDocument newDocument) {
        this.document.set(Objects.requireNonNull(newDocument, "newDocument"));
        if (newDocument.page(activePageId.get()).isEmpty() && !newDocument.pages().isEmpty()) {
            this.activePageId.set(newDocument.pages().getFirst().id());
        }
        markDirty();
    }

    @Override
    public String getActivePageId() {
        return activePageId.get();
    }

    @Override
    public synchronized void navigate(String pageId) {
        Objects.requireNonNull(pageId, "pageId");
        SessionState current = state.get();
        if (current != SessionState.ACTIVE && current != SessionState.OPENING) {
            return;
        }
        UiDocument doc = document.get();
        if (doc.page(pageId).isEmpty()) {
            throw new IllegalArgumentException("Page not found in document '" + doc.id() + "': " + pageId);
        }
        String previous = activePageId.get();
        if (Objects.equals(previous, pageId)) {
            return;
        }
        if (pageChangeHook != null && !pageChangeHook.onPageChanging(this, previous, pageId)) {
            return;
        }
        activePageId.set(pageId);
        markDirty();
    }

    public synchronized boolean beginOpening() {
        return state.compareAndSet(SessionState.CLOSED, SessionState.OPENING);
    }

    public synchronized boolean markActive() {
        boolean transitioned = state.compareAndSet(SessionState.OPENING, SessionState.ACTIVE);
        if (transitioned) {
            markDirty();
        }
        return transitioned;
    }

    @Override
    public synchronized void suspend() {
        state.compareAndSet(SessionState.ACTIVE, SessionState.SUSPENDED);
    }

    @Override
    public synchronized void resume() {
        if (state.compareAndSet(SessionState.SUSPENDED, SessionState.ACTIVE)) {
            markDirty();
        }
    }

    @Override
    public synchronized void close() {
        SessionState current = state.get();
        if (current == SessionState.CLOSED || current == SessionState.CLOSING) {
            return;
        }
        state.set(SessionState.CLOSING);
        try {
            cleanupRegistry.runAll();
            closeCallback.run();
        } finally {
            state.set(SessionState.CLOSED);
        }
    }

    public void registerCleanup(Runnable action) {
        cleanupRegistry.register(action);
    }

    public void setStateValue(String key, Object value) {
        if (value == null) {
            sessionData.remove(key);
        } else {
            sessionData.put(key, value);
        }
        markDirty();
    }

    public <T> Optional<T> getStateValue(String key, Class<T> type) {
        Object raw = sessionData.get(key);
        if (type.isInstance(raw)) {
            return Optional.of(type.cast(raw));
        }
        return Optional.empty();
    }

    public void markDirty() {
        dirty.set(true);
    }

    public boolean consumeDirty() {
        return dirty.getAndSet(false);
    }

    public LayoutTree getLastLayout() {
        return lastLayout;
    }

    public void setLastLayout(LayoutTree lastLayout) {
        this.lastLayout = lastLayout;
    }
}
