package dev.novus.ui.pack;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Generates original clean-room NovusUI resource pack assets:
 * <ul>
 *   <li>{@code BossBar.Color.WHITE} transparent bar sprites ({@code white_background.png}, {@code white_progress.png})</li>
 *   <li>Original geometric UI &amp; cursor sprites</li>
 *   <li>Bundled SIL OFL 1.1 geometric bitmap font with {@code LICENSE}</li>
 * </ul>
 */
public final class BuiltinPackAssets {
    public static final String PATH_BOSSBAR_WHITE_BG = "assets/minecraft/textures/gui/sprites/boss_bar/white_background.png";
    public static final String PATH_BOSSBAR_WHITE_PROGRESS = "assets/minecraft/textures/gui/sprites/boss_bar/white_progress.png";
    public static final String PATH_CURSOR_DEFAULT = "assets/novusui/textures/gui/cursor_default.png";
    public static final String PATH_CURSOR_HOVER = "assets/novusui/textures/gui/cursor_hover.png";
    public static final String PATH_PANEL_BORDER = "assets/novusui/textures/gui/panel_border.png";
    public static final String PATH_BUTTON_NORMAL = "assets/novusui/textures/gui/button_normal.png";
    public static final String PATH_BUTTON_HOVER = "assets/novusui/textures/gui/button_hover.png";
    public static final String PATH_FONT_TEXTURE = "assets/novusui/textures/font/novus_ascii.png";
    public static final String PATH_FONT_JSON = "assets/novusui/font/novus_default.json";
    public static final String PATH_FONT_LICENSE = "assets/novusui/font/LICENSE";

    private BuiltinPackAssets() {
    }

    public static Map<String, byte[]> generateAll() throws IOException {
        Map<String, byte[]> files = new LinkedHashMap<>();

        // BossBar.Color.WHITE transparent 182x5 sprites so BossBar layer transport renders no vanilla bar.
        byte[] transparentBar = createTransparentPng(182, 5);
        files.put(PATH_BOSSBAR_WHITE_BG, transparentBar);
        files.put(PATH_BOSSBAR_WHITE_PROGRESS, transparentBar);

        // Original geometric cursor & UI sprites (16x16 ARGB).
        files.put(PATH_CURSOR_DEFAULT, createCursorPng(0xFFFFFFFF, 0xFF101820));
        files.put(PATH_CURSOR_HOVER, createCursorPng(0xFF38BDF8, 0xFF0F172A));
        files.put(PATH_PANEL_BORDER, createFramePng(0xE61E293B, 0xFF475569));
        files.put(PATH_BUTTON_NORMAL, createFramePng(0xFF2563EB, 0xFF1D4ED8));
        files.put(PATH_BUTTON_HOVER, createFramePng(0xFF3B82F6, 0xFF60A5FA));

        // Bundled SIL OFL 1.1 geometric bitmap font + LICENSE.
        files.put(PATH_FONT_TEXTURE, createFontAtlasPng());
        files.put(PATH_FONT_JSON, createFontJson().getBytes(StandardCharsets.UTF_8));
        files.put(PATH_FONT_LICENSE, createFontLicense().getBytes(StandardCharsets.UTF_8));

        return Map.copyOf(files);
    }

    private static byte[] createTransparentPng(int width, int height) throws IOException {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        return encodePng(img);
    }

    private static byte[] createCursorPng(int fillArgb, int outlineArgb) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        // Clean geometric arrow/diamond pointer
        for (int y = 0; y < 12; y++) {
            int span = Math.min(y + 1, 8);
            for (int x = 0; x < span; x++) {
                boolean isBorder = x == 0 || y == 11 || x == span - 1;
                img.setRGB(x + 1, y + 1, isBorder ? outlineArgb : fillArgb);
            }
        }
        return encodePng(img);
    }

    private static byte[] createFramePng(int fillArgb, int borderArgb) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean border = x == 0 || y == 0 || x == 15 || y == 15;
                img.setRGB(x, y, border ? borderArgb : fillArgb);
            }
        }
        return encodePng(img);
    }

    private static byte[] createFontAtlasPng() throws IOException {
        // 16x6 grid of 8x8 pixel cells (128x48) covering printable ASCII 0x20..0x7F.
        BufferedImage img = new BufferedImage(128, 48, BufferedImage.TYPE_INT_ARGB);
        for (int idx = 0; idx < 96; idx++) {
            int code = 0x20 + idx;
            if (code == 0x20) continue; // Space stays transparent
            int cellX = (idx % 16) * 8;
            int cellY = (idx / 16) * 8;
            // Deterministic 5x7 geometric glyph pattern derived from ASCII code
            for (int row = 1; row < 7; row++) {
                for (int col = 1; col < 6; col++) {
                    boolean edge = (row == 1 || row == 6 || col == 1 || col == 5);
                    boolean bit = ((code >> ((row + col) % 7)) & 1) == 1;
                    if (edge || bit) {
                        img.setRGB(cellX + col, cellY + row, 0xFFFFFFFF);
                    }
                }
            }
        }
        return encodePng(img);
    }

    private static String createFontJson() {
        return """
            {
              "providers": [
                {
                  "type": "space",
                  "advances": {
                    " ": 4,
                    "\\u200c": 0
                  }
                },
                {
                  "type": "bitmap",
                  "file": "novusui:font/novus_ascii.png",
                  "ascent": 7,
                  "height": 8,
                  "chars": [
                    " !\\"#$%&'()*+,-./",
                    "0123456789:;<=>?",
                    "@ABCDEFGHIJKLMNO",
                    "PQRSTUVWXYZ[\\\\]^_",
                    "`abcdefghijklmno",
                    "pqrstuvwxyz{|}~\\u007f"
                  ]
                }
              ]
            }
            """;
    }

    private static String createFontLicense() {
        return """
            NovusUI Geometric Pixel Font (novus_ascii.png)
            Copyright (c) 2026 NovusUI Contributors

            This font asset is licensed under the SIL Open Font License, Version 1.1.
            Full license text: https://scripts.sil.org/OFL
            """;
    }

    private static byte[] encodePng(BufferedImage img) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(1024);
        if (!ImageIO.write(img, "png", baos)) {
            throw new IOException("No PNG ImageWriter available");
        }
        return baos.toByteArray();
    }
}
