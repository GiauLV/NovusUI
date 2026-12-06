# NovusUI — Consolidated Reference Audit

**Compiled:** 2026-12-06  
**Lead Reviewer:** `arch-reviewer`  
**Inputs Consolidated:**
- Static JAR audits by `jar-cradgacha-ia` (`CradGacha-1.0.5.jar`, `ItemsAdder_4.0.18.jar`, `MovementUI-1.1.5.jar`) and `jar-voidrp-ce` (`voidrp-ui-0.4.0-all.jar`, `craft-engine-paper-plugin-26.11.jar`)
- Official documentation research by `uui-researcher` (`Ultimate UI v1.4.9`), `jar-cradgacha-ia` (ItemsAdder & Nexo), and `jar-voidrp-ce` (VoidRP-UI & CraftEngine)
- Kit inventory & requirements audit by `kit-auditor`

**Evidence Labels:**
- `VERIFIED`: Directly observed in audited JAR metadata/classes/methods or official primary documentation.
- `PARTIALLY VERIFIED`: Observed in secondary/partial sources or version-dependent docs; requires runtime verification.
- `INFERRED`: Engineering conclusion derived from verified class structures, schemas, or APIs.
- `UNKNOWN`: Not exposed in static artifacts or accessible public documentation.

> **Clean-Room Boundary:** All findings below record observable APIs, pack schemas, and architectural mechanisms only. No proprietary source code, bytecode, textures, or shaders are copied into NovusUI.

---

## 1. Ultimate UI (`v1.4.9`, Commercial)

| Area | Finding | Evidence | Source |
|---|---|---|---|
| **Product & Access** | Commercial Paper/Spigot/Bukkit UI engine (`$24.99`, `v1.4.9`). BuiltByBit resource page is Cloudflare-gated; full 100-page official documentation extracted via `xqedii.dev` `/api/docs/tree`. | `VERIFIED` (docs) / `PARTIALLY VERIFIED` (BuiltByBit metadata) | `https://xqedii.dev/docs/plugins/ultimate-ui`; BuiltByBit `105345` |
| **Dual UI Modes** | Supports both cursor-driven interactive GUIs and free-movement HUD overlays (`/uui open <name> hud`, `openGuiHud`, `open-on-join`, stacked HUD sessions). | `VERIFIED` | `xqedii.dev` (`.../api/opening-uis`, `.../faq/how-to-open-the-ui-automatically-after-joining`) |
| **In-Game & Web Editors** | In-game visual editor (`/uui create`, `/uui edit`) with 9 tools (Move w/ Shift snap, Scale, Align, Fill, Color Picker, Zoom, Text w/ gradients, Action, Animation timeline) + `autosave/`. External web editor at `https://editor.xqedii.dev/`. | `VERIFIED` | `xqedii.dev` (`.../getting-started/creating-the-first-ui`, `.../available-tools/...`) |
| **Element & Layout System** | Elements: `block` (solid/textured/rounded/outline), `text` (MiniMessage, `&`, `<#hex>`, `<font:...>`, `%player_head%`), `image` (static/animated), `item` (vanilla/head/slot/`ia:`/`nexo:`/`oraxen:`/`craftengine:`), `input` (max 50 chars, filters), `map` (minimap + waypoints), `model` (ModelEngine), `skin` (3D player mannequin). Supports math expressions & placeholders in `position`/`size`, `visibility.placeholder`, reusable `contents/components/*.yml` (`${param}`, `case:`, `loop:`), nestable `listLayout:`, and `scroll:` frames with live `filter:`. | `VERIFIED` | `xqedii.dev` (`.../scripting/working-with-elements`, `.../faq/...`) |
| **Animations** | Keyframe timeline + `contents/effects/*.yml` (`move`, `scale`, `opacity-delta`, `rotation-deg`, `duration-ms`, `interpolation`, `close-reversed`). Open/close/hover animations, animated PNG sequences capped at `interval-ms: 50` (20 FPS max), and scripted easings (`linear`, `smooth`, `bezier`, `bounce*`, `back*`). | `VERIFIED` | `xqedii.dev` (`.../available-tools/animation-tool`, `.../faq/how-to-add-an-animated-image`, `.../scripting/animations`) |
| **Cursor, Input & World UI** | Per-page `screen:` config (`width`/`height`, `offsetX/Y`, `hitboxOffsetX/Y`, `cursorLayer/Size/Speed/Unicode`), `/uui sensitivity`, page zoom & pan. Experimental `instant-cursor: true` ("no delay"). Mouse left/right/shift click, hover, scroll, drag-and-drop (`>=3px` threshold), keybinds (`W,A,S,D,Q,F,L,1-9` + `Shift`), and floating/followable World UI (`/uui world ...`). | `VERIFIED` | `xqedii.dev` (`.../faq/how-to-change-screen-settings`, `.../api/interaction-handling`, `.../api/drag-and-drop`, `.../faq/how-to-place-ui-in-world`) |
| **Cursor/Render Transport Internals** | Exact packet transport for `instant-cursor` and HUD shader rendering (`shaders-rendering: { enabled, update }`) are not publicly documented. | `UNKNOWN` | `xqedii.dev` docs omit internal packet/shader protocol |
| **Resource Pack & Integrations** | Generates versioned pack folders (`assets`, `uui_1_21_x`, `uui_26_2`). Hosting: `default-pack`, `self-host`, `external-pack` (`auto-deploy`: `ItemsAdder\|Nexo\|Oraxen\|None`). **Requires** disabling ItemsAdder `extract_internal_utility_assets` & `text_effects.enabled`, Nexo `import.default_assets`, and Oraxen `generation.default_assets` / `default_configs`. Softdeps: PAPI, IA, Nexo, Oraxen, CraftEngine, ModelEngine, Skript, Geyser, Bungee/Velocity. | `VERIFIED` | `xqedii.dev` (`.../faq/how-to-enable-itemsadderoraxennexo-support`, `.../faq/how-to-enable-bedrock-support`) |
| **Bedrock & Limitations** | Bedrock via `/uui bedrock build` + `/geyser reload` (maps unsupported on Bedrock). Text input max 50 chars; keybinds limited to `W,A,S,D,Q,F,L,1-9`; session edits/drag positions are in-memory only. Exact Java version, Folia, and PacketEvents/ProtocolLib requirements in `plugin.yml` are unknown. | `VERIFIED` (docs) / `UNKNOWN` (`plugin.yml`) | `xqedii.dev` docs; BuiltByBit Dependencies tab gated |
| **Java API** | `UltimateUIAPI.get()`, `UiBuilder`, `UiSession`, thread-safe mutators (auto-dispatch to player thread), `ListLayout` & `scrollBox` CRUD, cursor/input/map/animation methods, 10 Bukkit events (`UltimateUI*Event`). | `VERIFIED` | `xqedii.dev` (`.../api/...`) |

