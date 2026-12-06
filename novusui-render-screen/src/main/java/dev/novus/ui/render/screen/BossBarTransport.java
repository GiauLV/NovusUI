package dev.novus.ui.render.screen;

import net.kyori.adventure.bossbar.BossBar;

import java.util.UUID;

/**
 * Abstraction for dispatching Adventure {@link BossBar} show/hide operations to a player.
 * Allows deterministic unit testing without a live Paper server.
 */
public interface BossBarTransport {

    void showBossBar(UUID playerId, BossBar bar);

    void hideBossBar(UUID playerId, BossBar bar);
}
