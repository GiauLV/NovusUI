package dev.novus.ui.integrations;

import dev.novus.ui.assets.AssetEntry;
import dev.novus.ui.assets.StagingDryRun;
import dev.novus.ui.assets.StagingManifest;
import dev.novus.ui.assets.StagingTransactionManager;
import dev.novus.ui.pack.DeterministicZipBuilder;
import dev.novus.ui.pack.NovusPackBuilder;
import dev.novus.ui.pack.ResourcePackProviderAdapter;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.bukkit.Bukkit;

/**
 * Resource pack adapter for {@code CraftEngine 26.11}.
 * <p>
 * Stages a deterministic {@code novusui.zip} and registers it via
 * {@code AsyncResourcePackCacheEvent#registerExternalResourcePack(Path)} using reflection so
 * {@code CraftEngine} remains an optional runtime dependency. Also exposes {@code CraftEngineImages}
 * lookup without importing shaded CraftEngine Adventure types.
 */
public final class CraftEnginePackAdapter implements ResourcePackProviderAdapter {
    public static final String ID = "craftengine";
    public static final String TARGET_VERSION = "26.11";

    private static final String EVENT_CLASS = "net.momirecraft.craftengine.bukkit.api.event.AsyncResourcePackCacheEvent";
    private static final String IMAGES_CLASS = "net.momirecraft.craftengine.core.font.CraftEngineImages";

    private final Path pluginsDir;
    private final StagingTransactionManager txManager;

    public CraftEnginePackAdapter(Path pluginsDir, StagingTransactionManager txManager) {
        this.pluginsDir = Objects.requireNonNull(pluginsDir, "pluginsDir").toAbsolutePath().normalize();
        this.txManager = Objects.requireNonNull(txManager, "txManager");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        if (Files.isDirectory(pluginsDir.resolve("CraftEngine"))) {
            return true;
        }
        try {
            return Bukkit.getServer() != null && Bukkit.getPluginManager().isPluginEnabled("CraftEngine");
        } catch (Throwable ignored) {
            return false;
        }
    }

    public Path stagedZipDir() {
        return pluginsDir.resolve("NovusUI").resolve("staged").resolve("craftengine");
    }

    public Path stagedZipPath() {
        return stagedZipDir().resolve("novusui.zip");
    }

    /**
     * Invokes {@code AsyncResourcePackCacheEvent.registerExternalResourcePack(Path)} via reflection
     * when CraftEngine fires its async pack cache event.
     */
    public boolean registerWithCacheEvent(Object asyncResourcePackCacheEvent) {
        if (asyncResourcePackCacheEvent == null) {
            return false;
        }
        Path zip = stagedZipPath();
        if (!Files.isRegularFile(zip)) {
            return false;
        }
        try {
            Method registerMethod = asyncResourcePackCacheEvent.getClass()
                .getMethod("registerExternalResourcePack", Path.class);
            registerMethod.invoke(asyncResourcePackCacheEvent, zip);
            return true;
        } catch (ReflectiveOperationException ex) {
            return false;
        }
    }

    /**
     * Looks up a CraftEngine image key via {@code CraftEngineImages} reflection without leaking
     * CraftEngine's shaded Adventure types.
     */
    public Optional<String> resolveCraftEngineImageRaw(String namespacedId) {
        if (namespacedId == null || namespacedId.isBlank()) {
            return Optional.empty();
        }
        try {
            Class<?> imagesClass = Class.forName(IMAGES_CLASS);
            Method byId = imagesClass.getMethod("byId", String.class);
            Object result = byId.invoke(null, namespacedId);
            return result != null ? Optional.of(result.toString()) : Optional.empty();
        } catch (ReflectiveOperationException ex) {
            return Optional.empty();
        }
    }

    @Override
    public StagingDryRun dryRun(String project, Collection<AssetEntry> assets, Map<String, byte[]> extraFiles)
        throws IOException {
        Map<String, byte[]> packFiles = NovusPackBuilder.assembleFiles("NovusUI CraftEngine Pack", true, assets, extraFiles);
        byte[] zipBytes = DeterministicZipBuilder.buildBytes(packFiles);
        return txManager.dryRun(project, ID, stagedZipDir(), Map.of("novusui.zip", zipBytes));
    }

    @Override
    public StageOutcome stage(String project, Collection<AssetEntry> assets, Map<String, byte[]> extraFiles)
        throws IOException {
        Map<String, byte[]> packFiles = NovusPackBuilder.assembleFiles("NovusUI CraftEngine Pack", true, assets, extraFiles);
        byte[] zipBytes = DeterministicZipBuilder.buildBytes(packFiles);
        StagingManifest manifest = txManager.stage(project, ID, stagedZipDir(), Map.of("novusui.zip", zipBytes));
        String instruction = "Staged CraftEngine external pack at " + stagedZipPath()
            + " (tx=" + manifest.transactionId() + "). Run /ce reload all to trigger AsyncResourcePackCacheEvent.";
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
            findings.add(new DoctorFinding(DoctorFinding.Severity.INFO, "CE_NOT_PRESENT", "CraftEngine not detected; adapter inactive."));
            return List.copyOf(findings);
        }
        boolean hasEventClass = isClassPresent(EVENT_CLASS);
        findings.add(new DoctorFinding(
            hasEventClass ? DoctorFinding.Severity.INFO : DoctorFinding.Severity.WARNING,
            hasEventClass ? "CE_EVENT_READY" : "CE_EVENT_CLASS_MISSING",
            hasEventClass
                ? "CraftEngine " + TARGET_VERSION + " AsyncResourcePackCacheEvent detected."
                : "CraftEngine folder found but AsyncResourcePackCacheEvent class not loaded on classpath."
        ));
        return List.copyOf(findings);
    }

    private static boolean isClassPresent(String fqcn) {
        try {
            Class.forName(fqcn, false, CraftEnginePackAdapter.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
