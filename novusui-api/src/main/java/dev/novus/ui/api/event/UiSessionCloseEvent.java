package dev.novus.ui.api.event;

import dev.novus.ui.api.UiSession;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

import java.util.Objects;

/**
 * Fired when a {@link UiSession} is closing.
 */
public final class UiSessionCloseEvent extends NovusUISessionEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final CloseReason reason;

    public UiSessionCloseEvent(Player player, UiSession session, CloseReason reason) {
        super(player, session);
        this.reason = Objects.requireNonNull(reason, "reason");
    }

    public CloseReason getReason() {
        return reason;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
