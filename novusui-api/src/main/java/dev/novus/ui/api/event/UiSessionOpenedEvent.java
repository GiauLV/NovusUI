package dev.novus.ui.api.event;

import dev.novus.ui.api.UiSession;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

/**
 * Fired after a {@link UiSession} has opened and entered the {@code ACTIVE} state.
 */
public final class UiSessionOpenedEvent extends NovusUISessionEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    public UiSessionOpenedEvent(Player player, UiSession session) {
        super(player, session);
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
