package dev.novus.ui.integrations;

import dev.novus.ui.assets.AssetEntry;
import dev.novus.ui.assets.StagingDryRun;
import dev.novus.ui.assets.StagingManifest;
import dev.novus.ui.assets.StagingTransactionManager;
import dev.novus.ui.pack.DeterministicZipBuilder;
import dev.novus.ui.pack.NovusPackBuilder;
import dev.novus.ui.pack.ResourcePackProviderAdapter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.bukkit.Bukkit;

/**
 * Resource pack adapter for Nexo, staging a deterministic external pack into
 * {@code plugins/Nexo/pack/external_packs/novusui.zip} (or folder mode).
 */
public final class NexoPackAdapter implements ResourcePackProviderAdapter {
    public static final String ID = "nexo";

    private final Path pluginsDir;
    private final StagingTransactionManager txManager;
    private final boolean zipMode;

    public NexoPackAdapter(Path pluginsDir, StagingTransactionManager txManager) {
        this(pluginsDir, txManager, true);
    }

    public NexoPackAdapter(Path pluginsDir, StagingTransactionManager txManager, boolean zipMode) {
        this.pluginsDir = Objects.requireNonNull(pluginsDir, "pluginsDir").toAbsolutePath().normalize();
        this.txManager = Objects.requireNonNull(txManager, "txManager");
        this.zipMode = zipMode;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        if (Files.isDirectory(pluginsDir.resolve("Nexo"))) {
            return true;
        }
        try {
            return Bukkit.getServer() != null && Bukkit.getPluginManager().isPluginEnabled("Nexo");
        } catch (Throwable ignored) {
            return false;
        }
    }

    public Path externalPacksDir() {
        return pluginsDir.resolve("Nexo").resolve("pack").resolve("external_packs");
    }

    private Path targetRoot() {
        return zipMode ? externalPacksDir() : externalPacksDir().resolve("NovusUI");
    }

    @Override
    public StagingDryRun dryRun(String project, Collection<AssetEntry> assets, Map<String, byte[]> extraFiles)
        throws IOException {
        Map<String, byte[]> files = prepareTargetFiles(assets, extraFiles);
        return txManager.dryRun(project, ID, targetRoot(), files);
    }

    @Override
    public StageOutcome stage(String project, Collection<AssetEntry> assets, Map<String, byte[]> extraFiles)
        throws IOException {
        Map<String, byte[]> files = prepareTargetFiles(assets, extraFiles);
        StagingManifest manifest = txManager.stage(project, ID, targetRoot(), files);
        String instruction = "Staged NovusUI external pack into " + targetRoot()
            + " (tx=" + manifest.transactionId() + "). Run /nexo reload all to merge and dispatch.";
        return new StageOutcome(ID, manifest, instruction, List.of());
    }

    @Override
    public StagingTransactionManager.RollbackResult rollback(String transactionId) throws IOException {
        return txManager.rollback(transactionId);
    }

    @Override
    public List<DoctorFinding> doctor() {
        List<DoctorFinding> findings = new ArrayList<>();
        if (!isAvailable()) {
            findings.add(new DoctorFinding(DoctorFinding.Severity.INFO, "NEXO_NOT_PRESENT", "Nexo not detected; adapter inactive."));
            return List.copyOf(findings);
        }
        findings.add(new DoctorFinding(
            DoctorFinding.Severity.INFO,
            "NEXO_EXTERNAL_PACK",
            "Nexo adapter stages into " + externalPacksDir() + " (zipMode=" + zipMode + ")."
        ));
        return List.copyOf(findings);
    }

    private Map<String, byte[]> prepareTargetFiles(Collection<AssetEntry> assets, Map<String, byte[]> extraFiles)
        throws IOException {
        Map<String, byte[]> packFiles = NovusPackBuilder.assembleFiles("NovusUI Nexo External Pack", true, assets, extraFiles);
        if (zipMode) {
            byte[] zipBytes = DeterministicZipBuilder.buildBytes(packFiles);
            return Map.of("novusui.zip", zipBytes);
        }
        return packFiles;
    }
}
