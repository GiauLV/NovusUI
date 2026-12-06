package dev.novus.ui.assets;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Executes atomic, collision-checked, SHA-256-manifested staging transactions with idempotent rollback.
 */
public final class StagingTransactionManager {
    private final Path stateDir;

    public StagingTransactionManager(Path stateDir) {
        this.stateDir = Objects.requireNonNull(stateDir, "stateDir").toAbsolutePath().normalize();
    }

    public StagingDryRun dryRun(String project, String providerId, Path targetRoot, Map<String, byte[]> files)
        throws IOException {
        Objects.requireNonNull(project, "project");
        Objects.requireNonNull(providerId, "providerId");
        Objects.requireNonNull(targetRoot, "targetRoot");
        Objects.requireNonNull(files, "files");

        Path normalizedTarget = targetRoot.toAbsolutePath().normalize();
        Set<String> owned = loadOwnedPaths(providerId, normalizedTarget);

        List<StagingDryRun.PlannedFile> planned = new ArrayList<>();
        List<StagingDryRun.Collision> collisions = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        long totalBytes = 0;

        List<String> sortedPaths = new ArrayList<>(files.keySet());
        sortedPaths.sort(Comparator.naturalOrder());

        for (String rawRel : sortedPaths) {
            String rel = normalizeRelativePath(rawRel);
            byte[] content = Objects.requireNonNull(files.get(rawRel), "null bytes for " + rawRel);
            Path dest = normalizedTarget.resolve(rel).normalize();
            if (!dest.startsWith(normalizedTarget)) {
                collisions.add(new StagingDryRun.Collision(rel, "Path escapes targetRoot"));
                continue;
            }

            boolean exists = Files.exists(dest);
            if (exists && !owned.contains(rel)) {
                collisions.add(new StagingDryRun.Collision(
                    rel,
                    "Target file already exists and is not owned by a previous NovusUI manifest"
                ));
                continue;
            }

            StagingDryRun.Action action = exists ? StagingDryRun.Action.UPDATE_OWNED : StagingDryRun.Action.CREATE;
            planned.add(new StagingDryRun.PlannedFile(rel, action, content.length, HashUtils.sha256(content)));
            totalBytes += content.length;
        }

        return new StagingDryRun(
            project,
            providerId,
            normalizedTarget,
            List.copyOf(planned),
            List.copyOf(collisions),
            List.copyOf(warnings),
            totalBytes
        );
    }

    public StagingManifest stage(String project, String providerId, Path targetRoot, Map<String, byte[]> files)
        throws IOException {
        StagingDryRun preview = dryRun(project, providerId, targetRoot, files);
        if (!preview.canProceed()) {
            throw new StagingCollisionException(preview.collisions());
        }

        Path normalizedTarget = preview.targetRoot();
        String txId = "tx-" + Instant.now().toEpochMilli() + "-" + UUID.randomUUID().toString().substring(0, 8);
        Path tmpDir = stateDir.resolve("tmp").resolve(txId);
        Path backupDir = stateDir.resolve("backups").resolve(txId);
        Files.createDirectories(tmpDir);
        Files.createDirectories(backupDir);
        Files.createDirectories(normalizedTarget);

        Set<String> previouslyOwned = loadOwnedPaths(providerId, normalizedTarget);
        List<StagingManifest.StagedFileEntry> stagedEntries = new ArrayList<>();
        Set<String> newPaths = new HashSet<>();

        try {
            // 1. Write all new files into temp staging directory first.
            for (StagingDryRun.PlannedFile planned : preview.plannedFiles()) {
                String rel = planned.relativePath();
                newPaths.add(rel);
                byte[] bytes = files.get(rel);
                if (bytes == null) {
                    // Fallback if caller used unnormalized key
                    bytes = findBytes(files, rel);
                }
                Path tmpFile = tmpDir.resolve(rel).normalize();
                Files.createDirectories(tmpFile.getParent());
                Files.write(tmpFile, bytes);

                boolean existedBefore = Files.exists(normalizedTarget.resolve(rel));
                stagedEntries.add(new StagingManifest.StagedFileEntry(rel, planned.sha256(), bytes.length, existedBefore));
            }

            // 2. Back up any previously owned files that will be overwritten or removed.
            List<String> removedPrevious = new ArrayList<>();
            for (String prevRel : previouslyOwned) {
                Path existing = normalizedTarget.resolve(prevRel).normalize();
                if (Files.isRegularFile(existing)) {
                    Path backupFile = backupDir.resolve(prevRel).normalize();
                    Files.createDirectories(backupFile.getParent());
                    Files.copy(existing, backupFile, StandardCopyOption.REPLACE_EXISTING);
                }
                if (!newPaths.contains(prevRel)) {
                    removedPrevious.add(prevRel);
                }
            }

            // 3. Atomically move staged files from tmpDir into targetRoot.
            for (StagingManifest.StagedFileEntry entry : stagedEntries) {
                Path src = tmpDir.resolve(entry.relativePath()).normalize();
                Path dest = normalizedTarget.resolve(entry.relativePath()).normalize();
                Files.createDirectories(dest.getParent());
                Files.move(src, dest, StandardCopyOption.REPLACE_EXISTING);
            }

            // 4. Remove stale NovusUI-owned files no longer in the new set.
            for (String staleRel : removedPrevious) {
                Files.deleteIfExists(normalizedTarget.resolve(staleRel).normalize());
            }

            StagingManifest manifest = new StagingManifest(
                txId,
                project,
                providerId,
                Instant.now().toString(),
                normalizedTarget.toString(),
                false,
                List.copyOf(stagedEntries),
                List.copyOf(removedPrevious)
            );

            Path manifestsDir = stateDir.resolve("manifests");
            manifest.write(manifestsDir.resolve(txId + ".json"));
            manifest.write(manifestsDir.resolve("latest.json"));
            manifest.write(manifestsDir.resolve("latest-" + sanitizeId(providerId) + ".json"));
            return manifest;
        } finally {
            deleteRecursivelyQuietly(tmpDir);
        }
    }

