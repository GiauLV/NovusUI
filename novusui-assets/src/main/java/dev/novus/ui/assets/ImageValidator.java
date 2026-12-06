package dev.novus.ui.assets;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Objects;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * Validates PNG and GIF files using magic bytes, bounded dimensions, decompression-bomb guards,
 * and bounded GIF frame counts before full image decoding.
 */
public final class ImageValidator {
    private static final byte[] PNG_MAGIC = new byte[] {
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private final AssetValidationConfig config;

    public ImageValidator() {
        this(AssetValidationConfig.DEFAULT);
    }

    public ImageValidator(AssetValidationConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public ValidatedImage validate(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        if (!Files.isRegularFile(file)) {
            throw new AssetValidationException("NOT_A_FILE", "Path is not a regular file: " + file);
        }

        long byteSize = Files.size(file);
        if (byteSize == 0) {
            throw new AssetValidationException("EMPTY_FILE", "Image file is empty: " + file.getFileName());
        }
        if (byteSize > config.maxFileBytes()) {
            throw new AssetValidationException(
                "FILE_TOO_LARGE",
                "Image exceeds maxFileBytes (" + byteSize + " > " + config.maxFileBytes() + "): " + file.getFileName()
            );
        }

        byte[] header = new byte[24];
        int read;
        try (InputStream in = Files.newInputStream(file)) {
            read = in.readNBytes(header, 0, header.length);
        }

        AssetFormat format = detectFormat(header, read);
        int width;
        int height;
        int frames = 1;

        if (format == AssetFormat.PNG) {
            if (read < 24 || header[12] != 'I' || header[13] != 'H' || header[14] != 'D' || header[15] != 'R') {
                throw new AssetValidationException("INVALID_PNG_IHDR", "Missing PNG IHDR chunk: " + file.getFileName());
            }
            ByteBuffer bb = ByteBuffer.wrap(header, 16, 8).order(ByteOrder.BIG_ENDIAN);
            width = bb.getInt();
            height = bb.getInt();
            validateDimensions(width, height, file);
        } else {
            if (read < 10) {
                throw new AssetValidationException("INVALID_GIF_HEADER", "Truncated GIF header: " + file.getFileName());
            }
            ByteBuffer bb = ByteBuffer.wrap(header, 6, 4).order(ByteOrder.LITTLE_ENDIAN);
            width = Short.toUnsignedInt(bb.getShort());
            height = Short.toUnsignedInt(bb.getShort());
            validateDimensions(width, height, file);
            frames = countGifFramesBounded(file);
        }

        String sha256 = HashUtils.sha256(file);
        return new ValidatedImage(format, width, height, frames, byteSize, sha256);
    }

    private AssetFormat detectFormat(byte[] header, int read) {
        if (read >= 8 && matchesPrefix(header, PNG_MAGIC)) {
            return AssetFormat.PNG;
        }
        if (read >= 6
            && header[0] == 'G' && header[1] == 'I' && header[2] == 'F'
            && header[3] == '8' && (header[4] == '7' || header[4] == '9') && header[5] == 'a') {
            return AssetFormat.GIF;
        }
        throw new AssetValidationException("UNSUPPORTED_FORMAT", "Unsupported or invalid image magic bytes (expected PNG or GIF)");
    }

    private void validateDimensions(int width, int height, Path file) {
        if (width <= 0 || height <= 0) {
            throw new AssetValidationException("INVALID_DIMENSIONS", "Non-positive dimensions " + width + "x" + height + " in " + file.getFileName());
        }
        if (width > config.maxWidth() || height > config.maxHeight()) {
            throw new AssetValidationException(
                "DIMENSIONS_EXCEEDED",
                "Dimensions " + width + "x" + height + " exceed limit " + config.maxWidth() + "x" + config.maxHeight()
            );
        }
        long pixels = (long) width * (long) height;
        if (pixels > config.maxPixels()) {
            throw new AssetValidationException(
                "PIXEL_BUDGET_EXCEEDED",
                "Pixel count " + pixels + " exceeds decompression-bomb limit " + config.maxPixels()
            );
        }
    }

    private int countGifFramesBounded(Path file) throws IOException {
        try (ImageInputStream iis = ImageIO.createImageInputStream(file.toFile())) {
            if (iis == null) {
                throw new AssetValidationException("GIF_READ_ERROR", "Unable to open GIF stream: " + file.getFileName());
            }
            Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
            if (!readers.hasNext()) {
                return 1;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, false, false);
                int count = reader.getNumImages(true);
                if (count <= 0) {
                    throw new AssetValidationException("EMPTY_GIF", "GIF contains zero frames: " + file.getFileName());
                }
                if (count > config.maxGifFrames()) {
                    throw new AssetValidationException(
                        "GIF_FRAMES_EXCEEDED",
                        "GIF frame count " + count + " exceeds maxGifFrames (" + config.maxGifFrames() + ")"
                    );
                }
                return count;
            } finally {
                reader.dispose();
            }
        }
    }

    private static boolean matchesPrefix(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) return false;
        }
        return true;
    }

    public record ValidatedImage(
        AssetFormat format,
        int width,
        int height,
        int frameCount,
        long byteSize,
        String sha256
    ) {
    }

    public static final class AssetValidationException extends RuntimeException {
        private final String code;

        public AssetValidationException(String code, String message) {
            super(message);
            this.code = code;
        }

        public String code() {
            return code;
        }
    }
}
