# NovusUI Asset Pipeline, Resource Pack & Provider Integrations

## 1. Asset Import & Validation (`novusui-assets`)
- **Import Root:** `plugins/NovusUI/imports/<project>/`
- **Logical IDs:** All imported PNG/GIF files are normalized to logical `asset:<project>/<relative_path_without_ext>` identifiers in `AssetRegistry`.
- **Security & Bounds (`ImageValidator`, `ExternalImageImporter`):**
  - Magic-byte verification for PNG (`89 50 4E 47 0D 0A 1A 0A`) and GIF (`GIF87a` / `GIF89a`).
  - Header dimension parsing (`IHDR` / GIF LSD) before full image decoding to block decompression bombs (`maxWidth=2048`, `maxHeight=2048`, `maxPixels=4,194,304`, `maxFileBytes=2 MiB`, `maxGifFrames=120`).
  - Path traversal (`..`) and symlink-escape rejection (`toRealPath().startsWith(projectRoot)`).
  - Duplicate logical ID detection across files in the same project.
- **Atomic Staging & Rollback (`StagingTransactionManager`, `StagingManifest`):**
  - `dryRun(...)` previews `CREATE` / `UPDATE_OWNED` actions and aborts on any existing non-NovusUI-owned file (`StagingCollisionException`).
  - `stage(...)` writes into a temporary transaction folder, backs up overwritten NovusUI-owned files, atomically moves files into targetRoot, and records a SHA-256 `StagingManifest`.
  - `rollback(transactionId)` is idempotent: deletes newly added files, restores backed-up files, and marks the manifest `rolledBack: true`.

## 2. Deterministic Pack Builder (`novusui-pack`)
- **Deterministic ZIP (`DeterministicZipBuilder`):** Lexicographically sorted entries, fixed timestamp (`2026-01-01T00:00:00Z`), fixed compression level, returning both `sha1` and `sha256`.
- **Multi-Overlay `pack.mcmeta` (`PackMcmetaGenerator`):**
  - Uses `min_format` / `max_format` only (never `supported_formats`).
  - `overlay_1_21_11`: `75..75` (`1.21.11`)
  - `overlay_26_1_2`: `84..88` (`26.1–26.2`)
  - `overlay_26_3`: `97..97` (`26.3` experimental)
- **Built-in Assets (`BuiltinPackAssets`):**
  - `BossBar.Color.WHITE` transparent 182x5 sprites (`white_background.png`, `white_progress.png`).
  - Original geometric cursor & UI sprites (`cursor_default.png`, `cursor_hover.png`, `panel_border.png`, `button_normal.png`, `button_hover.png`).
  - Bundled SIL OFL 1.1 geometric pixel font (`assets/novusui/textures/font/novus_ascii.png`, `assets/novusui/font/novus_default.json`, `assets/novusui/font/LICENSE`).

## 3. Provider Integrations (`novusui-integrations`)
- **`ItemsAdderPackAdapter` (targets `ItemsAdder 5.0.0-beta-8`):**
  - Stages strictly into `plugins/ItemsAdder/contents/novusui/` (`resourcepack/...` + `configs/novusui_font_images.yml`).
  - Never executes `/iazip`; returns manual `/iazip` instruction.
  - Detects `_iainternal` `text.fsh` / `text.vsh` / `text_effects.glsl` and `config.yml` `text_effects.enabled: true` collisions in `dryRun()` and `doctor()`.
- **`NexoPackAdapter`:** Stages into `plugins/Nexo/pack/external_packs/novusui.zip` (or `NovusUI/` folder) and instructs admin to run `/nexo reload all`.
- **`CraftEnginePackAdapter` (targets `CraftEngine 26.11`):** Stages `plugins/NovusUI/staged/craftengine/novusui.zip` and registers it via `AsyncResourcePackCacheEvent.registerExternalResourcePack(Path)` using reflection; exposes `CraftEngineImages` lookup without shaded Adventure types.
- **`StandalonePackHost`:** Serves `/pack.zip` and `/pack.sha1` over HTTP and refuses to start if any external authoritative pack provider is active.
- **Soft Adapters:** `PlaceholderApiAdapter`, `ViaVersionAdapter` (deferred until `PlayerJoinEvent`), and `FloodgateAdapter` (graceful Bedrock skip).
