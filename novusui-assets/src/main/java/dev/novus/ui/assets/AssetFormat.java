package dev.novus.ui.assets;

/**
 * Supported external image formats for NovusUI asset imports.
 */
public enum AssetFormat {
    PNG("image/png", "png"),
    GIF("image/gif", "gif");

    private final String mimeType;
    private final String extension;

    AssetFormat(String mimeType, String extension) {
        this.mimeType = mimeType;
        this.extension = extension;
    }

    public String mimeType() {
        return mimeType;
    }

    public String extension() {
        return extension;
    }
}
