package dev.novus.ui.assets;

/**
 * Bounded validation limits for external image imports to prevent decompression bombs and oversized packs.
 */
public record AssetValidationConfig(
    long maxFileBytes,
    int maxWidth,
    int maxHeight,
    long maxPixels,
    int maxGifFrames
) {
    public static final AssetValidationConfig DEFAULT = new AssetValidationConfig(
        2L * 1024L * 1024L, // 2 MiB
        2048,
        2048,
        2048L * 2048L,
        120
    );

    public AssetValidationConfig {
        if (maxFileBytes <= 0) throw new IllegalArgumentException("maxFileBytes must be > 0");
        if (maxWidth <= 0 || maxHeight <= 0) throw new IllegalArgumentException("dimensions must be > 0");
        if (maxPixels <= 0) throw new IllegalArgumentException("maxPixels must be > 0");
        if (maxGifFrames <= 0) throw new IllegalArgumentException("maxGifFrames must be > 0");
    }
}
