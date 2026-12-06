# NovusUI — Technical Architecture Review

**Compiled:** 2026-12-06  
**Lead Reviewer:** `arch-reviewer`  
**Baseline Inputs:** `spec/ARCHITECTURE.md`, `CURRENT_REQUIREMENTS.md`, `REFERENCE_AUDIT.md`, `COMPATIBILITY_MATRIX.md`, `RISK_REGISTER.md`

> **Reading Guide:** Every section explicitly separates **CONFIRMED** architecture (locked by `PROJECT_BRIEF.md`, `spec/ARCHITECTURE.md`, and `CURRENT_REQUIREMENTS.md`) from **PROPOSED** architecture (recommended design decisions derived from verified reference audits and compatibility/risk analysis, subject to POC validation or owner sign-off where noted).

---

## 1. Core & Module Structure

### CONFIRMED
- **15-Module Gradle Multi-Module Layout:** `novusui-api`, `novusui-core`, `novusui-document`, `novusui-layout`, `novusui-render-api`, `novusui-render-screen`, `novusui-render-world`, `novusui-input`, `novusui-animation`, `novusui-pack`, `novusui-integrations`, `novusui-assets`, `novusui-editor`, `novusui-examples`, `novusui-tests`.
- **Platform & Toolchain:** Paper `1.21.11` API baseline (no `26.x`-only APIs), Java `25`, Pterodactyl hosting, `30–50` peak concurrent players.
- **Session Lifecycle State Machine:** UUID-isolated `UiSession` with idempotent transitions `CLOSED -> OPENING -> ACTIVE -> SUSPENDED -> CLOSING -> CLOSED`. Disconnect, death, world change, teleport, plugin disable, reload, and exceptions must safely close and restore all player state.
- **Threading:** Bukkit/Paper API mutations on server thread only; packet callbacks copy immutable snapshots; pack/image processing runs async with atomic publish; bounded queues and per-player rate limits.
- **Diagnostics:** `/novusui debug stats|session|cursor|render|pack|protocol|trace`, `/novusui doctor`, CSV/JSON trace export with optional UUID hashing.

### PROPOSED
- **Command & Alias Dispatcher (`novusui-core`):** Single `NovusCommandDispatcher` handling both `/novusui` and `/novusgui` aliases identically (including `/novusgui iazip` -> `/novusui iazip`).
- **Session Watchdog & Cleanup Registry:** Register a `CleanupAction` stack per `UiSession` (e.g., restore hidden BossBars, despawn Display Entities, reset camera/gamemode if world-mode used) executed deterministically in `CLOSING` and `onDisable()`.
- **Bounded Event Loop for 30–50 Players:** Run per-session dirty-check & animation tick on a scheduled server-thread coordinator with configurable max update rate (default 10–20 Hz for HUDs, 20 Hz max for active cursor GUIs) and per-player packet byte accounting.

---

## 2. Rendering Architecture

