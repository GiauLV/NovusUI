package dev.novus.ui.pack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates {@code pack.mcmeta} using {@code min_format}/{@code max_format} (never {@code supported_formats})
 * with versioned shader overlays for 1.21.11 (75), 26.1-26.2 (84-88), and experimental 26.3 (97).
 */
public final class PackMcmetaGenerator {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private PackMcmetaGenerator() {
    }

    public static String generateJson(String description, boolean includeExperimental26_3) {
        int maxFormat = includeExperimental26_3
            ? PackFormatSpec.FORMAT_26_3_EXPERIMENTAL
            : PackFormatSpec.FORMAT_26_2;

        Map<String, Object> pack = new LinkedHashMap<>();
        pack.put("description", description);
        pack.put("min_format", PackFormatSpec.MIN_FORMAT);
        pack.put("max_format", maxFormat);

        List<Map<String, Object>> entries = new java.util.ArrayList<>();
        entries.add(overlayEntry(PackFormatSpec.OVERLAY_1_21_11, PackFormatSpec.FORMAT_1_21_11, PackFormatSpec.FORMAT_1_21_11));
        entries.add(overlayEntry(PackFormatSpec.OVERLAY_26_1_2, PackFormatSpec.FORMAT_26_1, PackFormatSpec.FORMAT_26_2));
        if (includeExperimental26_3) {
            entries.add(overlayEntry(PackFormatSpec.OVERLAY_26_3, PackFormatSpec.FORMAT_26_3_EXPERIMENTAL, PackFormatSpec.FORMAT_26_3_EXPERIMENTAL));
        }

        Map<String, Object> overlays = new LinkedHashMap<>();
        overlays.put("entries", entries);

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("pack", pack);
        root.put("overlays", overlays);
        return GSON.toJson(root) + "\n";
    }

    public static byte[] generateBytes(String description, boolean includeExperimental26_3) {
        return generateJson(description, includeExperimental26_3).getBytes(StandardCharsets.UTF_8);
    }

    private static Map<String, Object> overlayEntry(String directory, int minFormat, int maxFormat) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("directory", directory);
        entry.put("min_format", minFormat);
        entry.put("max_format", maxFormat);
        return entry;
    }
}
