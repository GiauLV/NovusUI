package dev.novus.ui.api.event;

import dev.novus.ui.api.UiSession;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

import java.util.Objects;

/**
 * Fired when a player interacts with a UI component (e.g. click/activate).
 */
public final class UiComponentInteractEvent extends NovusUISessionEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String pageId;
    private final String componentId;
    private final String actionId;
    private boolean cancelled;

    public UiComponentInteractEvent(
            Player player,
            UiSession session,
            String pageId,
            String componentId,
            String actionId
    ) {
        super(player, session);
        this.pageId = Objects.requireNonNull(pageId, "pageId");
        this.componentId = Objects.requireNonNull(componentId, "componentId");
        this.actionId = actionId;
    }

    public String getPageId() {
        return pageId;
    }

    public String getComponentId() {
        return componentId;
    }

    public String getActionId() {
        return actionId;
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
