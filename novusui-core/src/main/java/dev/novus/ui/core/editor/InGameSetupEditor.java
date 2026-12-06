package dev.novus.ui.core.editor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.novus.ui.api.UiBuilder;
import dev.novus.ui.api.event.CloseReason;
import dev.novus.ui.core.DefaultUiDocuments;
import dev.novus.ui.core.NovusUIRuntime;
import dev.novus.ui.document.ComponentType;
import dev.novus.ui.document.UiComponent;
import dev.novus.ui.document.UiDocument;
import dev.novus.ui.document.UiPage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-server visual setup editor accessible via {@code /novusui setup} and {@code /novusui edit <id>}.
 * Provides a component palette, canvas, inspector, move/resize/align tools, live preview,
 * and atomic JSON export to {@code plugins/NovusUI/pages/}.
 */
public final class InGameSetupEditor {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final NovusUIRuntime runtime;
    private final Path pagesDirectory;
    private final Map<UUID, EditorDraft> drafts = new ConcurrentHashMap<>();
    private final AtomicInteger seq = new AtomicInteger(1);

    public InGameSetupEditor(NovusUIRuntime runtime, Path pagesDirectory) {
        this.runtime = Objects.requireNonNull(runtime, "runtime");
        this.pagesDirectory = Objects.requireNonNull(pagesDirectory, "pagesDirectory");
        registerEditorActions();
    }

    private void registerEditorActions() {
        runtime.registerAction("open_setup", ctx -> openSetup(ctx.getPlayerId(), DefaultUiDocuments.WELCOME_DOC_ID));
        runtime.registerAction("setup:add_panel", ctx -> addComponent(ctx.getPlayerId(), ComponentType.PANEL));
        runtime.registerAction("setup:add_text", ctx -> addComponent(ctx.getPlayerId(), ComponentType.TEXT));
        runtime.registerAction("setup:add_image", ctx -> addComponent(ctx.getPlayerId(), ComponentType.IMAGE));
        runtime.registerAction("setup:add_item", ctx -> addComponent(ctx.getPlayerId(), ComponentType.ITEM));
        runtime.registerAction("setup:add_button", ctx -> addComponent(ctx.getPlayerId(), ComponentType.BUTTON));
        runtime.registerAction("setup:add_list", ctx -> addComponent(ctx.getPlayerId(), ComponentType.LIST_CONTAINER));
        runtime.registerAction("setup:move_left", ctx -> nudgeSelected(ctx.getPlayerId(), -20f, 0f, 0f, 0f));
        runtime.registerAction("setup:move_right", ctx -> nudgeSelected(ctx.getPlayerId(), 20f, 0f, 0f, 0f));
        runtime.registerAction("setup:move_up", ctx -> nudgeSelected(ctx.getPlayerId(), 0f, -20f, 0f, 0f));
        runtime.registerAction("setup:move_down", ctx -> nudgeSelected(ctx.getPlayerId(), 0f, 20f, 0f, 0f));
        runtime.registerAction("setup:resize_wider", ctx -> nudgeSelected(ctx.getPlayerId(), 0f, 0f, 20f, 0f));
        runtime.registerAction("setup:resize_taller", ctx -> nudgeSelected(ctx.getPlayerId(), 0f, 0f, 0f, 20f));
        runtime.registerAction("setup:align_center_x", ctx -> alignCenterX(ctx.getPlayerId()));
        runtime.registerAction("setup:preview", ctx -> toggleLivePreview(ctx.getPlayerId()));
        runtime.registerAction("setup:save", ctx -> saveDraft(ctx.getPlayerId()));
        runtime.registerAction("setup:close", ctx -> runtime.close(ctx.getPlayerId(), CloseReason.USER_REQUEST));
    }

    public void openSetup(UUID playerId, String documentId) {
        String targetId = (documentId == null || documentId.isBlank()) ? DefaultUiDocuments.WELCOME_DOC_ID : documentId;
        UiDocument source = runtime.getDocument(targetId)
                .orElseGet(() -> UiBuilder.document(targetId)
                        .page("main", p -> p.title(targetId).size(1920f, 1080f))
                        .build());

        MutableDocument mutable = MutableDocument.from(source);
        String firstSelected = mutable.pages.isEmpty() || mutable.pages.getFirst().root.children.isEmpty()
                ? null
                : mutable.pages.getFirst().root.children.getFirst().id;

        EditorDraft draft = new EditorDraft(mutable, firstSelected, false);
        drafts.put(playerId, draft);
        refreshEditorUi(playerId, draft);
    }