---

## 2. VoidRP-UI (`voidrp-ui-0.4.0-all.jar`, MIT, Paper `1.21`, Kotlin `2.4.20`)

| Area | Finding | Evidence | Source |
|---|---|---|---|
| **BossBar Screen Transport** | Primary HUD/GUI transport uses per-player Adventure `BossBar`s (`BossBarRenderer`: `PAGE_BARS = 2`, `HOVER_BAR = 2`, `CURSOR_BAR = 3`, `BUSY_PAGE = 20000` char warning; `Color.WHITE`, `Overlay.PROGRESS`, `0.0f`). Overrides `white_background.png` & `white_progress.png` (182×5 transparent PNGs in `PackBuilder.build`) to hide vanilla bar visuals. | `VERIFIED` | `voidrp-ui-0.4.0-all.jar` (`BossBarRenderer`, `PackBuilder`) |
| **Glyph Encoding & Zero-Width Reset** | `GlyphEncoder.encode(nodes, centre, lift)` flattens nodes via `Painter.flatten`, emits `Rect`/`CornerPiece`/`GlowPiece`/`Label`/`Sprite` on one `Component` line (`ShadowColor.none()`), and appends `Glyphs.moveBy(centre - pen)` so total advance = 0 and BossBar centering lands at screen center. Power-of-two rect tiles (`RECT_BASE = 57344`, `MAX_EXP = 9`), space offsets (`SPACER_BASE = 592`), 16 alpha layers (`ui_a2`..`ui_a16`, `alpha < 0.0625` skipped). | `VERIFIED` | `voidrp-ui-0.4.0-all.jar` (`GlyphEncoder`, `Painter`, `Glyphs`) |
| **Color-Channel Packing & Shaders** | 24-bit RGB encodes `marker (4 bits) \| qy (10 bits, 0..1023) \| fill (10 bits, RGB 3-4-3)`. Grey (`r == g && g == b`) is reserved for vanilla UI (`GlyphEncoder.isGrey` XORs bit 0). `PackBuilder` builds modern (`pack_format: 63`/`88`, `shaders/core/text.vsh` + `text.fsh` lowering alpha discard to `0.004` when `voidrpShape > 0.5`) and legacy (`rendertype_text.vsh`, `#version 150`). `voidrp_place()` recovers aspect ratio from `ProjMat[0][0]` / `ProjMat[1][1]`. | `VERIFIED` | `voidrp-ui-0.4.0-all.jar` (`GlyphEncoder`, `Shaders`, `PackBuilder`) |
| **Protocol Detection & RP Profiles** | `ClientProtocol.of(player)` uses `PacketEvents` (`getClientVersion(player).getProtocolVersion()`). `VoidRpUiPlugin.wantsLegacy()` routes `protocol < 776` (26.2 threshold) to legacy pack. Without PacketEvents, sends modern pack first and retries legacy on `PlayerResourcePackStatusEvent.Status.FAILED_RELOAD`. | `VERIFIED` | `voidrp-ui-0.4.0-all.jar` (`ClientProtocol`, `VoidRpUiPlugin`) |
| **Input, Calibration & World Mode** | `PacketAim` (PacketEvents `MONITOR` on `PLAYER_ROTATION` / `PLAYER_POSITION_AND_ROTATION`) gives immediate aim updates; falls back to 1/tick polling without PacketEvents. `Pointer` applies smoothing (`1.5`), prediction (`0.5`), and optional shader-interpolated client motion (`MotionCodec` / `GameTime * 24000.0`). `Viewport`/`Screens` (`HEIGHT = 1024`, `SAFE = 1365`, `ask-screen` persisted in `screens.yml`). Optional `ClientPointer` companion mod channels (`voidrp:ui_screen`, `voidrp:ui_input`). Experimental `WorldSurface` (`voidrp.ui.world`) uses `TextDisplay` + 6 `BlockDisplay` walls + ray-plane aim. | `VERIFIED` | `voidrp-ui-0.4.0-all.jar` (`PacketAim`, `Pointer`, `ClientPointer`, `Viewport`, `Screens`, `WorldSurface`) |
| **Pack Hosting & Public API** | Built-in `HttpServer` (`PackServer`, port `8123`) or external `pack.url` / `pack.publish-dir`; merges `plugins/VoidRpUI/pack/` skipping collisions. Public service `VoidRpUi` via `Bukkit.getServicesManager().load(VoidRpUi.class)`. | `VERIFIED` | `voidrp-ui-0.4.0-all.jar` (`PackServer`, `VoidRpUi`) |
| **Key Risks Observed** | (1) Core shader takeover (`text.vsh`/`text.fsh`) collides with other text-shader plugins; (2) `WHITE` BossBar blanking affects all plugins unless `BossBarGuard` filters; (3) `20,000` char BossBar warning on dense pages; (4) `GameTime` / `globals.glsl` effects can trigger `FAILED_RELOAD` on some clients. | `VERIFIED` | `voidrp-ui-0.4.0-all.jar` (`BossBarRenderer`, `BossBarGuard`, `Shaders`) |

