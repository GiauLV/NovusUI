package dev.novus.ui.assets;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class AssetsPipelineTest {

    @Test
    void importerValidatesPngAndNormalizesLogicalIds(@TempDir Path tempDir) throws IOException {
        Path importsRoot = tempDir.resolve("imports");
        Path projectDir = importsRoot.resolve("shop");
        Files.createDirectories(projectDir.resolve("assets/icons"));
        Files.write(projectDir.resolve("assets/icons/coin.png"), createPngBytes(32, 32));
        Files.writeString(projectDir.resolve("readme.txt"), "ignored");

        ExternalImageImporter importer = new ExternalImageImporter();
        ExternalImageImporter.ImportReport report = importer.scanProject(importsRoot, "shop");

        assertFalse(report.hasErrors());
        assertEquals(1, report.entries().size());
        AssetEntry entry = report.entries().getFirst();
        assertEquals("asset:shop/icons/coin", entry.logicalId());
        assertEquals(32, entry.width());
        assertEquals(32, entry.height());
        assertEquals(64, entry.sha256().length());

        AssetRegistry registry = new AssetRegistry();
        registry.registerAll(report.entries());
        assertTrue(registry.resolve("shop:icons/coin.png").isPresent());
        assertTrue(registry.resolve("asset:shop/icons/coin").isPresent());
    }

    @Test
    void validatorRejectsFakeMagicBytesAndDecompressionBombDimensions(@TempDir Path tempDir) throws IOException {
        Path fake = tempDir.resolve("fake.png");
        Files.writeString(fake, "NOT_A_PNG");
        ImageValidator validator = new ImageValidator();
        ImageValidator.AssetValidationException magicEx = assertThrows(
            ImageValidator.AssetValidationException.class,
            () -> validator.validate(fake)
        );
        assertEquals("UNSUPPORTED_FORMAT", magicEx.code());

        // Craft a minimal PNG header claiming 9000x9000 dimensions to verify header-first bomb guard
        Path bomb = tempDir.resolve("bomb.png");
        byte[] header = new byte[24];
        byte[] pngSig = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(pngSig, 0, header, 0, 8);
        header[12] = 'I'; header[13] = 'H'; header[14] = 'D'; header[15] = 'R';
        ByteBuffer.wrap(header, 16, 8).order(ByteOrder.BIG_ENDIAN).putInt(9000).putInt(9000);
        Files.write(bomb, header);

        ImageValidator.AssetValidationException dimEx = assertThrows(
            ImageValidator.AssetValidationException.class,
            () -> validator.validate(bomb)
        );
        assertEquals("DIMENSIONS_EXCEEDED", dimEx.code());
    }

    @Test
    void stagingAbortsOnCollisionAndSupportsIdempotentRollback(@TempDir Path tempDir) throws IOException {
        Path target = tempDir.resolve("target");
        Path state = tempDir.resolve("state");
        Files.createDirectories(target);

        // Pre-existing non-NovusUI file triggers collision abort
        Files.writeString(target.resolve("existing.png"), "foreign-owned");
        StagingTransactionManager txManager = new StagingTransactionManager(state);

        StagingDryRun dryRun = txManager.dryRun("shop", "standalone", target, Map.of("existing.png", new byte[] {1, 2, 3}));
        assertFalse(dryRun.canProceed());
        assertEquals(1, dryRun.collisions().size());
        assertThrows(
            StagingTransactionManager.StagingCollisionException.class,
            () -> txManager.stage("shop", "standalone", target, Map.of("existing.png", new byte[] {1, 2, 3}))
        );
        assertEquals("foreign-owned", Files.readString(target.resolve("existing.png")));

        // Clean stage of NovusUI-owned files
        byte[] v1 = "v1-data".getBytes(StandardCharsets.UTF_8);
        StagingManifest m1 = txManager.stage("shop", "standalone", target, Map.of("ui/panel.png", v1));
        assertEquals(HashUtils.sha256(v1), m1.files().getFirst().sha256());
        assertTrue(Files.isRegularFile(target.resolve("ui/panel.png")));

        // Update owned file in tx2, then rollback tx2 -> restores v1
        byte[] v2 = "v2-data".getBytes(StandardCharsets.UTF_8);
        StagingManifest m2 = txManager.stage("shop", "standalone", target, Map.of("ui/panel.png", v2, "ui/extra.png", v2));
        assertArrayEquals(v2, Files.readAllBytes(target.resolve("ui/panel.png")));

        StagingTransactionManager.RollbackResult rb1 = txManager.rollback(m2.transactionId());
        assertFalse(rb1.alreadyRolledBack());
        assertEquals(1, rb1.restoredFiles());
        assertEquals(1, rb1.deletedFiles());
        assertArrayEquals(v1, Files.readAllBytes(target.resolve("ui/panel.png")));
        assertFalse(Files.exists(target.resolve("ui/extra.png")));

        // Second rollback is idempotent
        StagingTransactionManager.RollbackResult rb2 = txManager.rollback(m2.transactionId());
        assertTrue(rb2.alreadyRolledBack());
    }

    private static byte[] createPngBytes(int w, int h) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }
}