    public void addComponent(UUID playerId, ComponentType type) {
        EditorDraft draft = drafts.get(playerId);
        if (draft == null) {
            return;
        }
        MutablePage page = draft.document.pages.getFirst();
        String id = type.name().toLowerCase() + "_" + seq.getAndIncrement();
        MutableComponent node = new MutableComponent(id, type);
        node.layout.put("x", 460f);
        node.layout.put("y", 260f);
        node.layout.put("width", 280f);
        node.layout.put("height", 80f);
        node.layout.put("zOrder", 10 + page.root.children.size());
        node.style.put("background", type == ComponentType.TEXT ? "#00000000" : "#1E293BEE");
        node.style.put("color", "#F8FAFC");
        node.style.put("fontSize", 22f);
        node.properties.put("text", type == ComponentType.TEXT || type == ComponentType.BUTTON ? id : "");
        node.properties.put("visible", true);

        page.root.children.add(node);
        draft.selectedId = id;
        refreshEditorUi(playerId, draft);
    }

    public void nudgeSelected(UUID playerId, float dx, float dy, float dw, float dh) {
        EditorDraft draft = drafts.get(playerId);
        if (draft == null || draft.selectedId == null) {
            return;
        }
        MutableComponent selected = draft.findSelected();
        if (selected == null) {
            return;
        }
        selected.layout.put("x", asFloat(selected.layout.get("x"), 0f) + dx);
        selected.layout.put("y", asFloat(selected.layout.get("y"), 0f) + dy);
        selected.layout.put("width", Math.max(20f, asFloat(selected.layout.get("width"), 200f) + dw));
        selected.layout.put("height", Math.max(20f, asFloat(selected.layout.get("height"), 60f) + dh));
        refreshEditorUi(playerId, draft);
    }

    public void alignCenterX(UUID playerId) {
        EditorDraft draft = drafts.get(playerId);
        if (draft == null || draft.selectedId == null) {
            return;
        }
        MutableComponent selected = draft.findSelected();
        if (selected == null) {
            return;
        }
        MutablePage page = draft.document.pages.getFirst();
        float w = asFloat(selected.layout.get("width"), 200f);
        selected.layout.put("x", Math.round((page.width - w) / 2f));
        refreshEditorUi(playerId, draft);
    }

    public void toggleLivePreview(UUID playerId) {
        EditorDraft draft = drafts.get(playerId);
        if (draft == null) {
            return;
        }
        draft.livePreview = !draft.livePreview;
        refreshEditorUi(playerId, draft);
    }

    public Path saveDraft(UUID playerId) {
        EditorDraft draft = drafts.get(playerId);
        if (draft == null) {
            throw new IllegalStateException("No active setup draft for player " + playerId);
        }
        UiDocument immutable = draft.document.toImmutable();
        runtime.registerDocument(immutable);
        try {
            return exportDocument(immutable);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to export document " + immutable.id(), e);
        }
    }

