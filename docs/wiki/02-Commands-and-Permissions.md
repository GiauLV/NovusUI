# 2. Commands & Permissions

**Primary Command:** `/novusui`  
**Compatibility Alias:** `/novusgui`

---

## Command Reference

| Command | Permission | Description |
| :--- | :--- | :--- |
| `/novusui open <id> [player]` | `novusui.use` | Open a UI document (e.g., `/novusui open welcome`). |
| `/novusui close [player]` | `novusui.use` | Close the active UI session cleanly. |
| `/novusui list` | `novusui.use` | List all loaded UI documents (built-in + `plugins/NovusUI/pages/`). |
| `/novusui setup` | `novusui.setup` | Open the **In-Game Visual Setup Editor** directly in-game. |
| `/novusui edit <id>` | `novusui.setup` | Open an existing UI document inside the **In-Game Visual Setup Editor**. |
| `/novusui import scan <project>` | `novusui.import` | Scan & validate external PNG/GIF assets in `plugins/NovusUI/imports/<project>/`. |
| `/novusui iazip <project>` | `novusui.pack.stage` | Stage NovusUI assets safely into `plugins/ItemsAdder/contents/novusui/` (admin then runs `/iazip` manually). |
| `/novusui pack build` | `novusui.pack.stage` | Build the deterministic NovusUI resource pack (`novusui-pack.zip` + SHA-1/SHA-256). |
| `/novusui pack rollback [txId]` | `novusui.pack.stage` | Roll back the latest (or specified) asset staging transaction. |
| `/novusui doctor` | `novusui.debug` | Run diagnostics: Java/Paper version, pack provider, `text_effects` shader collision check, port status. |
| `/novusui debug stats\|session\|trace` | `novusui.debug` | Inspect active session count, dirty node count, packet budgets, and export traces. |
| `/novusui reload` | `novusui.admin` | Reload config and saved UI pages from `plugins/NovusUI/pages/`. |

---

## Permissions

| Permission | Default | Description |
| :--- | :--- | :--- |
| `novusui.use` | `true` | Open/close and interact with UI pages. |
| `novusui.setup` | `op` | Access `/novusui setup` and `/novusui edit <id>`. |
| `novusui.import` | `op` | Scan and import external images. |
| `novusui.pack.stage` | `op` | Build, stage, and roll back resource packs. |
| `novusui.debug` | `op` | Run `/novusui doctor` and `/novusui debug`. |
| `novusui.admin` | `op` | Grants all NovusUI permissions (`use`, `setup`, `import`, `pack.stage`, `debug`). |
