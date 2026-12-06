(() => {
    const CANVAS_SCALE = 0.5; // 1920x1080 virtual -> 960x540 CSS px

    const defaultDocument = () => ({
        schemaVersion: 1,
        id: "welcome_ui",
        themeTokens: {
            accent: "#38BDF8",
            surface: "#111827",
            text: "#F8FAFC"
        },
        pages: [
            {
                id: "main",
                title: "Welcome to NovusUI",
                width: 1920,
                height: 1080,
                root: {
                    id: "root",
                    type: "PANEL",
                    layout: { x: 0, y: 0, width: 1920, height: 1080, anchor: "TOP_LEFT", zOrder: 0 },
                    style: { background: "#0F172ACC", opacity: 0.9 },
                    properties: { visible: true },
                    actions: [],
                    children: [
                        {
                            id: "header_panel",
                            type: "PANEL",
                            layout: { x: 360, y: 140, width: 1200, height: 800, anchor: "TOP_LEFT", zOrder: 1 },
                            style: { background: "#1E293BEE", borderColor: "#38BDF8", borderWidth: 2, opacity: 1.0 },
                            properties: { visible: true },
                            actions: [],
                            children: [
                                {
                                    id: "title_text",
                                    type: "TEXT",
                                    layout: { x: 420, y: 190, width: 1080, height: 80, anchor: "TOP_LEFT", zOrder: 2 },
                                    style: { color: "#F8FAFC", fontSize: 36 },
                                    properties: { text: "NovusUI Showcase", visible: true },
                                    actions: [],
                                    children: []
                                },
                                {
                                    id: "open_setup_btn",
                                    type: "BUTTON",
                                    layout: { x: 760, y: 760, width: 400, height: 90, anchor: "TOP_LEFT", zOrder: 3 },
                                    style: { background: "#0284C7", color: "#FFFFFF", fontSize: 22 },
                                    properties: { text: "Close Menu", visible: true },
                                    actions: ["close"],
                                    children: []
                                }
                            ]
                        }
                    ]
                }
            }
        ]
    });

    let doc = defaultDocument();
    let currentPageIndex = 0;
    let selectedId = null;
    const undoStack = [];
    const redoStack = [];
    let nodeSeq = 1;

    const canvasEl = document.getElementById("canvas");
    const treeEl = document.getElementById("hierarchy-tree");
    const pageSelect = document.getElementById("page-select");
    const docIdInput = document.getElementById("doc-id");
    const snapCheckbox = document.getElementById("snap-grid");
    const inspectorEmpty = document.getElementById("inspector-empty");
    const inspectorForm = document.getElementById("inspector-form");
    const bridgeStatus = document.getElementById("bridge-status");

    function snapshot() {
        undoStack.push(JSON.stringify(doc));
        if (undoStack.length > 50) undoStack.shift();
        redoStack.length = 0;
    }

    function currentPage() {
        return doc.pages[currentPageIndex] || doc.pages[0];
    }

    function findNode(node, id, parent = null) {
        if (!node) return null;
        if (node.id === id) return { node, parent };
        for (const child of node.children || []) {
            const found = findNode(child, id, node);
            if (found) return found;
        }
        return null;
    }

    function flatten(node, depth = 0, out = []) {
        if (!node) return out;
        out.push({ node, depth });
        for (const child of node.children || []) {
            flatten(child, depth + 1, out);
        }
        return out;
    }

    function snap(val) {
        return snapCheckbox.checked ? Math.round(val / 10) * 10 : Math.round(val);
    }

    function renderAll() {
        docIdInput.value = doc.id;
        pageSelect.innerHTML = "";
        doc.pages.forEach((p, idx) => {
            const opt = document.createElement("option");
            opt.value = String(idx);
            opt.textContent = `${p.id} (${p.width}x${p.height})`;
            if (idx === currentPageIndex) opt.selected = true;
            pageSelect.appendChild(opt);
        });

        const page = currentPage();
        document.getElementById("canvas-dims").textContent = `${page.width} × ${page.height}`;
        renderTree(page.root);
        renderCanvas(page);
        renderInspector();
    }

    function renderTree(root) {
        treeEl.innerHTML = "";
        for (const { node, depth } of flatten(root)) {
            const item = document.createElement("div");
            item.className = "tree-item" + (node.id === selectedId ? " selected" : "");
            item.style.paddingLeft = `${8 + depth * 14}px`;
            item.innerHTML = `<span>${node.id}</span><span class="muted">${node.type}</span>`;
            item.addEventListener("click", () => {
                selectedId = node.id;
                renderAll();
            });
            treeEl.appendChild(item);
        }
    }

    function renderCanvas(page) {
        canvasEl.innerHTML = "";
        canvasEl.style.width = `${page.width * CANVAS_SCALE}px`;
        canvasEl.style.height = `${page.height * CANVAS_SCALE}px`;

        for (const { node } of flatten(page.root)) {
            if (node.id === "root") continue;
            const layout = node.layout || {};
            const style = node.style || {};
            const props = node.properties || {};

            const el = document.createElement("div");
            el.className = "ui-node" + (node.id === selectedId ? " selected" : "");
            el.style.left = `${(layout.x || 0) * CANVAS_SCALE}px`;
            el.style.top = `${(layout.y || 0) * CANVAS_SCALE}px`;
            el.style.width = `${(layout.width || 200) * CANVAS_SCALE}px`;
            el.style.height = `${(layout.height || 80) * CANVAS_SCALE}px`;
            el.style.zIndex = String(layout.zOrder ?? 1);
            el.style.background = style.background || (node.type === "TEXT" ? "transparent" : "#1e293b88");
            el.style.color = style.color || "#f8fafc";
            el.style.opacity = style.opacity ?? 1;
            if (style.borderColor) {
                el.style.border = `${style.borderWidth || 1}px solid ${style.borderColor}`;
            } else {
                el.style.border = "1px dashed #475569";
            }
            el.style.fontSize = `${Math.max(10, (style.fontSize || 20) * CANVAS_SCALE)}px`;
            el.textContent = props.text || props.asset || props.item || props.placeholder || `${node.type}: ${node.id}`;

            el.addEventListener("mousedown", (e) => {
                if (e.target.classList.contains("resize-handle")) return;
                e.stopPropagation();
                selectedId = node.id;
                startDrag(e, node, "move");
            });

            if (node.id === selectedId) {
                const handle = document.createElement("div");
                handle.className = "resize-handle";
                handle.addEventListener("mousedown", (e) => {
                    e.stopPropagation();
                    startDrag(e, node, "resize");
                });
                el.appendChild(handle);
            }

            canvasEl.appendChild(el);
        }
    }

    function startDrag(startEvent, node, mode) {
        snapshot();
        const startX = startEvent.clientX;
        const startY = startEvent.clientY;
        const origX = node.layout.x || 0;
        const origY = node.layout.y || 0;
        const origW = node.layout.width || 200;
        const origH = node.layout.height || 80;

        function onMove(ev) {
            const dx = (ev.clientX - startX) / CANVAS_SCALE;
            const dy = (ev.clientY - startY) / CANVAS_SCALE;
            if (mode === "move") {
                node.layout.x = snap(origX + dx);
                node.layout.y = snap(origY + dy);
            } else {
                node.layout.width = Math.max(20, snap(origW + dx));
                node.layout.height = Math.max(20, snap(origH + dy));
            }
            renderCanvas(currentPage());
            renderInspector();
        }

        function onUp() {
            window.removeEventListener("mousemove", onMove);
            window.removeEventListener("mouseup", onUp);
            renderAll();
        }

        window.addEventListener("mousemove", onMove);
        window.addEventListener("mouseup", onUp);
    }

    function renderInspector() {
        const found = selectedId ? findNode(currentPage().root, selectedId) : null;
        if (!found) {
            inspectorEmpty.hidden = false;
            inspectorForm.hidden = true;
            return;
        }
        inspectorEmpty.hidden = true;
        inspectorForm.hidden = false;
        const { node } = found;
        const f = inspectorForm.elements;
        f.id.value = node.id || "";
        f.type.value = node.type || "PANEL";
        f.x.value = node.layout.x ?? 0;
        f.y.value = node.layout.y ?? 0;
        f.width.value = node.layout.width ?? 200;
        f.height.value = node.layout.height ?? 80;
        f.zOrder.value = node.layout.zOrder ?? 1;
        f.anchor.value = node.layout.anchor || "TOP_LEFT";
        f.background.value = node.style.background || "";
        f.color.value = node.style.color || "";
        f.borderColor.value = node.style.borderColor || "";
        f.opacity.value = node.style.opacity ?? 1;
        f.fontSize.value = node.style.fontSize ?? 20;
        f.text.value = node.properties.text || "";
        f.asset.value = node.properties.asset || "";
        f.item.value = node.properties.item || "";
        f.placeholder.value = node.properties.placeholder || "";
        f.actions.value = (node.actions || []).join(", ");
    }

    inspectorForm.addEventListener("change", () => {
        const found = selectedId ? findNode(currentPage().root, selectedId) : null;
        if (!found) return;
        snapshot();
        const { node } = found;
        const f = inspectorForm.elements;
        node.id = f.id.value.trim() || node.id;
        selectedId = node.id;
        node.type = f.type.value;
        node.layout.x = Number(f.x.value) || 0;
        node.layout.y = Number(f.y.value) || 0;
        node.layout.width = Math.max(10, Number(f.width.value) || 100);
        node.layout.height = Math.max(10, Number(f.height.value) || 40);
        node.layout.zOrder = Number(f.zOrder.value) || 1;
        node.layout.anchor = f.anchor.value;
        if (f.background.value) node.style.background = f.background.value; else delete node.style.background;
        if (f.color.value) node.style.color = f.color.value; else delete node.style.color;
        if (f.borderColor.value) node.style.borderColor = f.borderColor.value; else delete node.style.borderColor;
        node.style.opacity = Number(f.opacity.value);
        node.style.fontSize = Number(f.fontSize.value) || 20;
        if (f.text.value) node.properties.text = f.text.value; else delete node.properties.text;
        if (f.asset.value) node.properties.asset = f.asset.value; else delete node.properties.asset;
        if (f.item.value) node.properties.item = f.item.value; else delete node.properties.item;
        if (f.placeholder.value) node.properties.placeholder = f.placeholder.value; else delete node.properties.placeholder;
        node.actions = f.actions.value.split(",").map(s => s.trim()).filter(Boolean);
        renderAll();
    });

    document.getElementById("palette").addEventListener("click", (e) => {
        const btn = e.target.closest("button[data-type]");
        if (!btn) return;
        snapshot();
        const type = btn.dataset.type;
        const id = `${type.toLowerCase()}_${nodeSeq++}`;
        const newNode = {
            id,
            type,
            layout: { x: 160, y: 160, width: 320, height: 100, anchor: "TOP_LEFT", zOrder: 2 },
            style: { background: type === "TEXT" ? "" : "#1E293B", color: "#F8FAFC", fontSize: 22, opacity: 1.0 },
            properties: { text: type === "TEXT" || type === "BUTTON" ? id : "", visible: true },
            actions: [],
            children: []
        };
        currentPage().root.children.push(newNode);
        selectedId = id;
        renderAll();
    });

    document.getElementById("btn-delete-node").addEventListener("click", () => {
        if (!selectedId || selectedId === "root") return;
        const found = findNode(currentPage().root, selectedId);
        if (!found || !found.parent) return;
        snapshot();
        found.parent.children = found.parent.children.filter(c => c.id !== selectedId);
        selectedId = null;
        renderAll();
    });

    document.querySelectorAll("[data-align]").forEach(btn => {
        btn.addEventListener("click", () => {
            const found = selectedId ? findNode(currentPage().root, selectedId) : null;
            if (!found) return;
            snapshot();
            const page = currentPage();
            const { node } = found;
            const mode = btn.dataset.align;
            if (mode === "left") node.layout.x = 0;
            if (mode === "center-x") node.layout.x = Math.round((page.width - (node.layout.width || 200)) / 2);
            if (mode === "center-y") node.layout.y = Math.round((page.height - (node.layout.height || 80)) / 2);
            renderAll();
        });
    });

    document.getElementById("btn-undo").addEventListener("click", () => {
        if (!undoStack.length) return;
        redoStack.push(JSON.stringify(doc));
        doc = JSON.parse(undoStack.pop());
        renderAll();
    });

    document.getElementById("btn-redo").addEventListener("click", () => {
        if (!redoStack.length) return;
        undoStack.push(JSON.stringify(doc));
        doc = JSON.parse(redoStack.pop());
        renderAll();
    });

    docIdInput.addEventListener("change", () => {
        snapshot();
        doc.id = docIdInput.value.trim() || "welcome_ui";
    });

    pageSelect.addEventListener("change", () => {
        currentPageIndex = Number(pageSelect.value) || 0;
        selectedId = null;
        renderAll();
    });

    document.getElementById("btn-add-page").addEventListener("click", () => {
        snapshot();
        const pageId = `page_${doc.pages.length + 1}`;
        doc.pages.push({
            id: pageId,
            title: pageId,
            width: 1920,
            height: 1080,
            root: {
                id: "root",
                type: "PANEL",
                layout: { x: 0, y: 0, width: 1920, height: 1080, anchor: "TOP_LEFT", zOrder: 0 },
                style: { background: "#0F172ACC", opacity: 0.9 },
                properties: { visible: true },
                actions: [],
                children: []
            }
        });
        currentPageIndex = doc.pages.length - 1;
        selectedId = null;
        renderAll();
    });

    document.getElementById("btn-export-json").addEventListener("click", () => {
        const blob = new Blob([JSON.stringify(doc, null, 2)], { type: "application/json" });
        const a = document.createElement("a");
        a.href = URL.createObjectURL(blob);
        a.download = `${doc.id || "novusui-page"}.json`;
        a.click();
        URL.revokeObjectURL(a.href);
    });

    document.getElementById("btn-import-json").addEventListener("click", () => {
        document.getElementById("file-import").click();
    });

    document.getElementById("file-import").addEventListener("change", async (e) => {
        const file = e.target.files[0];
        if (!file) return;
        const text = await file.text();
        const parsed = JSON.parse(text);
        if (!parsed.schemaVersion || !Array.isArray(parsed.pages)) {
            alert("Invalid NovusUI v1 document JSON.");
            return;
        }
        snapshot();
        doc = parsed;
        currentPageIndex = 0;
        selectedId = null;
        renderAll();
    });

    document.getElementById("btn-push-preview").addEventListener("click", async () => {
        const baseUrl = document.getElementById("bridge-url").value.replace(/\/+$/, "");
        const token = document.getElementById("bridge-token").value.trim();
        bridgeStatus.textContent = "Bridge: Pushing...";
        try {
            const resp = await fetch(`${baseUrl}/api/v1/preview`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "Authorization": `Bearer ${token}`
                },
                body: JSON.stringify(doc)
            });
            const body = await resp.text();
            if (!resp.ok) {
                bridgeStatus.textContent = `Bridge: Error ${resp.status}`;
                return;
            }
            bridgeStatus.textContent = `Bridge: Pushed (${body || "OK"})`;
        } catch (err) {
            bridgeStatus.textContent = `Bridge: Offline`;
        }
    });

    renderAll();
})();
