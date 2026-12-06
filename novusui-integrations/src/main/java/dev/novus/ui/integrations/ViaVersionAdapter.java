package dev.novus.ui.integrations;

import java.lang.reflect.Method;
import java.util.OptionalInt;
import java.util.UUID;
import org.bukkit.Bukkit;

/**
 * Soft adapter for ViaVersion protocol detection.
 * <p>
 * Callers must invoke {@link #getPlayerProtocolVersion(UUID)} on or after {@code PlayerJoinEvent}
 * to avoid ViaVersion's early-login race condition.
 */
public final class ViaVersionAdapter {
    private static final String VIA_CLASS = "com.viaversion.viaversion.api.Via";

    private ViaVersionAdapter() {
    }

    public static boolean isAvailable() {
        try {
            return Bukkit.getServer() != null && Bukkit.getPluginManager().isPluginEnabled("ViaVersion");
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static OptionalInt getPlayerProtocolVersion(UUID playerId) {
        if (playerId == null || !isAvailable()) {
            return OptionalInt.empty();
        }
        try {
            Class<?> viaClass = Class.forName(VIA_CLASS);
            Object api = viaClass.getMethod("getAPI").invoke(null);
            Method getPlayerVersion = api.getClass().getMethod("getPlayerVersion", UUID.class);
            int version = (Integer) getPlayerVersion.invoke(api, playerId);
            return version > 0 ? OptionalInt.of(version) : OptionalInt.empty();
        } catch (ReflectiveOperationException ignored) {
            return OptionalInt.empty();
        }
    }
}
