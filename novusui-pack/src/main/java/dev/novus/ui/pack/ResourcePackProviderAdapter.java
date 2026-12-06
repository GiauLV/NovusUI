package dev.novus.ui.pack;

import dev.novus.ui.assets.AssetEntry;
import dev.novus.ui.assets.StagingDryRun;
import dev.novus.ui.assets.StagingManifest;
import dev.novus.ui.assets.StagingTransactionManager;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * SPI for external or standalone resource-pack providers (ItemsAdder, Nexo, CraftEngine, Standalone).
 */
public interface ResourcePackProviderAdapter {
    String id();

    boolean isAvailable();

    StagingDryRun dryRun(String project, Collection<AssetEntry> assets, Map<String, byte[]> extraFiles) throws IOException;

    StageOutcome stage(String project, Collection<AssetEntry> assets, Map<String, byte[]> extraFiles) throws IOException;

    StagingTransactionManager.RollbackResult rollback(String transactionId) throws IOException;

    List<DoctorFinding> doctor();

    record StageOutcome(
        String providerId,
        StagingManifest manifest,
        String adminInstruction,
        List<DoctorFinding> warnings
    ) {
    }

    record DoctorFinding(
        Severity severity,
        String code,
        String message
    ) {
        public enum Severity {
            INFO,
            WARNING,
            ERROR
        }
    }
}