### CONFIRMED
- **Dual-Backend POC Gate:** Production renderer must NOT be locked until two small independent POCs are built and benchmarked behind `novusui-render-api`:
  - **POC-A (`novusui-render-screen`):** Screen-space shader + text/BossBar transport (inspired by VoidRP-UI's concept, re-derived cleanly).
  - **POC-B (`novusui-render-world`):** World-space Display Entity renderer (inspired by CradGacha's `TextDisplay`/`ItemDisplay`/`BlockDisplay` concept, without making Spectator camera rig a hard dependency for screen UI).
- **Retained Scene & Diffing:** Backend-neutral `RenderNode` tree (`rect`, `glyph run`, `sprite`, `item icon`, `clip`, `transform`, `layer`) with stable component IDs, frame diffing, dirty-component updates, and separate channels/layers for static page, dynamic content, hover/tooltip, cursor, and animation.

### PROPOSED
- **POC-A (`novusui-render-screen`) Design:**
  - **BossBar Channel Partitioning:** Split into dedicated Adventure `BossBar` layers (e.g., static/page, dynamic/text, hover/tooltip, cursor) so cursor/hover updates never retransmit static page glyphs. Enforce a strict per-bar character budget (well below `voidrp-ui`'s `20,000`-char warning threshold) and skip invisible/zero-alpha nodes.
  - **Clean-Room Shader & Encoding:** Independently derive a 24-bit RGB metadata channel packing (position/layer/marker + grey-collision avoidance) and zero-width BossBar advance reset (`moveBy(centre - pen)`). Keep baseline shaders minimal—do **not** require `GameTime` / `globals.glsl` in the mandatory baseline shader so clients with strict shader setups or Iris/OptiFine don't fail pack reload.
  - **Foreign BossBar Protection:** When `PacketEvents` is present, use a `Play.Server.BOSS_BAR` guard to suppress/demote foreign BossBars only while a full-screen NovusUI GUI is open (restoring them on `CLOSING`). Address `WHITE` BossBar texture blanking explicitly (see `OPEN_QUESTIONS.md`).
- **POC-B (`novusui-render-world`) Design:**
  - Render `UiDocument` panels onto `TextDisplay`/`ItemDisplay`/`BlockDisplay` entities visible per-player, using ray-plane intersection (`eye` + `lookDirection`) for pointer hit-testing without requiring `GameMode.SPECTATOR` by default. Reserve camera-lock mode strictly as an opt-in world-UI presentation flag.

---

## 3. Input & Pointer System

### CONFIRMED
- **Vanilla-First:** Look-driven virtual pointer (`PointerState` in normalized canvas coordinates) with no client mod required.
- **Event Set:** `MOVE`, `PRESS`, `RELEASE`, `SCROLL`, `KEY`, `TEXT`, `FOCUS`, `WINDOW`.
- **Hit-Testing:** Single source of truth—hit-test against layout output, not separate hardcoded hitboxes.
- **Safety:** Never fight client rotation by resetting yaw/pitch every tick; track actual packet/read intervals; debounce and rate-limit clicks; support raw (unsmoothed) mode and keyboard navigation.

### PROPOSED
- **Tiered Aim Source:**
  1. **Primary (when PacketEvents present):** `MONITOR` listener on `PLAYER_ROTATION` and `PLAYER_POSITION_AND_ROTATION` writing immutable `(yaw, pitch, timestampNanos)` into a per-player lock-free atomic slot.
  2. **Fallback (no PacketEvents):** Server-thread tick polling with optional velocity interpolation.
- **Discrete Accessibility / Keyboard Navigation:** Incorporate `MovementUI`'s discrete grid-stepping concept (without requiring `ArmorStand` mounting as baseline) via hotbar slot scroll (`HELD_ITEM_SLOT`), `F` (`PlayerSwapHandItemsEvent`), `Q` (drop), and `Shift` modifiers so players can navigate focusable elements without fine mouse aim.
- **Text Input Strategy:** Support `input` elements with character caps and validation filters (`any`, `digits`, `signed-digits`, `decimal`), using Anvil/Sign/Chat/Dialog fallback strategies cleanly isolated behind an `InputPromptAdapter` until a native screen-input mechanism is verified.
- **Viewport & Aspect Calibration:** Default to a `4:3` central safe band inside a virtual canvas (e.g., `1920×1080` or `1024`-height normalized space) with per-player UUID-persisted aspect/sensitivity calibration (`/novusui sensitivity`, `/novusui calibrate`).

---

## 4. UI Document Model, Layout & Animation

### CONFIRMED
- **Document Model (`novusui-document`):** Versioned JSON/YAML schema shared between server runtime and web editor (no hidden editor-only semantics). Supports `UiDocument`, `UiPage`, `UiComponent`, `UiAction` (allow-listed actions only; no arbitrary JS), and schema migrations.
- **Dynamic Data:** Text, PAPI placeholders, balances, cooldowns, list rows, and visibility update at runtime without server restart or RP rebuild.
- **Layout (`novusui-layout`):** Constraints, flex/row/column/grid, anchors, responsive breakpoints, clipping, and scroll.
- **Animation (`novusui-animation`):** Timelines, keyframes, easing functions, transitions, and reduced-motion accessibility handling.

### PROPOSED
- **Component & Parity Model (informed by Ultimate UI):**
  - Core primitives: `panel`/`box` (solid/textured, rounded, outline), `text` (Adventure MiniMessage + hex + custom font + `%player_head%`), `image` (logical `asset:` ID, static or sprite-sheet/animated), `item` (vanilla + provider-prefixed `ia:`/`nexo:`/`ce:`/`oraxen:` + player slot), `input`, `scroll_container` (vertical/horizontal/both, smooth scroll, live filter binding), `list_container` (auto-flow grid/row/column with sort & wrapping).
  - Reusable templates/components with typed `${param}` substitution and conditional visibility (`placeholder`, `permission`).
- **Placeholder Evaluation Budget:** Evaluate PAPI placeholders on the server thread on a per-element configurable interval (default `10–20` ticks, never `1` tick by default) with string-equality diffing before marking a `RenderNode` dirty.

---

## 5. Asset Pipeline & Resource Pack Providers

### CONFIRMED
- **Logical Asset IDs:** Documents reference logical IDs (`shop:shop_bg`), never raw or obfuscated provider paths.
- **Admin Import & Staging Workflow:**
  - Place artwork in `plugins/NovusUI/imports/<project>/assets/...`.
  - `/novusui import scan|validate|preview <project>` checks dimensions, alpha, file size, magic bytes/MIME, path traversal (`..`, absolute paths, symlink escapes), decompression bombs, and duplicates.
  - `/novusui iazip <project>` (alias `/novusgui iazip <project>`) validates and atomically stages **only** `novusui`-owned files into `plugins/ItemsAdder/contents/novusui/`, writes a **SHA-256 manifest**, and instructs the admin to run `/iazip` manually (no silent auto-`/iazip` by default).
  - `/novusui pack stage <itemsadder|nexo|craftengine|standalone> <project>` and `/novusui pack rollback <transaction-id>` (idempotent, atomic temp-dir staging, no silent overwrites).
- **Authoritative Pack Rule:** Only one provider owns final pack merge and dispatch. Never send two competing server resource packs.

### PROPOSED
- **`ResourcePackProviderAdapter` SPI (`novusui-pack` / `novusui-integrations`):**
  - **ItemsAdder Adapter:** Stage into `plugins/ItemsAdder/contents/novusui/` (`font_images` YAML + `textures/font/`). Check for `ItemsAdder` `4.0.18` vs `5.x` schema compatibility and warn in `/novusui doctor` if `text_effects` or `_iainternal` shaders collide with NovusUI's `core/text.*`.
  - **Nexo Adapter:** Stage self-contained pack into `plugins/Nexo/pack/external_packs/NovusUI/` (or `.zip`); instruct admin to run `/nexo reload all`. Listen to `NexoItemsLoadedEvent` for item resolution.
  - **CraftEngine Adapter:** Prefer CraftEngine `26.11`'s `AsyncResourcePackCacheEvent.registerExternalResourcePack(Path)` for in-memory/cache-stage injection (or documented folder staging + `/ce reload all`). Use `CraftEngineImages` + `BukkitAdaptor` (never CraftEngine's shaded `libraries.adventure` types). Surface `AbstractPackManager.updateConflictChecker` shader collisions cleanly.
  - **Standalone Adapter:** Deterministic ZIP builder + optional built-in `HttpServer` (disabled automatically whenever an external provider is active) + `SHA-1` hash for MC server RP dispatch.

---

## 6. Protocol Compatibility (`1.21.11` – `26.3`)

### CONFIRMED
- Compile strictly against Paper `1.21.11` API on Java `25`.
- `PacketEvents` and `ViaVersion` are optional (`SOFT_OPTIONAL`); degrade gracefully if absent.
- Explicit per-version testing across `1.21.11` through `26.3`—never assume client behavior from server version.

### PROPOSED
- **Protocol Detection & Fallback Chain:**
  1. Defer `PacketEvents` `getClientVersion(player)` / `Via.getAPI().getPlayerVersion(uuid)` lookup until `PlayerJoinEvent` (avoids the documented ViaVersion early-login race).
  2. If neither is present, serve the primary pack profile and fall back on `PlayerResourcePackStatusEvent.Status.FAILED_RELOAD`.
- **Multi-Overlay `pack.mcmeta` (`min_format` / `max_format`):**
  - Never emit `supported_formats` (forbidden when range starts at `>= 65`).
  - Maintain distinct versioned shader overlays:
    - `75` (`1.21.11`): `shaders/core/text.*` + `text_background.*` (`#ifdef IS_GUI`).
    - `84`–`88` (`26.1`–`26.2`): Adjusted color thresholds for `26.1`'s unshaded 1×1 UI lightmap and `26.2`'s `seeThrough`/`nameTag` render phase split.
    - `97` (`26.3`): Shaderc-compliant GLSL (`#include` instead of `#moj_import`, explicit `layout(location = N)` on all `in`/`out` variables).

---

## 7. Public API & Extension System

### CONFIRMED
- **Java-First Public API (`novusui-api`):** Semantic versioning; Kotlin (if used internally) must never leak Kotlin types into `novusui-api`. Downstream plugins must never need to shade or depend on NovusUI internals.
- **Entry Point:** `NovusUIProvider.get()` (via Bukkit `ServicesManager`), exposing `UiDocument`, `UiSession`, `UiPage`, `UiComponent`, `UiAction`, `UiContext`, builder + JSON/YAML loaders, and typed Bukkit events.

### PROPOSED
- **Extension SPI:**
  - `ComponentFactory` / `CustomWidgetRenderer` for third-party plugins to register custom components compiling to `RenderNode`s.
  - `ActionHandler` registry for safe, named server-side actions referenced from editor-authored JSON/YAML.
  - `AssetProvider` & `ItemProvider` SPIs so `ItemsAdder`, `Nexo`, `CraftEngine`, `Oraxen`, and `PlaceholderAPI` adapters plug in cleanly without core coupling.
- **Thread-Safe API Mutators:** Public `UiSession` / `UiPage` mutation methods should auto-marshal async callers onto the server thread (similar to `UltimateUIAPI`) while returning `CompletableFuture` or synchronous handles clearly documented in Javadoc.
