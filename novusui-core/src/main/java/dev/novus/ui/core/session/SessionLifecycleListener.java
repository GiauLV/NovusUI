package dev.novus.ui.core.session;

import dev.novus.ui.api.event.CloseReason;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Objects;

/**
 * Ensures idempotent session teardown on quit, death, world change, and cross-world teleport.
 */
public final class SessionLifecycleListener implements Listener {

    private final SessionManager sessionManager;

    public SessionLifecycleListener(SessionManager sessionManager) {
        this.sessionManager = Objects.requireNonNull(sessionManager, "sessionManager");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        sessionManager.close(event.getPlayer().getUniqueId(), CloseReason.PLAYER_QUIT);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        sessionManager.close(player.getUniqueId(), CloseReason.PLAYER_DEATH);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        sessionManager.close(event.getPlayer().getUniqueId(), CloseReason.WORLD_CHANGE);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo() == null || event.getFrom().getWorld() == null) {
            return;
        }
        if (!event.getFrom().getWorld().equals(event.getTo().getWorld())
                || event.getFrom().distanceSquared(event.getTo()) > 256.0) {
            sessionManager.close(event.getPlayer().getUniqueId(), CloseReason.TELEPORT);
        }
    }
}
