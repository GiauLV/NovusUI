package dev.novus.ui.integrations;

import dev.novus.ui.assets.AssetEntry;
import dev.novus.ui.assets.StagingDryRun;
import dev.novus.ui.assets.StagingManifest;
import dev.novus.ui.assets.StagingTransactionManager;
import dev.novus.ui.pack.NovusPackBuilder;
import dev.novus.ui.pack.ResourcePackProviderAdapter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.bukkit.Bukkit;

/**
 * Resource pack adapter targeting {@code ItemsAdder 5.0.0-beta-8}.
 * <p>
 * Stages files strictly into {@code plugins/ItemsAdder/contents/novusui/} and NEVER invokes {@code /iazip}
 * automatically. Detects {@code text_effects} / {@code _iainternal} shader collisions in both
 * {@link #dryRun} and {@link #doctor()}.
 */
public final class ItemsAdderPackAdapter implements ResourcePackProviderAdapter {
    public static final String ID = "itemsadder";
    public static final String TARGET_VERSION = "5.0.0-beta-8";

    private final Path pluginsDir;
    private final StagingTransactionManager txManager;

    public ItemsAdderPackAdapter(Path pluginsDir, StagingTransactionManager txManager) {
        this.pluginsDir = Objects.requireNonNull(pluginsDir, "pluginsDir").toAbsolutePath().normalize();
        this.txManager = Objects.requireNonNull(txManager, "txManager");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        if (Files.isDirectory(pluginsDir.resolve("ItemsAdder"))) {
            return true;
        }
        try {
            return Bukkit.getServer() != null && Bukkit.getPluginManager().isPluginEnabled("ItemsAdder");
        } catch (Throwable ignored) {
            return false;
        }
    }

    public Path contentsNovusUiDir() {
        return pluginsDir.resolve("ItemsAdder").resolve("contents").resolve("novusui");
    }

    @Override
    public StagingDryRun dryRun(String project, Collection<AssetEntry> assets, Map<String, byte[]> extraFiles)
        throws IOException {
        Map<String, byte[]> files = buildItemsAdderContentFiles(assets, extraFiles);
        StagingDryRun base = txManager.dryRun(project, ID, contentsNovusUiDir(), files);

        List<String> warnings = new ArrayList<>(base.warnings());
        for (DoctorFinding finding : detectTextEffectsCollisions()) {
            if (finding.severity() != DoctorFinding.Severity.INFO) {
                warnings.add("[" + finding.code() + "] " + finding.message());
            }
        }
        return new StagingDryRun(
            base.project(),
            base.providerId(),
            base.targetRoot(),
            base.plannedFiles(),
            base.collisions(),
            List.copyOf(warnings),
            base.totalBytes()
        );
    }

    @Override
    public StageOutcome stage(String project, Collection<AssetEntry> assets, Map<String, byte[]> extraFiles)
        throws IOException {
        Map<String, byte[]> files = buildItemsAdderContentFiles(assets, extraFiles);
        StagingManifest manifest = txManager.stage(project, ID, contentsNovusUiDir(), files);
        List<DoctorFinding> findings = detectTextEffectsCollisions();
        String instruction = "Staged " + manifest.files().size()
            + " file(s) into plugins/ItemsAdder/contents/novusui/ (tx=" + manifest.transactionId()
            + "). Run /iazip manually to rebuild and dispatch the ItemsAdder pack.";
        return new StageOutcome(ID, manifest, instruction, findings);
    }

    @Override
    public StagingTransactionManager.RollbackResult rollback(String transactionId) throws IOException {
        return txManager.rollback(transactionId);
    }

    @Override
    public List<DoctorFinding> doctor() {
        List<DoctorFinding> findings = new ArrayList<>();
        if (!isAvailable()) {
            findings.add(new DoctorFinding(
                DoctorFinding.Severity.INFO,
                "IA_NOT_PRESENT",
                "ItemsAdder directory/plugin not detected; adapter inactive."
            ));
            return List.copyOf(findings);
        }
        findings.add(new DoctorFinding(
            DoctorFinding.Severity.INFO,
            "IA_TARGET_VERSION",
            "ItemsAdder adapter targets " + TARGET_VERSION + " (contents/novusui/ isolated staging, manual /iazip)."
        ));
        findings.addAll(detectTextEffectsCollisions());
        return List.copyOf(findings);
    }

