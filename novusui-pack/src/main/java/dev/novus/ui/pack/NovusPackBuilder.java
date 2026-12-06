package dev.novus.ui.pack;

import dev.novus.ui.assets.AssetEntry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Assembles the complete NovusUI resource pack file map (multi-overlay {@code pack.mcmeta},
 * built-in sprites/font, versioned shader overlays, and imported project assets) and builds
 * a deterministic ZIP archive.
 */
public final class NovusPackBuilder {
    private NovusPackBuilder() {
    }

    public static Map<String, byte[]> assembleFiles(
        String description,
        boolean includeExperimental26_3,
        Collection<AssetEntry> importedAssets,
        Map<String, byte[]> overlayFiles
    ) throws IOException {
        Objects.requireNonNull(description, "description");
        Map<String, byte[]> files = new LinkedHashMap<>();

        files.put("pack.mcmeta", PackMcmetaGenerator.generateBytes(description, includeExperimental26_3));
        files.putAll(BuiltinPackAssets.generateAll());

        if (overlayFiles != null) {
            files.putAll(overlayFiles);
        }

        if (importedAssets != null) {
            for (AssetEntry entry : importedAssets) {
                String rel = entry.relativePath();
                String packPath = rel.startsWith("assets/")
                    ? rel
                    : "assets/novusui/textures/imports/" + entry.project() + "/" + rel;
                files.put(packPath, Files.readAllBytes(entry.sourcePath()));
            }
        }

        return files;
    }

    public static DeterministicZipBuilder.ZipBuildResult buildZip(
        String description,
        boolean includeExperimental26_3,
        Collection<AssetEntry> importedAssets,
        Map<String, byte[]> overlayFiles,
        Path outputZip
    ) throws IOException {
        Map<String, byte[]> files = assembleFiles(description, includeExperimental26_3, importedAssets, overlayFiles);
        return DeterministicZipBuilder.build(files, outputZip);
    }
}
