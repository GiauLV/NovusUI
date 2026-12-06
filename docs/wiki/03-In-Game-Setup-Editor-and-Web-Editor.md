# 3. In-Game Setup Editor & Web Visual Editor

NovusUI provides two synchronized ways to design and edit UI pages using the exact same **versioned `UiDocument` v1 schema**—no hidden editor-only formats.

---

## A. Built-in Default UI (`welcome`)
Out of the box, NovusUI includes a built-in default showcase page (`welcome`):
- Run `/novusui open welcome` to preview it immediately.
- Serves as a working template you can clone or customize in the Setup Editor.

---

## B. In-Game Visual Setup Editor (`/novusui setup`)
Admins can build and adjust UIs directly inside the server without leaving Minecraft:
- **Open new/default workspace:** `/novusui setup`
- **Edit an existing page:** `/novusui edit <id>`

**In-Game Editor Capabilities:**
- **Component Palette:** Add `PANEL`, `TEXT`, `IMAGE`, `ITEM`, `BUTTON`, `LIST_CONTAINER`, `SCROLL_CONTAINER`, `INPUT_BOX`.
- **Canvas Controls:** Select, move, resize, and align components interactively.
- **Inspector:** Edit IDs, coordinates, colors, anchors, text, and click actions.
- **Live Preview:** Toggle preview mode immediately in-game.
- **Atomic Persistence:** Saves clean JSON directly into `plugins/NovusUI/pages/<id>.json` and registers it in the live runtime.

---

## C. Standalone Web Visual Editor (`novusui-editor/`)
Located in the `novusui-editor/` folder (`index.html`, `styles.css`, `app.js`):
- Open `novusui-editor/index.html` in any modern browser.
- Supports canvas drag/resize, layer hierarchy, inspector, undo/redo stack, and JSON import/export.
- **Token-Authenticated Live Preview Bridge:**
  - Disabled by default (`live-preview-bridge.enabled: false` in `config.yml`).
  - When enabled on a secondary port with a strong Bearer token, the Web Editor can push live previews directly to your online session via `POST /api/v1/preview`.
