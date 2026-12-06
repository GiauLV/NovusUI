package dev.novus.ui.api.event;

import dev.novus.ui.api.UiSession;
import dev.novus.ui.document.UiDocument;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

import java.util.Objects;

/**
 * Fired before a {@link UiSession} transitions to {@code ACTIVE}. Cancelling prevents the UI from opening.
 */
public final class UiSessionOpenEvent extends NovusUISessionEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UiDocument document;
    private boolean cancelled;

    public UiSessionOpenEvent(Player player, UiSession session, UiDocument document) {
        super(player, session);
        this.document = Objects.requireNonNull(document, "document");
    }

    public UiDocument getDocument() {
        return document;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
