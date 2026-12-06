package dev.novus.ui.core;

import dev.novus.ui.api.NovusUI;
import dev.novus.ui.api.NovusUIProvider;
import dev.novus.ui.api.event.CloseReason;
import dev.novus.ui.core.bridge.LivePreviewBridge;
import dev.novus.ui.core.command.NovusCommandDispatcher;
import dev.novus.ui.core.editor.InGameSetupEditor;
import dev.novus.ui.core.pack.DefaultPackOperations;
import dev.novus.ui.core.session.SessionLifecycleListener;
import dev.novus.ui.core.session.SessionManager;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.input.DefaultHitTester;
import dev.novus.ui.layout.DefaultLayoutEngine;
import dev.novus.ui.render.RendererBackend;
import dev.novus.ui.render.screen.BossBarScreenRenderer;
import dev.novus.ui.render.world.PaperDisplayEntityGateway;
import dev.novus.ui.render.world.Vec3;
import dev.novus.ui.render.world.ViewerPoseProvider;
import dev.novus.ui.render.world.WorldRendererBackend;
import dev.novus.ui.render.world.WorldRendererConfig;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Main Paper plugin bootstrap for NovusUI.
 */
public final class NovusUIPlugin extends JavaPlugin {

    private SessionManager sessionManager;
    private NovusUIRuntime runtime;
    private InGameSetupEditor setupEditor;
    private LivePreviewBridge livePreviewBridge;
    private BukkitTask tickTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        RendererBackend renderer = createRendererBackend();
        this.sessionManager = new SessionManager(
                new DefaultLayoutEngine(),
                renderer,
                null,
                true
        );
        this.runtime = new NovusUIRuntime(sessionManager, renderer, new DefaultHitTester(), true);

        Path pagesDir = getDataFolder().toPath().resolve("pages");
        this.setupEditor = new InGameSetupEditor(runtime, pagesDir);
        loadSavedPages(pagesDir);

        NovusUIProvider.register(runtime);
        getServer().getServicesManager().register(NovusUI.class, runtime, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(new SessionLifecycleListener(sessionManager), this);

        DefaultPackOperations packOps = new DefaultPackOperations(
                getDataFolder().toPath(),
                getDataFolder().toPath().getParent()
        );
        NovusCommandDispatcher dispatcher = new NovusCommandDispatcher(
                runtime,
                setupEditor,
                packOps,
                this::reloadRuntimeConfig
        );
        PluginCommand cmd = getCommand("novusui");
        if (cmd != null) {
            cmd.setExecutor(dispatcher);
            cmd.setTabCompleter(dispatcher);
        }

        int hz = Math.max(1, Math.min(20, getConfig().getInt("update-rate-hz", 20)));
        long periodTicks = Math.max(1L, 20L / hz);
        this.tickTask = getServer().getScheduler().runTaskTimer(this, sessionManager::tickAll, periodTicks, periodTicks);

        startBridgeIfEnabled();
        getLogger().info("NovusUI enabled with renderer=" + renderer.id());
    }

    @Override
    public void onDisable() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        if (livePreviewBridge != null) {
            livePreviewBridge.stop();
            livePreviewBridge = null;
        }
        if (sessionManager != null) {
            sessionManager.closeAll(CloseReason.PLUGIN_DISABLE);
        }
        NovusUIProvider.unregister();
        getServer().getServicesManager().unregisterAll(this);
    }

    private RendererBackend createRendererBackend() {
        String mode = getConfig().getString("renderer", "screen");
        if ("world".equalsIgnoreCase(mode)) {
            WorldRendererConfig cfg = WorldRendererConfig.DEFAULT;
            ViewerPoseProvider poseProvider = playerId -> {
                Player p = Bukkit.getPlayer(playerId);
                if (p == null || !p.isOnline()) {
                    return Optional.empty();
                }
                Location eye = p.getEyeLocation();
                return Optional.of(new ViewerPoseProvider.ViewerPose(
                        p.getWorld().getUID(),
                        new Vec3(eye.getX(), eye.getY(), eye.getZ()),
                        eye.getYaw(),
                        eye.getPitch()
                ));
            };
            return new WorldRendererBackend(cfg, new PaperDisplayEntityGateway(this, cfg.viewRange()), poseProvider);
        }
        return new BossBarScreenRenderer();
    }

    private void loadSavedPages(Path pagesDir) {
        if (!Files.isDirectory(pagesDir)) {
            return;
        }
        try (Stream<Path> files = Files.list(pagesDir)) {
            files.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .forEach(p -> {
                        try {
                            String json = Files.readString(p, StandardCharsets.UTF_8);
                            UiDocument doc = LivePreviewBridge.parseDocumentV1(json);
                            runtime.registerDocument(doc);
                        } catch (Exception ex) {
                            getLogger().warning("Failed to load page " + p.getFileName() + ": " + ex.getMessage());
                        }
                    });
        } catch (IOException ex) {
            getLogger().warning("Failed to scan pages directory: " + ex.getMessage());
        }
    }

    private void startBridgeIfEnabled() {
        if (livePreviewBridge != null) {
            livePreviewBridge.stop();
            livePreviewBridge = null;
        }
        if (!getConfig().getBoolean("live-preview-bridge.enabled", false)) {
            return;
        }
        String host = getConfig().getString("live-preview-bridge.host", "127.0.0.1");
        int port = getConfig().getInt("live-preview-bridge.port", 4176);
        String token = getConfig().getString("live-preview-bridge.token", "");
        if (token.isBlank()) {
            getLogger().warning("live-preview-bridge.enabled is true, but token is empty; bridge not started.");
            return;
        }
        livePreviewBridge = new LivePreviewBridge(
                host,
                port,
                token,
                runtime,
                task -> getServer().getScheduler().runTask(this, task)
        );
        try {
            livePreviewBridge.start();
            getLogger().info("LivePreviewBridge listening on " + host + ":" + port);
        } catch (IOException ex) {
            getLogger().warning("Failed to start LivePreviewBridge: " + ex.getMessage());
        }
    }

    private void reloadRuntimeConfig() {
        reloadConfig();
        if (sessionManager != null) {
            sessionManager.closeAll(CloseReason.RELOAD);
        }
        loadSavedPages(getDataFolder().toPath().resolve("pages"));
        startBridgeIfEnabled();
    }
}