    public RollbackResult rollback(String transactionId) throws IOException {
        Objects.requireNonNull(transactionId, "transactionId");
        Path manifestPath = stateDir.resolve("manifests").resolve(sanitizeId(transactionId) + ".json");
        if (!Files.isRegularFile(manifestPath)) {
            throw new IOException("Unknown staging transaction: " + transactionId);
        }

        StagingManifest manifest = StagingManifest.read(manifestPath);
        if (manifest.rolledBack()) {
            return new RollbackResult(transactionId, 0, 0, true);
        }

        Path targetRoot = Path.of(manifest.targetRoot()).toAbsolutePath().normalize();
        Path backupDir = stateDir.resolve("backups").resolve(manifest.transactionId());

        int deleted = 0;
        int restored = 0;

        for (StagingManifest.StagedFileEntry entry : manifest.files()) {
            Path target = targetRoot.resolve(entry.relativePath()).normalize();
            if (!target.startsWith(targetRoot)) {
                continue;
            }
            Path backupFile = backupDir.resolve(entry.relativePath()).normalize();
            if (entry.existedBefore() && Files.isRegularFile(backupFile)) {
                Files.createDirectories(target.getParent());
                Files.copy(backupFile, target, StandardCopyOption.REPLACE_EXISTING);
                restored++;
            } else if (Files.deleteIfExists(target)) {
                deleted++;
            }
        }

        for (String removedRel : manifest.removedPreviousFiles()) {
            Path backupFile = backupDir.resolve(removedRel).normalize();
            Path target = targetRoot.resolve(removedRel).normalize();
            if (Files.isRegularFile(backupFile) && target.startsWith(targetRoot)) {
                Files.createDirectories(target.getParent());
                Files.copy(backupFile, target, StandardCopyOption.REPLACE_EXISTING);
                restored++;
            }
        }

        StagingManifest updated = manifest.markRolledBack();
        updated.write(manifestPath);

        Path latestPath = stateDir.resolve("manifests").resolve("latest.json");
        if (Files.isRegularFile(latestPath)) {
            StagingManifest latest = StagingManifest.read(latestPath);
            if (latest.transactionId().equals(transactionId)) {
                updated.write(latestPath);
            }
        }

        Path latestProviderPath = stateDir.resolve("manifests").resolve("latest-" + sanitizeId(manifest.providerId()) + ".json");
        if (Files.isRegularFile(latestProviderPath)) {
            StagingManifest latestProv = StagingManifest.read(latestProviderPath);
            if (latestProv.transactionId().equals(transactionId)) {
                updated.write(latestProviderPath);
            }
        }

        return new RollbackResult(transactionId, deleted, restored, false);
    }

    public Optional<RollbackResult> rollbackLatest() throws IOException {
        Path latestPath = stateDir.resolve("manifests").resolve("latest.json");
        if (!Files.isRegularFile(latestPath)) {
            return Optional.empty();
        }
        StagingManifest latest = StagingManifest.read(latestPath);
        return Optional.of(rollback(latest.transactionId()));
    }

    public Optional<StagingManifest> readLatestManifest() throws IOException {
        Path latestPath = stateDir.resolve("manifests").resolve("latest.json");
        if (!Files.isRegularFile(latestPath)) {
            return Optional.empty();
        }
        return Optional.of(StagingManifest.read(latestPath));
    }

    private Set<String> loadOwnedPaths(String providerId, Path normalizedTarget) throws IOException {
        Path providerLatest = stateDir.resolve("manifests").resolve("latest-" + sanitizeId(providerId) + ".json");
        if (!Files.isRegularFile(providerLatest)) {
            return Set.of();
        }
        StagingManifest manifest = StagingManifest.read(providerLatest);
        if (manifest.rolledBack()) {
            return Set.of();
        }
        if (!Path.of(manifest.targetRoot()).toAbsolutePath().normalize().equals(normalizedTarget)) {
            return Set.of();
        }
        return manifest.ownedRelativePaths();
    }

    private static byte[] findBytes(Map<String, byte[]> files, String normalizedRel) {
        for (Map.Entry<String, byte[]> entry : files.entrySet()) {
            if (normalizeRelativePath(entry.getKey()).equals(normalizedRel)) {
                return entry.getValue();
            }
        }
        throw new IllegalStateException("Missing staged bytes for " + normalizedRel);
    }

    public static String normalizeRelativePath(String raw) {
        String norm = Objects.requireNonNull(raw, "raw").replace('\\', '/').trim();
        while (norm.startsWith("/")) {
            norm = norm.substring(1);
        }
        if (norm.isEmpty() || norm.contains("..") || norm.contains(":")) {
            throw new IllegalArgumentException("Unsafe relative path: " + raw);
        }
        return norm;
    }

    private static String sanitizeId(String id) {
        return id.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private static void deleteRecursivelyQuietly(Path dir) {
        if (!Files.exists(dir)) return;
        try (var walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    public record RollbackResult(
        String transactionId,
        int deletedFiles,
        int restoredFiles,
        boolean alreadyRolledBack
    ) {
    }

    public static final class StagingCollisionException extends IOException {
        private final List<StagingDryRun.Collision> collisions;

        public StagingCollisionException(List<StagingDryRun.Collision> collisions) {
            super("Staging aborted due to " + collisions.size() + " collision(s): " + collisions.getFirst().relativePath());
            this.collisions = List.copyOf(collisions);
        }

        public List<StagingDryRun.Collision> collisions() {
            return collisions;
        }
    }
}
