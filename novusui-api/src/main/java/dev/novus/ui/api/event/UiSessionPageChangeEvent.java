package dev.novus.ui.api.event;

import dev.novus.ui.api.UiSession;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

import java.util.Objects;

/**
 * Fired before a {@link UiSession} navigates to a different page.
 */
public final class UiSessionPageChangeEvent extends NovusUISessionEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String previousPageId;
    private final String nextPageId;
    private boolean cancelled;

    public UiSessionPageChangeEvent(Player player, UiSession session, String previousPageId, String nextPageId) {
        super(player, session);
        this.previousPageId = previousPageId;
        this.nextPageId = Objects.requireNonNull(nextPageId, "nextPageId");
    }

    public String getPreviousPageId() {
        return previousPageId;
    }

    public String getNextPageId() {
        return nextPageId;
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
