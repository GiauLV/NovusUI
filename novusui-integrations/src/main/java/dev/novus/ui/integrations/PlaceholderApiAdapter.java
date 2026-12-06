package dev.novus.ui.integrations;

import java.util.Objects;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

/**
 * Soft adapter for PlaceholderAPI; safely returns raw text when PlaceholderAPI is absent.
 */
public final class PlaceholderApiAdapter {
    private PlaceholderApiAdapter() {
    }

    public static boolean isAvailable() {
        try {
            return Bukkit.getServer() != null && Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static String apply(OfflinePlayer player, String text) {
        Objects.requireNonNull(text, "text");
        if (!isAvailable() || !text.contains("%")) {
            return text;
        }
        return PlaceholderAPI.setPlaceholders(player, text);
    }
}
