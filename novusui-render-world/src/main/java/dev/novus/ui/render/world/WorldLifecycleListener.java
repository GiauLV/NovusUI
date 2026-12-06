package dev.novus.ui.render.world;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.UUID;

/**
 * Paper integration helpers for {@link WorldRendererBackend}:
 * <ul>
 *     <li>Live {@link ViewerPoseProvider} reading eye location/yaw/pitch from online players.</li>
 *     <li>Idempotent entity teardown on quit, world change, world unload, and plugin disable.</li>
 * </ul>
 */
public final class WorldLifecycleListener implements Listener, ViewerPoseProvider {

    private final Plugin plugin;
    private final WorldRendererBackend backend;

    public WorldLifecycleListener(Plugin plugin, WorldRendererBackend backend) {
        this.plugin = plugin;
        this.backend = backend;
    }

    @Override
    public Optional<ViewerPose> getPose(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null || !player.isOnline()) {
            return Optional.empty();
        }
        Location eye = player.getEyeLocation();
        return Optional.of(new ViewerPose(
                player.getWorld().getUID(),
                new Vec3(eye.getX(), eye.getY(), eye.getZ()),
                eye.getYaw(),
                eye.getPitch()
        ));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        backend.onPlayerQuit(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        backend.onPlayerChangedWorld(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldUnload(WorldUnloadEvent event) {
        backend.onWorldUnload(event.getWorld().getUID());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPluginDisable(PluginDisableEvent event) {
        if (event.getPlugin().equals(plugin)) {
            backend.shutdown();
        }
    }
}