---

## 3. CradGacha (`CradGacha-1.0.5.jar`, Paper/Spigot `1.21`)

| Area | Finding | Evidence | Source |
|---|---|---|---|
| **Metadata & Dependencies** | Main: `com.threebstudio.cradgacha.CradGacha`, `api-version: '1.21'`. `softdepend`: `packetevents`, `ItemsAdder`, `Nexo`, `Oraxen`, `CraftEngine`, `MMOItems`, `Vault`, etc. (`BetterModel`/`ModelEngine` detected live via reflection). | `VERIFIED` | `CradGacha-1.0.5.jar` (`plugin.yml`) |
| **World-Space Display Entity UI** | `SpectatorRig` spawns `ArmorStand` camera + catcher, sets `GameMode.SPECTATOR`, sends client-side air bubble, hides nearby players/furniture. `CameraLock` uses PacketEvents `WrapperPlayServerCamera` & `WrapperPlayServerPlayerRotation`; `BodyDouble` spawns client player clone (`ADD_PLAYER`). `PageRenderer` renders `TextDisplay`, `ItemDisplay`, `BlockDisplay` (`Brightness(15,15)`, server lerp + `glide-ticks` 0–3). | `VERIFIED` | `CradGacha-1.0.5.jar` (`SpectatorRig`, `CameraLock`, `BodyDouble`, `PageRenderer`) |
| **Cursor Input & Hit-Testing** | `CursorInput` listens via PacketEvents to `PLAYER_ROTATION` / `PLAYER_POSITION_AND_ROTATION` yaw/pitch deltas; treats non-movement/non-keepalive/non-pong client packets as clicks. `ClickArea` defines 2D bounding boxes (`minX/maxX/minY/maxY`, `priority`, `onHover`/`onUnhover` `AnimationStep`s). | `VERIFIED` | `CradGacha-1.0.5.jar` (`CursorInput`, `ClickArea`, `CursorMenuManager`) |
| **Asset Import & Pack Staging** | `AssetImporter` imports PNG/GIF (`MAX_BYTES = 2MB`, `MAX_FRAMES = 64`), generates provider configs (IA `font_images`, Nexo/Oraxen `glyphs/crad_gacha.yml`, Vanilla `font/default.json` from `0xE100`). `PackInstaller` tracks `.installed.sha1` to avoid overwriting user edits, copies to IA/Nexo/Oraxen (or self-hosts via `HttpServer` `ResourcePackHost` on `8765`), and auto-dispatches `iazip` / `nexo reload all` / `oraxen reload all`. *(Note: NovusUI explicitly forbids auto-executing `/iazip` by default.)* | `VERIFIED` | `CradGacha-1.0.5.jar` (`AssetImporter`, `PackInstaller`, `ResourcePackHost`) |
| **Reusable vs. Domain-Specific** | *Reusable concepts*: Display Entity world-space renderer, `CameraLock`/`SpectatorRig` lifecycle cleanup, SHA-1/hash staging tracker, bounded PNG/GIF importer. *Gacha-specific*: `Crate`, `OpenFlow`, `Rarity`, `Reward`, `TokenStore`, `RevealManager`. | `INFERRED` | `CradGacha-1.0.5.jar` class structure |

