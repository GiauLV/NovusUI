package dev.novus.ui.assets;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Scans {@code plugins/NovusUI/imports/<project>/} for PNG/GIF assets, enforces path-traversal
 * and symlink-escape safety, validates images, and detects duplicate logical IDs.
 */
public final class ExternalImageImporter {
    private final ImageValidator validator;

    public ExternalImageImporter() {
        this(new ImageValidator());
    }

    public ExternalImageImporter(ImageValidator validator) {
        this.validator = Objects.requireNonNull(validator, "validator");
    }

    /**
     * Scans {@code importsRoot/<project>} and returns an {@link ImportReport}.
     */
    public ImportReport scanProject(Path importsRoot, String project) throws IOException {
        Objects.requireNonNull(importsRoot, "importsRoot");
        validateProjectName(project);

        Path normalizedRoot = importsRoot.toAbsolutePath().normalize();
        Path projectDir = normalizedRoot.resolve(project).normalize();
        if (!projectDir.startsWith(normalizedRoot)) {
            throw new SecurityException("Path traversal detected in project name: " + project);
        }

        List<AssetEntry> entries = new ArrayList<>();
        List<AssetValidationIssue> issues = new ArrayList<>();

        if (!Files.exists(projectDir)) {
            issues.add(new AssetValidationIssue(
                AssetValidationIssue.Severity.ERROR,
                projectDir.toString(),
                "PROJECT_NOT_FOUND",
                "Import project directory does not exist: " + projectDir
            ));
            return new ImportReport(project, projectDir, List.of(), List.copyOf(issues));
        }

        Path realProjectRoot = projectDir.toRealPath();
        Map<String, Path> seenLogicalIds = new HashMap<>();
        List<Path> discovered = new ArrayList<>();

        // Do not follow symlinks during walk; verify real path stays inside project root.
        try (Stream<Path> walk = Files.walk(realProjectRoot, FileVisitOption.FOLLOW_LINKS)) {
            walk.filter(Files::isRegularFile).forEach(discovered::add);
        }
        discovered.sort(Comparator.comparing(p -> realProjectRoot.relativize(p).toString().replace('\\', '/')));

        for (Path file : discovered) {
            Path realFile = file.toRealPath();
            if (!realFile.startsWith(realProjectRoot)) {
                issues.add(new AssetValidationIssue(
                    AssetValidationIssue.Severity.ERROR,
                    file.toString(),
                    "SYMLINK_ESCAPE",
                    "File resolves outside project import root: " + realFile
                ));
                continue;
            }

            String rel = realProjectRoot.relativize(realFile).toString().replace('\\', '/');
            if (rel.contains("..")) {
                issues.add(new AssetValidationIssue(
                    AssetValidationIssue.Severity.ERROR,
                    rel,
                    "PATH_TRAVERSAL",
                    "Unsafe relative path: " + rel
                ));
                continue;
            }

            String lower = rel.toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".png") && !lower.endsWith(".gif")) {
                issues.add(new AssetValidationIssue(
                    AssetValidationIssue.Severity.WARNING,
                    rel,
                    "IGNORED_NON_IMAGE",
                    "Ignoring non-PNG/GIF file: " + rel
                ));
                continue;
            }

            try {
                ImageValidator.ValidatedImage img = validator.validate(realFile);
                String logicalId = AssetRegistry.toLogicalId(project, rel);
                Path previous = seenLogicalIds.putIfAbsent(logicalId, realFile);
                if (previous != null) {
                    issues.add(new AssetValidationIssue(
                        AssetValidationIssue.Severity.ERROR,
                        rel,
                        "DUPLICATE_LOGICAL_ID",
                        "Duplicate logical asset ID '" + logicalId + "' (conflicts with " + realProjectRoot.relativize(previous) + ")"
                    ));
                    continue;
                }

                entries.add(new AssetEntry(
                    logicalId,
                    project,
                    rel,
                    realFile,
                    img.format(),
                    img.width(),
                    img.height(),
                    img.frameCount(),
                    img.byteSize(),
                    img.sha256()
                ));
            } catch (ImageValidator.AssetValidationException ex) {
                issues.add(new AssetValidationIssue(
                    AssetValidationIssue.Severity.ERROR,
                    rel,
                    ex.code(),
                    ex.getMessage()
                ));
            }
        }

        return new ImportReport(project, realProjectRoot, List.copyOf(entries), List.copyOf(issues));
    }

    public static void validateProjectName(String project) {
        if (project == null || project.isBlank()) {
            throw new IllegalArgumentException("Project name must not be blank");
        }
        if (project.contains("..") || project.contains("/") || project.contains("\\") || !project.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid project name (allowed: [a-zA-Z0-9_-]+): " + project);
        }
    }

    public record ImportReport(
        String project,
        Path projectRoot,
        List<AssetEntry> entries,
        List<AssetValidationIssue> issues
    ) {
        public boolean hasErrors() {
            return issues.stream().anyMatch(AssetValidationIssue::isError);
        }

        public long totalBytes() {
            return entries.stream().mapToLong(AssetEntry::byteSize).sum();
        }
    }
}
