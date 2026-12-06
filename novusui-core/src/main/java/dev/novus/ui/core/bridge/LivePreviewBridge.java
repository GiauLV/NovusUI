package dev.novus.ui.core.bridge;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.novus.ui.api.UiBuilder;
import dev.novus.ui.core.NovusUIRuntime;
import dev.novus.ui.document.ComponentType;
import dev.novus.ui.document.UiComponent;
import dev.novus.ui.document.UiDocument;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Token-authenticated HTTP bridge allowing the standalone Web Visual Editor
 * ({@code novusui-editor}) to push live {@link UiDocument} v1 previews into the server.
 */
public final class LivePreviewBridge {

    private static final Gson GSON = new Gson();
    private static final int MAX_BODY_BYTES = 512 * 1024;

    private final String host;
    private final int port;
    private final String token;
    private final NovusUIRuntime runtime;
    private final Consumer<Runnable> mainThreadExecutor;

    private HttpServer server;
    private ExecutorService executor;

    public LivePreviewBridge(
            String host,
            int port,
            String token,
            NovusUIRuntime runtime,
            Consumer<Runnable> mainThreadExecutor
    ) {
        this.host = Objects.requireNonNull(host, "host");
        this.port = port;
        this.token = token == null ? "" : token;
        this.runtime = Objects.requireNonNull(runtime, "runtime");
        this.mainThreadExecutor = Objects.requireNonNull(mainThreadExecutor, "mainThreadExecutor");
    }

    public synchronized void start() throws IOException {
        if (token.isBlank()) {
            throw new IllegalStateException("LivePreviewBridge cannot start with an empty auth token.");
        }
        if (server != null) {
            return;
        }
        server = HttpServer.create(new InetSocketAddress(host, port), 0);
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(executor);
        server.createContext("/api/v1/health", this::handleHealth);
        server.createContext("/api/v1/preview", this::handlePreview);
        server.start();
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    public int getPort() {
        return server != null ? server.getAddress().getPort() : port;
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }
        if (!isAuthorized(exchange)) {
            sendText(exchange, 401, "Unauthorized");
            return;
        }
        sendText(exchange, 200, "{\"status\":\"ok\"}");
    }

    private void handlePreview(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }
        if (!isAuthorized(exchange)) {
            sendText(exchange, 401, "Unauthorized");
            return;
        }
        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            sendText(exchange, 413, "Payload Too Large");
            return;
        }
        String json = new String(body, StandardCharsets.UTF_8);
        UiDocument parsed;
        try {
            parsed = parseDocumentV1(json);
        } catch (RuntimeException ex) {
            sendText(exchange, 400, "Invalid UiDocument v1 JSON: " + ex.getMessage());
            return;
        }

        mainThreadExecutor.accept(() -> runtime.registerDocument(parsed));
        sendText(exchange, 200, parsed.id());
    }

    private boolean isAuthorized(HttpExchange exchange) {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            return false;
        }
        String provided = auth.substring("Bearer ".length()).trim();
        return MessageDigest.isEqual(
                provided.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
    }

    private static void sendText(HttpExchange exchange, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    public static UiDocument parseDocumentV1(String json) {
        JsonObject obj = GSON.fromJson(json, JsonObject.class);
        if (obj == null || !obj.has("id") || !obj.has("pages")) {
            throw new IllegalArgumentException("Missing id or pages");
        }
        int schemaVersion = obj.has("schemaVersion") ? obj.get("schemaVersion").getAsInt() : 1;
        UiBuilder.DocumentBuilder docBuilder = UiBuilder.document(obj.get("id").getAsString())
                .schemaVersion(schemaVersion);

        if (obj.has("themeTokens") && obj.get("themeTokens").isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : obj.getAsJsonObject("themeTokens").entrySet()) {
                docBuilder.themeToken(entry.getKey(), entry.getValue().getAsString());
            }
        }
        for (JsonElement pageEl : obj.getAsJsonArray("pages")) {
            JsonObject pObj = pageEl.getAsJsonObject();
            UiBuilder.PageBuilder pb = UiBuilder.page(pObj.get("id").getAsString())
                    .title(pObj.has("title") ? pObj.get("title").getAsString() : pObj.get("id").getAsString())
                    .size(
                            pObj.has("width") ? pObj.get("width").getAsFloat() : 1920f,
                            pObj.has("height") ? pObj.get("height").getAsFloat() : 1080f
                    );
            if (pObj.has("root") && pObj.get("root").isJsonObject()) {
                pb.root(parseComponent(pObj.getAsJsonObject("root")));
            }
            docBuilder.page(pb.build());
        }
        return docBuilder.build();
    }

    private static UiComponent parseComponent(JsonObject cObj) {
        String id = cObj.get("id").getAsString();
        ComponentType type = ComponentType.valueOf(cObj.get("type").getAsString());
        UiBuilder.ComponentBuilder cb = UiBuilder.component(id, type);
        if (cObj.has("layout") && cObj.get("layout").isJsonObject()) {
            cObj.getAsJsonObject("layout").entrySet()
                    .forEach(e -> cb.layout(e.getKey(), GSON.fromJson(e.getValue(), Object.class)));
        }
        if (cObj.has("style") && cObj.get("style").isJsonObject()) {
            cObj.getAsJsonObject("style").entrySet()
                    .forEach(e -> cb.style(e.getKey(), GSON.fromJson(e.getValue(), Object.class)));
        }
        if (cObj.has("properties") && cObj.get("properties").isJsonObject()) {
            cObj.getAsJsonObject("properties").entrySet()
                    .forEach(e -> cb.prop(e.getKey(), GSON.fromJson(e.getValue(), Object.class)));
        }
        if (cObj.has("actions") && cObj.get("actions").isJsonArray()) {
            List<String> acts = new ArrayList<>();
            cObj.getAsJsonArray("actions").forEach(a -> acts.add(a.getAsString()));
            cb.actions(acts);
        }
        if (cObj.has("children") && cObj.get("children").isJsonArray()) {
            for (JsonElement child : cObj.getAsJsonArray("children")) {
                cb.child(parseComponent(child.getAsJsonObject()));
            }
        }
        return cb.build();
    }
}
