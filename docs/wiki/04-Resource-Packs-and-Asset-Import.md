# 4. Resource Packs & Asset Import

Minecraft clients only accept **one active server resource pack** at a time. NovusUI never competes with your existing pack manager and never silently overwrites admin files.

---

## External Image Import Workflow
1. Place exported `.png` or `.gif` artwork into:
   `plugins/NovusUI/imports/<project>/`
2. Validate images (magic bytes, dimensions, pixel bounds, bounded GIF frames):
   ```text
   /novusui import scan <project>
   ```
3. Reference imported assets in UI documents using logical IDs (`asset:<project>/<name>`).

---

## Provider Workflows

### 1. ItemsAdder (`5.0.0-beta-8`) — Two-Step Safe Workflow
1. Run:
   ```text
   /novusui iazip <project>
   ```
   NovusUI runs a collision check and stages **only NovusUI-owned assets** under `plugins/ItemsAdder/contents/novusui/` with a SHA-256 `StagingManifest`.
2. **NovusUI does NOT auto-run `/iazip`.** After staging succeeds, you manually run:
   ```text
   /iazip
   ```
3. **Shader Collision Note (`text_effects`):** ItemsAdder's `text_effects` modifies `assets/minecraft/shaders/core/text.*`. Run `/novusui doctor` to detect shader collisions before zipping.

### 2. Nexo
- NovusUI stages a namespaced pack into `plugins/Nexo/pack/external_packs/novusui.zip` (or folder).
- Run `/nexo reload all` after staging.

### 3. CraftEngine (`26.11`)
- NovusUI integrates via CraftEngine's public `AsyncResourcePackCacheEvent.registerExternalResourcePack(Path)` hook and `CraftEngineImages` API.

### 4. Standalone (`StandalonePackHost`)
- If no external pack manager is used, `/novusui pack build` generates a deterministic `novusui-pack.zip` (fixed timestamps, sorted entries, reproducible SHA-1 & SHA-256) and serves it via the built-in HTTP host.

---

## Rollback & Safety
- Every staging operation creates an atomic backup and SHA-256 manifest.
- If anything looks wrong, revert immediately with:
  ```text
  /novusui pack rollback
  ```
