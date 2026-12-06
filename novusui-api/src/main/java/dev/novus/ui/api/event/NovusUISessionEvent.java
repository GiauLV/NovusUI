package dev.novus.ui.api.event;

import dev.novus.ui.api.UiSession;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;

import java.util.Objects;

/**
 * Base Bukkit event for {@link UiSession} lifecycle and interaction notifications.
 */
public abstract class NovusUISessionEvent extends Event {

    private final Player player;
    private final UiSession session;

    protected NovusUISessionEvent(Player player, UiSession session) {
        super(false);
        this.player = Objects.requireNonNull(player, "player");
        this.session = Objects.requireNonNull(session, "session");
    }

    public Player getPlayer() {
        return player;
    }

    public UiSession getSession() {
        return session;
    }
}
