package dev.novus.ui.assets;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Cryptographic hash utilities for asset manifests and deterministic pack verification.
 */
public final class HashUtils {
    private static final HexFormat HEX = HexFormat.of();

    private HashUtils() {
    }

    public static String sha256(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return digest("SHA-256", in);
        }
    }

    public static String sha256(byte[] bytes) {
        return HEX.formatHex(newDigest("SHA-256").digest(bytes));
    }

    public static String sha1(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return digest("SHA-1", in);
        }
    }

    public static String sha1(byte[] bytes) {
        return HEX.formatHex(newDigest("SHA-1").digest(bytes));
    }

    private static String digest(String algorithm, InputStream in) throws IOException {
        MessageDigest md = newDigest(algorithm);
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            md.update(buffer, 0, read);
        }
        return HEX.formatHex(md.digest());
    }

    private static MessageDigest newDigest(String algorithm) {
        try {
            return MessageDigest.getInstance(algorithm);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Missing digest algorithm: " + algorithm, e);
        }
    }
}
