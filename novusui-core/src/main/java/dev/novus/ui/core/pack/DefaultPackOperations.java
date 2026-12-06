package dev.novus.ui.core.pack;

import dev.novus.ui.assets.ExternalImageImporter;
import dev.novus.ui.assets.StagingDryRun;
import dev.novus.ui.assets.StagingTransactionManager;
import dev.novus.ui.core.command.NovusCommandDispatcher;
import dev.novus.ui.integrations.ItemsAdderPackAdapter;
import dev.novus.ui.pack.DeterministicZipBuilder;
import dev.novus.ui.pack.NovusPackBuilder;
import dev.novus.ui.pack.ResourcePackProviderAdapter;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Bridges {@link NovusCommandDispatcher} pack/import commands to {@code novusui-assets},
 * {@code novusui-pack}, and {@code novusui-integrations}.
 */
public final class DefaultPackOperations implements NovusCommandDispatcher.PackOperations {

    private final Path dataFolder;
    private final Path pluginsDir;
    private final ExternalImageImporter importer;
    private final StagingTransactionManager txManager;
    private final ItemsAdderPackAdapter itemsAdderAdapter;

    public DefaultPackOperations(Path dataFolder, Path pluginsDir) {
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder").toAbsolutePath().normalize();
        this.pluginsDir = Objects.requireNonNull(pluginsDir, "pluginsDir").toAbsolutePath().normalize();
        this.importer = new ExternalImageImporter();
        this.txManager = new StagingTransactionManager(this.dataFolder.resolve("staging-state"));
        this.itemsAdderAdapter = new ItemsAdderPackAdapter(this.pluginsDir, this.txManager);
    }

    @Override
    public String importScan(String project) {
        try {
            ExternalImageImporter.ImportReport report = importer.scanProject(dataFolder.resolve("imports"), project);
            if (report.hasErrors()) {
                return "Import scan '" + project + "' found " + report.entries().size() + " valid asset(s) and "
                        + report.issues().size() + " issue(s). First issue: " + report.issues().getFirst().message();
            }
            return "Import scan '" + project + "' OK: " + report.entries().size() + " asset(s), "
                    + report.totalBytes() + " bytes.";
        } catch (IOException | RuntimeException ex) {
            return "Import scan failed: " + ex.getMessage();
        }
    }

    @Override
    public String stageItemsAdder(String project) {
        try {
            ExternalImageImporter.ImportReport report = importer.scanProject(dataFolder.resolve("imports"), project);
            if (report.hasErrors()) {
                return "Aborted ItemsAdder staging due to import errors: " + report.issues().getFirst().message();
            }
            StagingDryRun dryRun = itemsAdderAdapter.dryRun(project, report.entries(), Map.of());
            if (!dryRun.collisions().isEmpty()) {
                return "Aborted ItemsAdder staging: " + dryRun.collisions().size()
                        + " collision(s) detected (e.g. " + dryRun.collisions().getFirst().relativePath() + ").";
            }
            ResourcePackProviderAdapter.StageOutcome outcome = itemsAdderAdapter.stage(project, report.entries(), Map.of());
            return outcome.adminInstruction();
        } catch (IOException | RuntimeException ex) {
            return "ItemsAdder staging failed: " + ex.getMessage();
        }
    }

    @Override
    public String packBuild(String project) {
        try {
            ExternalImageImporter.ImportReport report = importer.scanProject(dataFolder.resolve("imports"), project);
            Path outputZip = dataFolder.resolve("pack").resolve("novusui-pack.zip");
            DeterministicZipBuilder.ZipBuildResult result = NovusPackBuilder.buildZip(
                    "NovusUI Resource Pack",
                    false,
                    report.entries(),
                    Map.of(),
                    outputZip
            );
            return "Built deterministic pack " + outputZip.getFileName() + " (" + result.entryCount()
                    + " entries, sha1=" + result.sha1() + ")";
        } catch (IOException | RuntimeException ex) {
            return "Pack build failed: " + ex.getMessage();
        }
    }

    @Override
    public String packRollback(String transactionId) {
        try {
            StagingTransactionManager.RollbackResult result = txManager.rollback(transactionId);
            return "Rollback tx=" + result.transactionId() + ": removed " + result.deletedFiles() + " file(s).";
        } catch (IOException | RuntimeException ex) {
            return "Rollback failed: " + ex.getMessage();
        }
    }

    @Override
    public String doctorReport() {
        List<ResourcePackProviderAdapter.DoctorFinding> findings = itemsAdderAdapter.doctor();
        StringBuilder sb = new StringBuilder("NovusUI Doctor:");
        for (ResourcePackProviderAdapter.DoctorFinding f : findings) {
            sb.append(" [").append(f.severity()).append(" ").append(f.code()).append("] ").append(f.message()).append(";");
        }
        return sb.toString();
    }
}