---

## 4. MovementUI (`MovementUI-1.1.5.jar`, Kotlin, `api-version: '1.20'`)

| Area | Finding | Evidence | Source |
|---|---|---|---|
| **Metadata & Architecture** | Main: `top.eternal.neyran.movementUI.MovementsMain`, hard `depend: [PlaceholderAPI, BetterHud, ProtocolLib]`. Does NOT render UI itself—exposes cursor state via `PlaceholderHook` / `MovementUI_API` to `BetterHud`. | `VERIFIED` | `MovementUI-1.1.5.jar` (`plugin.yml`, `MovementsMain`, `PlaceholderHook`) |
| **Vehicle-Steer Input Pattern** | Mounts player on `ArmorStand` (`PlayerState.armorStand`), cancels `EntityDismountEvent`, toggles via `F` (`PlayerSwapHandItemsEvent`). `ProtocolListener` intercepts `STEER_VEHICLE` (separate `processMovement_1_21_3` vs `processMovement_legacy` paths) and `HELD_ITEM_SLOT` to step discrete `(x, y, z)` coordinates with `detect-delay` (140ms) and `scroll-detect-delay` (40ms). | `VERIFIED` | `MovementUI-1.1.5.jar` (`ProtocolListener`, `PlayerListener`, `PlayerState`) |
| **Architectural Takeaway** | Demonstrates keyboard/WASD + hotbar-scroll discrete grid navigation as a viable accessibility/fallback input pattern without mouse aim, though mounting on an `ArmorStand` has vehicle/anti-cheat lifecycle risks. | `INFERRED` | `MovementUI-1.1.5.jar` |

---

## 5. ItemsAdder (`ItemsAdder_4.0.18.jar` & Official Docs)

| Area | Finding | Evidence | Source |
|---|---|---|---|
| **Version Mismatch** | Kit docs state production server uses ItemsAdder `5.0.0-beta-8`, whereas `PLUGINS/` contains `ItemsAdder_4.0.18.jar`. | `VERIFIED` | `PROJECT_BRIEF.md` vs `ItemsAdder_4.0.18.jar` |
| **Metadata & Content Schema** | Main: `dev.lone.itemsadder.Main`, `api-version: 1.14`, `load: POSTWORLD`, `depend: [ProtocolLib]`. Content lives in `plugins/ItemsAdder/contents/<namespace>/` with `.yml` configs (`namespace: <ns>`, `font_images` with `path`, `scale_ratio`, `y_position`), `textures/font/`, `textures/item/`, `models/item/`. `/iazip` compiles `assets/minecraft/font/*.json` + shaders + models into `output/generated.zip`. | `VERIFIED` | `ItemsAdder_4.0.18.jar` (`plugin.yml`, `contents/_iainternal/`); `itemsadder.com` docs |
| **Shader & Config Conflicts** | `4.0.18` bundles `internal/shaders/` (`armors`, `armors_emotes`, `emotes`, `text_effects`) with versioned overlays (`legacy`, `1_20_5_plus`, `1_21_2_plus`, `1_21_5`, `1_21_6_plus`, `1_21_6_to_11`, `26_1_plus`, `26_2_plus` targeting `rendertype_text.*` / `text.vsh`). `config.yml` includes `fix_1_21_11_plus_atlas_items_models`, `allow_other_plugins_resourcepacks`, `validate-shader-files`, and hosting modes (`simple_self_host`, `self-host`, `external-host`, `lobfile`, `no-host`). | `VERIFIED` | `ItemsAdder_4.0.18.jar` (`config.yml`, `internal/shaders/`) |
| **Public API & Events** | `dev.lone.itemsadder.api.ItemsAdder` (`areItemsLoaded()`, `isCustomItem()`, `getCustomItem()`, `applyResourcepack(Player)`, `getPackUrl(boolean)`), `FontImageWrapper` (`instance()`, `replaceFontImages()`, `applyPixelsOffset()`, `getWidth()`, `getHeight()`, `internalGetUnicode()`). Events: `ItemsAdderLoadDataEvent`, `ItemsAdderFirstLoadEvent`, `ItemsAdderPackCompressedEvent` (`getEntries()`, `setEntry()`, `setTextEntry()`, `removeEntry()`), `ResourcePackSendEvent`. | `VERIFIED` | `ItemsAdder_4.0.18.jar` (`dev.lone.itemsadder.api.*`) |

