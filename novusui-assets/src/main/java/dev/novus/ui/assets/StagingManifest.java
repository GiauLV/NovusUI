package dev.novus.ui.assets;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * SHA-256 manifest recording every file staged by a NovusUI transaction for audit and rollback.
 */
public record StagingManifest(
    String transactionId,
    String project,
    String providerId,
    String createdAtIso,
    String targetRoot,
    boolean rolledBack,
    List<StagedFileEntry> files,
    List<String> removedPreviousFiles
) {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public record StagedFileEntry(
        String relativePath,
        String sha256,
        long byteSize,
        boolean existedBefore
    ) {
    }

    public Set<String> ownedRelativePaths() {
        return files.stream().map(StagedFileEntry::relativePath).collect(Collectors.toSet());
    }

    public StagingManifest markRolledBack() {
        return new StagingManifest(
            transactionId, project, providerId, createdAtIso, targetRoot, true, files, removedPreviousFiles
        );
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    public static StagingManifest fromJson(String json) {
        return GSON.fromJson(json, StagingManifest.class);
    }

    public static StagingManifest read(Path path) throws IOException {
        return fromJson(Files.readString(path, StandardCharsets.UTF_8));
    }

    public void write(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, toJson(), StandardCharsets.UTF_8);
    }
}
