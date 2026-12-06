package dev.novus.ui.assets;

import java.nio.file.Path;
import java.util.List;

/**
 * Dry-run preview of a staging transaction before any target files are modified.
 */
public record StagingDryRun(
    String project,
    String providerId,
    Path targetRoot,
    List<PlannedFile> plannedFiles,
    List<Collision> collisions,
    List<String> warnings,
    long totalBytes
) {
    public enum Action {
        CREATE,
        UPDATE_OWNED
    }

    public record PlannedFile(
        String relativePath,
        Action action,
        long byteSize,
        String sha256
    ) {
    }

    public record Collision(
        String relativePath,
        String reason
    ) {
    }

    public boolean canProceed() {
        return collisions.isEmpty();
    }
}
