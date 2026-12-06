package dev.novus.ui.tests;

import dev.novus.ui.core.DefaultUiDocuments;
import dev.novus.ui.core.NovusUIRuntime;
import dev.novus.ui.core.bridge.LivePreviewBridge;
import dev.novus.ui.core.editor.InGameSetupEditor;
import dev.novus.ui.core.session.SessionManager;
import dev.novus.ui.document.ComponentType;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.input.DefaultHitTester;
import dev.novus.ui.layout.DefaultLayoutEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SetupEditorAndBridgeTest {

    @TempDir
    Path tempDir;

    @Test
    void inGameSetupEditorCreatesModifiesAndExportsValidJson() throws Exception {
        var renderer = new SessionLifecycleIntegrationTest.RecordingRenderer();
        SessionManager manager = new SessionManager(new DefaultLayoutEngine(), renderer, null, false);
        NovusUIRuntime runtime = new NovusUIRuntime(manager, renderer, new DefaultHitTester(), false);
        InGameSetupEditor editor = new InGameSetupEditor(runtime, tempDir);

        UUID player = UUID.randomUUID();
        editor.openSetup(player, DefaultUiDocuments.WELCOME_DOC_ID);
        assertNotNull(editor.getDraft(player));
        assertTrue(runtime.isSessionActive(player));

        editor.addComponent(player, ComponentType.BUTTON);
        String addedId = editor.getDraft(player).getSelectedId();
        assertNotNull(addedId);
        editor.nudgeSelected(player, 20f, 40f, 50f, 10f);
        editor.alignCenterX(player);

        Path exported = editor.saveDraft(player);
        assertTrue(Files.exists(exported));

        String json = Files.readString(exported);
        UiDocument parsed = LivePreviewBridge.parseDocumentV1(json);
        assertEquals(DefaultUiDocuments.WELCOME_DOC_ID, parsed.id());
        assertEquals(1, parsed.schemaVersion());
        assertFalse(parsed.pages().isEmpty());
    }

    @Test
    void livePreviewBridgeRequiresBearerTokenAndUpdatesDocument() throws Exception {
        var renderer = new SessionLifecycleIntegrationTest.RecordingRenderer();
        SessionManager manager = new SessionManager(new DefaultLayoutEngine(), renderer, null, false);
        NovusUIRuntime runtime = new NovusUIRuntime(manager, renderer, new DefaultHitTester(), false);

        LivePreviewBridge bridge = new LivePreviewBridge("127.0.0.1", 0, "secret-token-123", runtime, Runnable::run);
        bridge.start();
        try {
            int port = bridge.getPort();
            HttpClient client = HttpClient.newHttpClient();
            String payload = """
                    {
                      "schemaVersion": 1,
                      "id": "bridge_doc",
                      "themeTokens": {"accent": "#38BDF8"},
                      "pages": [
                        {
                          "id": "main",
                          "title": "Live Preview",
                          "width": 1920,
                          "height": 1080,
                          "root": {
                            "id": "root",
                            "type": "PANEL",
                            "layout": {"x": 0, "y": 0, "width": 1920, "height": 1080},
                            "style": {},
                            "properties": {},
                            "actions": [],
                            "children": []
                          }
                        }
                      ]
                    }
                    """;

            HttpRequest unauthorized = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:" + port + "/api/v1/preview"))
                    .header("Authorization", "Bearer wrong-token")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            HttpResponse<String> unauthResp = client.send(unauthorized, HttpResponse.BodyHandlers.ofString());
            assertEquals(401, unauthResp.statusCode());

            HttpRequest authorized = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:" + port + "/api/v1/preview"))
                    .header("Authorization", "Bearer secret-token-123")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            HttpResponse<String> okResp = client.send(authorized, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, okResp.statusCode());
            assertEquals("bridge_doc", okResp.body());
            assertTrue(runtime.getDocument("bridge_doc").isPresent());
        } finally {
            bridge.stop();
        }
    }
}
