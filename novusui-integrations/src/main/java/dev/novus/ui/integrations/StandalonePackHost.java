package dev.novus.ui.integrations;

import com.sun.net.httpserver.HttpServer;
import dev.novus.ui.assets.AssetEntry;
import dev.novus.ui.assets.HashUtils;
import dev.novus.ui.assets.StagingDryRun;
import dev.novus.ui.assets.StagingManifest;
import dev.novus.ui.assets.StagingTransactionManager;
import dev.novus.ui.pack.DeterministicZipBuilder;
import dev.novus.ui.pack.NovusPackBuilder;
import dev.novus.ui.pack.ResourcePackProviderAdapter;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;

/**
 * Standalone resource pack publisher &amp; built-in HTTP server.
 * <p>
 * Automatically refuses to serve when an external authoritative pack provider (ItemsAdder, Nexo,
 * or CraftEngine) is active, enforcing the single-authoritative-pack rule.
 */
public final class StandalonePackHost implements ResourcePackProviderAdapter, AutoCloseable {
    public static final String ID = "standalone";

    private final Path publishDir;
    private final StagingTransactionManager txManager;
    private final boolean externalProviderActive;
    private HttpServer server;
    private int boundPort = -1;

    public StandalonePackHost(Path publishDir, StagingTransactionManager txManager, boolean externalProviderActive) {
        this.publishDir = Objects.requireNonNull(publishDir, "publishDir").toAbsolutePath().normalize();
        this.txManager = Objects.requireNonNull(txManager, "txManager");
        this.externalProviderActive = externalProviderActive;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        return !externalProviderActive;
    }

    public Path publishedZipPath() {
        return publishDir.resolve("novusui-pack.zip");
    }

    public synchronized void startHttpServer(String bindHost, int port) throws IOException {
        if (externalProviderActive) {
            throw new IllegalStateException("Cannot start StandalonePackHost while an external pack provider is active");
        }
        if (server != null) {
            return;
        }
        HttpServer http = HttpServer.create(new InetSocketAddress(bindHost, port), 0);
        http.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        http.createContext("/pack.zip", exchange -> {
            Path zip = publishedZipPath();
            if (!Files.isRegularFile(zip)) {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }
            byte[] bytes = Files.readAllBytes(zip);
            exchange.getResponseHeaders().set("Content-Type", "application/zip");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        http.createContext("/pack.sha1", exchange -> {
            Path zip = publishedZipPath();
            if (!Files.isRegularFile(zip)) {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }
            byte[] sha1 = HashUtils.sha1(zip).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, sha1.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(sha1);
            }
        });
        http.start();
        this.server = http;
        this.boundPort = http.getAddress().getPort();
    }

    public synchronized int boundPort() {
        return boundPort;
    }

    @Override
    public synchronized void close() {
        if (server != null) {
            server.stop(0);
            server = null;
            boundPort = -1;
        }
    }

    @Override
    public StagingDryRun dryRun(String project, Collection<AssetEntry> assets, Map<String, byte[]> extraFiles)
        throws IOException {
        Map<String, byte[]> packFiles = NovusPackBuilder.assembleFiles("NovusUI Standalone Pack", true, assets, extraFiles);
        byte[] zipBytes = DeterministicZipBuilder.buildBytes(packFiles);
        return txManager.dryRun(project, ID, publishDir, Map.of("novusui-pack.zip", zipBytes));
    }

    @Override
    public StageOutcome stage(String project, Collection<AssetEntry> assets, Map<String, byte[]> extraFiles)
        throws IOException {
        Map<String, byte[]> packFiles = NovusPackBuilder.assembleFiles("NovusUI Standalone Pack", true, assets, extraFiles);
        byte[] zipBytes = DeterministicZipBuilder.buildBytes(packFiles);
        StagingManifest manifest = txManager.stage(project, ID, publishDir, Map.of("novusui-pack.zip", zipBytes));
        String sha1 = HashUtils.sha1(zipBytes);
        String instruction = "Published standalone pack at " + publishedZipPath() + " (SHA-1: " + sha1 + ").";
        return new StageOutcome(ID, manifest, instruction, List.of());
    }

    @Override
    public StagingTransactionManager.RollbackResult rollback(String transactionId) throws IOException {
        return txManager.rollback(transactionId);
    }

    @Override
    public List<DoctorFinding> doctor() {
        if (externalProviderActive) {
            return List.of(new DoctorFinding(
                DoctorFinding.Severity.INFO,
                "STANDALONE_DISABLED_EXTERNAL_ACTIVE",
                "StandalonePackHost is disabled because an external resource pack provider is active."
            ));
        }
        return List.of(new DoctorFinding(
            DoctorFinding.Severity.INFO,
            "STANDALONE_READY",
            "StandalonePackHost ready (publishDir=" + publishDir + ", boundPort=" + boundPort + ")."
        ));
    }
}
