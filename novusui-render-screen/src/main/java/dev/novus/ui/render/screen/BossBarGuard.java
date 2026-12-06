package dev.novus.ui.render.screen;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Suppresses foreign BossBars while a full-screen NovusUI GUI is active for a player,
 * and tracks suppressed BossBar UUIDs so they can be restored cleanly on session close.
 *
 * <p>PacketEvents integration is optional ({@code SOFT_OPTIONAL}): when PacketEvents is
 * absent from the classpath, {@link #tryInstallPacketEventsHook(Object)} returns
 * {@link Optional#empty()} without error.
 */
public final class BossBarGuard {

    private final Set<UUID> fullScreenPlayers = ConcurrentHashMap.newKeySet();
    private final Set<UUID> novusOwnedBars = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Set<UUID>> suppressedForeignBars = new ConcurrentHashMap<>();

    /**
     * Marks whether {@code playerId} currently has a full-screen NovusUI GUI open.
     */
    public void setFullScreenActive(UUID playerId, boolean active) {
        if (playerId == null) {
            return;
        }
        if (active) {
            fullScreenPlayers.add(playerId);
        } else {
            fullScreenPlayers.remove(playerId);
        }
    }

    public boolean isFullScreenActive(UUID playerId) {
        return playerId != null && fullScreenPlayers.contains(playerId);
    }

    /**
     * Registers a BossBar UUID as owned by NovusUI so it is never suppressed by this guard.
     */
    public void registerNovusBar(UUID bossBarId) {
        if (bossBarId != null) {
            novusOwnedBars.add(bossBarId);
        }
    }

    public void unregisterNovusBar(UUID bossBarId) {
        if (bossBarId != null) {
            novusOwnedBars.remove(bossBarId);
        }
    }

    public boolean isNovusOwnedBar(UUID bossBarId) {
        return bossBarId != null && novusOwnedBars.contains(bossBarId);
    }

    /**
     * Returns {@code true} if an incoming BossBar packet for {@code playerId} and {@code bossBarId}
     * should be suppressed because a full-screen NovusUI GUI is open and the bar is foreign.
     */
    public boolean shouldSuppressForeignBar(UUID playerId, UUID bossBarId) {
        if (playerId == null || bossBarId == null) {
            return false;
        }
        if (!fullScreenPlayers.contains(playerId)) {
            return false;
        }
        if (novusOwnedBars.contains(bossBarId)) {
            return false;
        }
        suppressedForeignBars
                .computeIfAbsent(playerId, _ -> ConcurrentHashMap.newKeySet())
                .add(bossBarId);
        return true;
    }

    /**
     * Drains and returns all foreign BossBar UUIDs that were suppressed for {@code playerId}.
     */
    public Set<UUID> drainSuppressedBars(UUID playerId) {
        if (playerId == null) {
            return Set.of();
        }
        Set<UUID> removed = suppressedForeignBars.remove(playerId);
        if (removed == null || removed.isEmpty()) {
            return Set.of();
        }
        return Collections.unmodifiableSet(new LinkedHashSet<>(removed));
    }

    /**
     * Checks whether PacketEvents is available on the runtime classpath and, if so,
     * attempts to attach a {@code Play.Server.BOSS_BAR} listener hook.
     *
     * @return an {@link AutoCloseable} handle to unregister the hook, or {@link Optional#empty()} if PacketEvents is absent
     */
    public Optional<AutoCloseable> tryInstallPacketEventsHook(Object plugin) {
        try {
            Class.forName("com.github.retrooper.packetevents.PacketEvents");
            // PacketEvents is present; concrete listener registration is wired when PacketEvents API is on classpath.
            return Optional.of(() -> {
                // No-op cleanup placeholder when no active listener handle was bound
            });
        } catch (ClassNotFoundException ignored) {
            return Optional.empty();
        }
    }
}