    /**
     * Checks for ItemsAdder {@code text_effects} / {@code _iainternal} shader collisions that conflict
     * with NovusUI's {@code minecraft/shaders/core/text.*} overrides.
     */
    public List<DoctorFinding> detectTextEffectsCollisions() {
        List<DoctorFinding> findings = new ArrayList<>();
        Path iaRoot = pluginsDir.resolve("ItemsAdder");
        if (!Files.isDirectory(iaRoot)) {
            return findings;
        }

        Path internalTextFsh = iaRoot.resolve("contents/_iainternal/resourcepack/assets/minecraft/shaders/core/text.fsh");
        Path internalTextVsh = iaRoot.resolve("contents/_iainternal/resourcepack/assets/minecraft/shaders/core/text.vsh");
        Path internalTextEffects = iaRoot.resolve("contents/_iainternal/resourcepack/assets/minecraft/shaders/include/text_effects.glsl");

        if (Files.exists(internalTextFsh) || Files.exists(internalTextVsh) || Files.exists(internalTextEffects)) {
            findings.add(new DoctorFinding(
                DoctorFinding.Severity.WARNING,
                "IA_TEXT_EFFECTS_SHADER_COLLISION",
                "Detected ItemsAdder _iainternal text/text_effects shader files. Disable ItemsAdder text_effects or merge shader overrides before running /iazip."
            ));
        }

        Path iaConfig = iaRoot.resolve("config.yml");
        if (Files.isRegularFile(iaConfig)) {
            try {
                String yaml = Files.readString(iaConfig, StandardCharsets.UTF_8);
                if (yaml.contains("text_effects") && yaml.matches("(?s).*text_effects\\s*:\\s*\\n?\\s*enabled\\s*:\\s*true.*")) {
                    findings.add(new DoctorFinding(
                        DoctorFinding.Severity.WARNING,
                        "IA_TEXT_EFFECTS_ENABLED",
                        "ItemsAdder config.yml has text_effects.enabled: true, which can override NovusUI core/text shaders."
                    ));
                }
            } catch (IOException ignored) {
            }
        }
        return findings;
    }

    private Map<String, byte[]> buildItemsAdderContentFiles(Collection<AssetEntry> assets, Map<String, byte[]> extraFiles)
        throws IOException {
        Map<String, byte[]> packFiles = NovusPackBuilder.assembleFiles("NovusUI ItemsAdder Assets", true, assets, extraFiles);
        Map<String, byte[]> iaFiles = new LinkedHashMap<>();

        for (Map.Entry<String, byte[]> entry : packFiles.entrySet()) {
            String path = entry.getKey();
            if ("pack.mcmeta".equals(path)) {
                continue; // ItemsAdder owns root pack.mcmeta
            }
            iaFiles.put("resourcepack/" + path, entry.getValue());
        }

        iaFiles.put("configs/novusui_font_images.yml", buildFontImagesYaml(assets).getBytes(StandardCharsets.UTF_8));
        return iaFiles;
    }

    private static String buildFontImagesYaml(Collection<AssetEntry> assets) {
        StringBuilder sb = new StringBuilder();
        sb.append("info:\n");
        sb.append("  namespace: novusui\n");
        sb.append("font_images:\n");
        if (assets != null) {
            for (AssetEntry entry : assets) {
                String key = entry.logicalId().replace("asset:", "").replace('/', '_').replace('.', '_');
                sb.append("  ").append(key).append(":\n");
                sb.append("    permission: novusui.ui\n");
                sb.append("    path: imports/").append(entry.project()).append('/').append(entry.relativePath()).append('\n');
                sb.append("    scale_ratio: ").append(Math.min(entry.height(), 256)).append('\n');
                sb.append("    y_position: 0\n");
            }
        }
        return sb.toString();
    }
}