---

## 6. Nexo (Official Docs & Public API)

| Area | Finding | Evidence | Source |
|---|---|---|---|
| **External Pack Workflow** | `plugins/Nexo/pack/external_packs/` accepts `.zip` archives or unzipped asset folders and dynamically merges conflicting files (`sounds.json`, `paper.json`), with configurable obfuscation (`NONE`, `SIMPLE`, `FULL`). `/nexo reload` / `/nexo reload pack` rebuilds & merges `external_packs`. | `VERIFIED` | `docs.nexomc.com` |
| **Async Loading & API** | Items load asynchronously: plugins must listen to `NexoItemsLoadedEvent` (not `onEnable()`). `NexoItems.registerUpdateCallback(...)` and `NexoItems.registerExternalItem(...)` support custom item integration. Ultimate UI docs note `import.default_assets: false` may be needed if core shaders/default assets conflict. | `VERIFIED` (Nexo docs) / `PARTIALLY VERIFIED` (exact `NexoReloadEvent` signatures across Nexo builds) | `docs.nexomc.com`, `jd.nexomc.com`, `xqedii.dev` |

---

## 7. CraftEngine (`craft-engine-paper-plugin-26.11.jar` & Official Docs)

| Area | Finding | Evidence | Source |
|---|---|---|---|
| **Metadata & Platform** | `paper-plugin.yml`: `api-version: "1.20"`, `folia-supported: true`, `load: STARTUP`. Maven: `https://repo.momirealms.net/releases/` (`craft-engine-core:26.11`, `craft-engine-bukkit:26.11`). | `VERIFIED` | `craft-engine-paper-plugin-26.11.jar`; `xiao-momi.github.io/craft-engine-wiki/` |
| **Public API & Shaded Adventure** | `net.momirealms.craftengine.bukkit.api`: `CraftEngineImages` (`loadedImages()`, `byId(Key)`), `CraftEngineItems`, `CraftEngineBlocks`, `CraftEngineFurniture`, `BukkitAdaptor`. Core `FontManager`, `Image` (`codepointAt`, `componentAt`, `miniMessageAt`), `OffsetFont`, `PackManager`. Note: `core` shades Adventure under `net.momirealms.craftengine.libraries.adventure.*`, so Paper consumers must use `bukkit.api` `BukkitAdaptor`. | `VERIFIED` | `craft-engine-paper-plugin-26.11.jar` |
| **Pack Extension Points** | `AsyncResourcePackCacheEvent` fires async *before* merging/zipping (`AbstractPackManager`) and exposes `registerExternalResourcePack(Path)` (`.zip` or directory). `AsyncResourcePackGenerateEvent` fires *after* `writePack` writes the output zip. `AsyncResourcePackPrepareEvent` fires per-player; `CraftEngineReloadEvent` fires on reload. | `VERIFIED` | `craft-engine-paper-plugin-26.11.jar` (`net.momirealms.craftengine.bukkit.api.event.*`) |
| **Shader Conflict Behavior** | `AbstractPackManager.updateConflictChecker` checks for duplicate paths across packs; injecting `text.vsh`/`text.fsh` via `AsyncResourcePackCacheEvent` will flag/fail if another CE pack provides those exact core shader paths. | `INFERRED` | `craft-engine-paper-plugin-26.11.jar` (`AbstractPackManager`) |