    public Path exportDocument(UiDocument document) throws IOException {
        String safeId = document.id().replaceAll("[^a-zA-Z0-9._-]", "_");
        if (safeId.isBlank() || safeId.contains("..")) {
            throw new IllegalArgumentException("Invalid document id: " + document.id());
        }
        Files.createDirectories(pagesDirectory);
        Path target = pagesDirectory.resolve(safeId + ".json");
        Path temp = Files.createTempFile(pagesDirectory, safeId, ".tmp");
        try {
            Files.writeString(temp, GSON.toJson(toSerializableMap(document)), StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
        return target;
    }

    public EditorDraft getDraft(UUID playerId) {
        return drafts.get(playerId);
    }

    private void refreshEditorUi(UUID playerId, EditorDraft draft) {
        if (draft.livePreview) {
            runtime.open(playerId, draft.document.toImmutable());
            return;
        }
        runtime.open(playerId, buildEditorScreen(draft));
    }

    public UiDocument buildEditorScreen(EditorDraft draft) {
        MutableComponent selected = draft.findSelected();
        String inspectorSummary = selected == null
                ? "No component selected"
                : selected.id + " (" + selected.type + ") @ "
                + (int) asFloat(selected.layout.get("x"), 0f) + ","
                + (int) asFloat(selected.layout.get("y"), 0f) + " ["
                + (int) asFloat(selected.layout.get("width"), 0f) + "x"
                + (int) asFloat(selected.layout.get("height"), 0f) + "]";

        UiBuilder.ComponentBuilder canvasPanel = UiBuilder.panel("editor_canvas")
                .bounds(340f, 110f, 1180f, 880f)
                .zOrder(1)
                .background("#0B0F19EE")
                .border("#38BDF8", 2f);

        if (!draft.document.pages.isEmpty()) {
            for (MutableComponent child : draft.document.pages.getFirst().root.children) {
                canvasPanel.child(child.toImmutable());
            }
        }

        return UiBuilder.document("__setup_editor_" + draft.document.id)
                .page("editor", page -> page
                        .title("NovusUI Setup Editor: " + draft.document.id)
                        .size(1920f, 1080f)
                        .root(root -> root
                                .background("#070A12E6")
                                .child(UiBuilder.panel("editor_topbar")
                                        .bounds(20f, 20f, 1880f, 70f)
                                        .zOrder(2)
                                        .background("#131A2A")
                                        .child(UiBuilder.text("editor_title", "NovusUI Setup Editor — " + draft.document.id)
                                                .bounds(40f, 35f, 680f, 40f).zOrder(3).color("#38BDF8").fontSize(26f))
                                        .child(UiBuilder.button("btn_preview", "Live Preview")
                                                .bounds(1260f, 28f, 200f, 52f).zOrder(3).background("#0284C7").action("setup:preview"))
                                        .child(UiBuilder.button("btn_save", "Save JSON")
                                                .bounds(1480f, 28f, 200f, 52f).zOrder(3).background("#16A34A").action("setup:save"))
                                        .child(UiBuilder.button("btn_exit", "Close")
                                                .bounds(1700f, 28f, 180f, 52f).zOrder(3).background("#DC2626").action("setup:close")))
                                .child(UiBuilder.panel("editor_palette")
                                        .bounds(20f, 110f, 300f, 880f)
                                        .zOrder(2)
                                        .background("#131A2A")
                                        .child(UiBuilder.text("palette_hdr", "Palette")
                                                .bounds(40f, 125f, 260f, 36f).zOrder(3).color("#94A3B8").fontSize(20f))
                                        .child(UiBuilder.button("add_panel", "+ Panel")
                                                .bounds(40f, 175f, 260f, 54f).zOrder(3).action("setup:add_panel"))
                                        .child(UiBuilder.button("add_text", "+ Text")
                                                .bounds(40f, 240f, 260f, 54f).zOrder(3).action("setup:add_text"))
                                        .child(UiBuilder.button("add_image", "+ Image")
                                                .bounds(40f, 305f, 260f, 54f).zOrder(3).action("setup:add_image"))
                                        .child(UiBuilder.button("add_item", "+ Item")
                                                .bounds(40f, 370f, 260f, 54f).zOrder(3).action("setup:add_item"))
                                        .child(UiBuilder.button("add_button", "+ Button")
                                                .bounds(40f, 435f, 260f, 54f).zOrder(3).action("setup:add_button"))
                                        .child(UiBuilder.button("add_list", "+ List")
                                                .bounds(40f, 500f, 260f, 54f).zOrder(3).action("setup:add_list")))
                                .child(canvasPanel)
                                .child(UiBuilder.panel("editor_inspector")
                                        .bounds(1540f, 110f, 360f, 880f)
                                        .zOrder(2)
                                        .background("#131A2A")
                                        .child(UiBuilder.text("insp_hdr", "Inspector")
                                                .bounds(1560f, 125f, 320f, 36f).zOrder(3).color("#94A3B8").fontSize(20f))
                                        .child(UiBuilder.text("insp_sel", inspectorSummary)
                                                .bounds(1560f, 170f, 320f, 70f).zOrder(3).color("#F8FAFC").fontSize(18f))
                                        .child(UiBuilder.button("mv_left", "X -20")
                                                .bounds(1560f, 260f, 150f, 48f).zOrder(3).action("setup:move_left"))
                                        .child(UiBuilder.button("mv_right", "X +20")
                                                .bounds(1730f, 260f, 150f, 48f).zOrder(3).action("setup:move_right"))
                                        .child(UiBuilder.button("mv_up", "Y -20")
                                                .bounds(1560f, 320f, 150f, 48f).zOrder(3).action("setup:move_up"))
                                        .child(UiBuilder.button("mv_down", "Y +20")
                                                .bounds(1730f, 320f, 150f, 48f).zOrder(3).action("setup:move_down"))
                                        .child(UiBuilder.button("rs_w", "W +20")
                                                .bounds(1560f, 380f, 150f, 48f).zOrder(3).action("setup:resize_wider"))
                                        .child(UiBuilder.button("rs_h", "H +20")
                                                .bounds(1730f, 380f, 150f, 48f).zOrder(3).action("setup:resize_taller"))
                                        .child(UiBuilder.button("al_cx", "Center X")
                                                .bounds(1560f, 440f, 320f, 48f).zOrder(3).action("setup:align_center_x")))
                        )
                )
                .build();
    }

    private static Map<String, Object> toSerializableMap(UiDocument doc) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("schemaVersion", doc.schemaVersion());
        root.put("id", doc.id());
        root.put("themeTokens", doc.themeTokens());
        List<Map<String, Object>> pages = new ArrayList<>();
        for (UiPage p : doc.pages()) {
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("id", p.id());
            pm.put("title", p.title());
            pm.put("width", p.width());
            pm.put("height", p.height());
            pm.put("root", componentToMap(p.root()));
            pages.add(pm);
        }
        root.put("pages", pages);
        return root;
    }

    private static Map<String, Object> componentToMap(UiComponent c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.id());
        m.put("type", c.type().name());
        m.put("layout", c.layout());
        m.put("style", c.style());
        m.put("properties", c.properties());
        m.put("actions", c.actions());
        List<Map<String, Object>> kids = new ArrayList<>();
        for (UiComponent child : c.children()) {
            kids.add(componentToMap(child));
        }
        m.put("children", kids);
        return m;
    }

