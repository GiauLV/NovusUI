package dev.novus.ui.render.screen;

import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;

/**
 * Paper/Adventure {@link BossBarTransport} implementation.
 */
public final class PaperBossBarTransport implements BossBarTransport {

    @Override
    public void showBossBar(UUID playerId, BossBar bar) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(bar, "bar");
        Player player = Bukkit.getPlayer(playerId);
        if (player != null && player.isOnline()) {
            player.showBossBar(bar);
        }
    }

    @Override
    public void hideBossBar(UUID playerId, BossBar bar) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(bar, "bar");
        Player player = Bukkit.getPlayer(playerId);
        if (player != null && player.isOnline()) {
            player.hideBossBar(bar);
        }
    }
}
