package dev.novus.ui.assets;

import java.nio.file.Path;

/**
 * Validated external image asset registered under a logical {@code asset:} identifier.
 */
public record AssetEntry(
    String logicalId,
    String project,
    String relativePath,
    Path sourcePath,
    AssetFormat format,
    int width,
    int height,
    int frameCount,
    long byteSize,
    String sha256
) {
}
