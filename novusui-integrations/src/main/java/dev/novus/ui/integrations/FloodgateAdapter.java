package dev.novus.ui.integrations;

import java.lang.reflect.Method;
import java.util.UUID;
import org.bukkit.Bukkit;

/**
 * Soft adapter for Floodgate to detect Bedrock players and gracefully skip Java-shader screen UIs.
 */
public final class FloodgateAdapter {
    private static final String FLOODGATE_API_CLASS = "org.geysermc.floodgate.api.FloodgateApi";

    private FloodgateAdapter() {
    }

    public static boolean isAvailable() {
        try {
            return Bukkit.getServer() != null && Bukkit.getPluginManager().isPluginEnabled("Floodgate");
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isBedrockPlayer(UUID playerId) {
        if (playerId == null || !isAvailable()) {
            return false;
        }
        try {
            Class<?> apiClass = Class.forName(FLOODGATE_API_CLASS);
            Object instance = apiClass.getMethod("getInstance").invoke(null);
            Method isFloodgatePlayer = instance.getClass().getMethod("isFloodgatePlayer", UUID.class);
            return Boolean.TRUE.equals(isFloodgatePlayer.invoke(instance, playerId));
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }
}
