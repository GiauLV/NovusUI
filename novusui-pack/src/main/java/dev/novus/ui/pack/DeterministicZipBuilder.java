package dev.novus.ui.pack;

import dev.novus.ui.assets.HashUtils;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Builds bit-for-bit deterministic resource pack ZIP archives with sorted entry paths,
 * fixed DOS-compatible timestamps, and SHA-1 / SHA-256 digests.
 */
public final class DeterministicZipBuilder {
    // Fixed UTC timestamp (2026-01-01T00:00:00Z) for reproducible ZIP headers across machines.
    private static final FileTime FIXED_TIME = FileTime.from(Instant.parse("2026-01-01T00:00:00Z"));

    private DeterministicZipBuilder() {
    }

    public static ZipBuildResult build(Map<String, byte[]> files, Path outputZip) throws IOException {
        Objects.requireNonNull(files, "files");
        Objects.requireNonNull(outputZip, "outputZip");

        byte[] zipBytes = buildBytes(files);
        Path normalized = outputZip.toAbsolutePath().normalize();
        if (normalized.getParent() != null) {
            Files.createDirectories(normalized.getParent());
        }
        Files.write(normalized, zipBytes);

        return new ZipBuildResult(
            normalized,
            zipBytes.length,
            HashUtils.sha1(zipBytes),
            HashUtils.sha256(zipBytes),
            files.size()
        );
    }

    public static byte[] buildBytes(Map<String, byte[]> files) throws IOException {
        Objects.requireNonNull(files, "files");

        TreeMap<String, byte[]> sorted = new TreeMap<>();
        for (Map.Entry<String, byte[]> entry : files.entrySet()) {
            String key = normalizeEntryPath(entry.getKey());
            sorted.put(key, Objects.requireNonNull(entry.getValue(), "null bytes for " + key));
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream(8192);
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.setLevel(Deflater.DEFAULT_COMPRESSION);
            for (Map.Entry<String, byte[]> entry : sorted.entrySet()) {
                ZipEntry ze = new ZipEntry(entry.getKey());
                ze.setLastModifiedTime(FIXED_TIME);
                zos.putNextEntry(ze);
                zos.write(entry.getValue());
                zos.closeEntry();
            }
        }
        return baos.toByteArray();
    }

    private static String normalizeEntryPath(String raw) {
        String norm = Objects.requireNonNull(raw, "raw").replace('\\', '/').trim();
        while (norm.startsWith("/")) {
            norm = norm.substring(1);
        }
        if (norm.isEmpty() || norm.contains("..") || norm.contains(":")) {
            throw new IllegalArgumentException("Unsafe ZIP entry path: " + raw);
        }
        return norm;
    }

    public record ZipBuildResult(
        Path outputZip,
        long byteSize,
        String sha1,
        String sha256,
        int entryCount
    ) {
    }
}