    private static float asFloat(Object raw, float fallback) {
        return raw instanceof Number n ? n.floatValue() : fallback;
    }

    public static final class EditorDraft {
        private final MutableDocument document;
        private String selectedId;
        private boolean livePreview;

        private EditorDraft(MutableDocument document, String selectedId, boolean livePreview) {
            this.document = document;
            this.selectedId = selectedId;
            this.livePreview = livePreview;
        }

        public String getSelectedId() {
            return selectedId;
        }

        public boolean isLivePreview() {
            return livePreview;
        }

        public MutableComponent findSelected() {
            if (selectedId == null || document.pages.isEmpty()) {
                return null;
            }
            return findRecursive(document.pages.getFirst().root, selectedId);
        }

        private static MutableComponent findRecursive(MutableComponent node, String id) {
            if (id.equals(node.id)) {
                return node;
            }
            for (MutableComponent child : node.children) {
                MutableComponent found = findRecursive(child, id);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }
    }

    public static final class MutableDocument {
        private final int schemaVersion;
        private final String id;
        private final Map<String, String> themeTokens;
        private final List<MutablePage> pages;

        private MutableDocument(int schemaVersion, String id, Map<String, String> themeTokens, List<MutablePage> pages) {
            this.schemaVersion = schemaVersion;
            this.id = id;
            this.themeTokens = themeTokens;
            this.pages = pages;
        }

        static MutableDocument from(UiDocument doc) {
            List<MutablePage> pages = new ArrayList<>();
            for (UiPage p : doc.pages()) {
                pages.add(MutablePage.from(p));
            }
            return new MutableDocument(doc.schemaVersion(), doc.id(), new LinkedHashMap<>(doc.themeTokens()), pages);
        }

        UiDocument toImmutable() {
            UiBuilder.DocumentBuilder b = UiBuilder.document(id)
                    .schemaVersion(schemaVersion)
                    .themeTokens(themeTokens);
            for (MutablePage p : pages) {
                b.page(p.toImmutable());
            }
            return b.build();
        }
    }

    public static final class MutablePage {
        private final String id;
        private final String title;
        private final float width;
        private final float height;
        private final MutableComponent root;

        private MutablePage(String id, String title, float width, float height, MutableComponent root) {
            this.id = id;
            this.title = title;
            this.width = width;
            this.height = height;
            this.root = root;
        }

        static MutablePage from(UiPage p) {
            return new MutablePage(p.id(), p.title(), p.width(), p.height(), MutableComponent.from(p.root()));
        }

        UiPage toImmutable() {
            return UiBuilder.page(id).title(title).size(width, height).root(root.toImmutable()).build();
        }
    }

    public static final class MutableComponent {
        private final String id;
        private final ComponentType type;
        private final Map<String, Object> layout;
        private final Map<String, Object> style;
        private final Map<String, Object> properties;
        private final List<String> actions;
        private final List<MutableComponent> children;

        private MutableComponent(String id, ComponentType type) {
            this(id, type, new LinkedHashMap<>(), new LinkedHashMap<>(), new LinkedHashMap<>(), new ArrayList<>(), new ArrayList<>());
        }

        private MutableComponent(
                String id,
                ComponentType type,
                Map<String, Object> layout,
                Map<String, Object> style,
                Map<String, Object> properties,
                List<String> actions,
                List<MutableComponent> children
        ) {
            this.id = id;
            this.type = type;
            this.layout = layout;
            this.style = style;
            this.properties = properties;
            this.actions = actions;
            this.children = children;
        }

        static MutableComponent from(UiComponent c) {
            List<MutableComponent> kids = new ArrayList<>();
            for (UiComponent child : c.children()) {
                kids.add(from(child));
            }
            return new MutableComponent(
                    c.id(),
                    c.type(),
                    new LinkedHashMap<>(c.layout()),
                    new LinkedHashMap<>(c.style()),
                    new LinkedHashMap<>(c.properties()),
                    new ArrayList<>(c.actions()),
                    kids
            );
        }

        UiComponent toImmutable() {
            UiBuilder.ComponentBuilder b = UiBuilder.component(id, type);
            layout.forEach(b::layout);
            style.forEach(b::style);
            properties.forEach(b::prop);
            b.actions(actions);
            for (MutableComponent child : children) {
                b.child(child.toImmutable());
            }
            return b.build();
        }
    }
}
