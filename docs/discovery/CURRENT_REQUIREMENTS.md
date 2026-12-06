# NovusUI — Current Requirements

**Compiled:** 2026-12-06  
**Compiled by:** `kit-auditor`  
**Source:** Consolidated from all 14 markdown specifications in `NovusUI-Antigravity-Kit`.

---

## 1. Product Goals & Identity

- **Plugin Name:** `NovusUI` (provisional Java package `dev.novus.ui`; do not rename to `NovusGUI`).
- **Primary Command:** `/novusui`
- **Compatibility Alias:** `/novusgui` (must route through the exact same command dispatcher, permissions, and staging-only behavior—e.g., `/novusgui iazip` === `/novusui iazip`).
- **Mission:** Build an original, production-grade Paper UI engine targeting feature parity with Ultimate UI, exceeding it in public API, component model, visual editor, diagnostics, pack compatibility, and runtime performance.
- **Clean-Room Mandate:** All code, shaders, schemas, assets, and editor UI must be original or properly licensed. Never copy Ultimate UI, CradGacha, or VoidRP-UI source code, bytecode, proprietary assets, or layouts.

---

## 2. Non-Negotiable Constraints

| Constraint | Requirement |
|---|---|
| **Server Platform** | Paper `1.21.11` (do not compile against a newer Paper API and assume it runs on `1.21.11`). |
| **Java Runtime** | Java `25` (pinned toolchain). |
| **Hosting & Load** | Pterodactyl; `30–50` peak concurrent players initial load target. |
| **Client Ecosystem** | Minecraft `1.21.11` through `26.3` via ViaVersion; actual client protocol/version must be detected and explicitly tested per version (never assumed from server version). |
| **Vanilla-First Baseline** | Must work on vanilla Minecraft clients with no client mod required. |
| **NMS & PacketEvents** | No NMS in core unless isolated behind a version adapter and justified. `PacketEvents` is optional; plugin must degrade gracefully without it. |
| **Session Isolation & Safety** | Per-player isolated sessions (UUID-keyed). All cleanup paths (disconnect, death, world change, teleport, disable, reload, exceptions) must be idempotent and restore all state. |
| **Threading** | Bukkit/Paper mutations on server thread only; no blocking IO on server thread; no Bukkit API calls from unsafe packet threads; bounded queues, rate limits, immutable packet snapshots. |
| **Dynamic vs. Static** | Dynamic data updates (text, balances, cooldowns, rows, state) must not require server restart or RP rebuild. |
| **Security** | No arbitrary code/JS execution from editor-authored documents. Path traversal prevention (`..`, absolute paths, escaping symlinks), MIME + extension validation, decompression-bomb protection, bounded image dimensions/sizes. |
| **Truthfulness** | All claims must be tagged `SOURCE VERIFIED`, `TEST VERIFIED`, `RUNTIME VERIFIED`, or `PROPOSED`. |

---

## 3. Architecture & Engineering Requirements

- **Gradle Multi-Module Structure (15 modules):** `novusui-api`, `novusui-core`, `novusui-document`, `novusui-layout`, `novusui-render-api`, `novusui-render-screen`, `novusui-render-world`, `novusui-input`, `novusui-animation`, `novusui-pack`, `novusui-integrations`, `novusui-assets`, `novusui-editor`, `novusui-examples`, `novusui-tests`.
- **Dual-Backend POC Gate:** Both backends must consume the same backend-neutral `UiDocument` / `RenderNode` contracts:
  - **POC-A (`novusui-render-screen`):** Screen-space shader/text transport (bossbar layers + custom text shader).
  - **POC-B (`novusui-render-world`):** World-space Display Entity renderer.
  - Production renderer must not be written or locked until POC-A and POC-B are measured and compared.
- **Java-First Public API:** Kotlin allowed internally only if no Kotlin-specific types leak into the Java API. Versioned schemas with migrations.
- **Session Lifecycle:** `CLOSED -> OPENING -> ACTIVE -> SUSPENDED -> CLOSING -> CLOSED` (idempotent transitions).
- **Observability:** `/novusui debug stats|session|cursor|render|pack|protocol|trace`, `/novusui doctor`, CSV/JSON trace export with privacy-safe UUID hashing option.

---

## 4. Compatibility Goals

- **Server:** Paper `1.21.11` (Java `25`).
- **Clients:** Explicit version matrix covering `1.21.11` through `26.3` with ViaVersion protocol detection; separate legacy vs. modern (`26.2+`) shader/pack profiles where required.
- **Pack Providers (all optional, isolated adapters):**
  - **ItemsAdder** (listed as `5.0.0-beta-8` in prompt/brief; `4.0.18` JAR present in `PLUGINS/`).
  - **Nexo** (`plugins/Nexo/pack/external_packs/` directory or ZIP, `PackServerRegistry` / `NexoPackServer`, obfuscation modes `NONE`/`SIMPLE`/`FULL`).
  - **CraftEngine** (`26.11` JAR supplied; inspect official API/events and resource-pack pipeline).
  - **Standalone** fallback when no external provider is selected.
- **Other Optional Integrations:** `PacketEvents`, `ViaVersion`, `PlaceholderAPI`, optional Oraxen adapter.

---

## 5. Resource Pack & Asset Import Requirements

- **Authoritative Pack Rule:** Only one provider owns final pack merge and dispatch. Never send multiple competing server resource packs. If multiple providers are installed, require explicit `pack.provider` config or deterministic documented `auto` selection with startup warning.
- **Namespace Isolation:** Use `novusui` namespace only for NovusUI-owned assets. Logical asset IDs in UI documents (e.g., `shop:shop_bg`), never raw or obfuscated provider paths.
- **No Silent Overwrites:** Never overwrite user files, existing ItemsAdder/Nexo/CraftEngine content, root shared files (`paper.json`, default font, `sounds.json`, `pack.mcmeta`), or generated pack output.
- **Collision Handling:**
  - Namespaced assets: unique namespace avoids conflicts.
  - Shared JSON (`sounds.json`, font providers, `pack.mcmeta`): merge safely or let provider own top-level metadata; detect duplicate glyph codepoints/keys/sound IDs.
  - Shaders: critical collision; require explicit merge strategy + POC, never replace wholesale.
  - Unknown or unowned destination collision: abort that file, report both paths, do not overwrite.
- **Deterministic Builds & Manifests:**
  - Deterministic ZIP ordering and reproducible hashes.
  - **SHA-256 manifest** tracking file hashes, timestamps, source path, destination path, provider, ownership, and schema version (plus SHA-1 verification for Minecraft pack dispatch).
  - **Atomic writes:** stage to temp directory -> validate -> atomic move; rollback on failure.
  - **Dry-run & Rollback:** dry-run preview before staging (`import preview` / stage plan); `/novusui pack rollback <transaction-id>` removes only NovusUI-owned staged files; repeated staging commands must be idempotent.

---

## 6. Admin Workflows

### 6.1 External Image Import & ItemsAdder Staging Workflow (Mandatory)
1. Designer/admin places exported GUI artwork (PNG, plus policy-governed JPEG/WebP, optional bounded GIF frames, or sandboxed SVG) into `plugins/NovusUI/imports/<project>/assets/...`.
2. Admin runs `/novusui import scan <project>` (and optionally `validate` / `preview`) to check dimensions, alpha, file size, formats, duplicates, and path safety.
3. Admin runs `/novusui iazip <project>` (or `/novusgui iazip <project>`).
4. NovusUI validates and atomically stages **only NovusUI-owned content** into `plugins/ItemsAdder/contents/novusui/` using the verified ItemsAdder schema and records a SHA-256 manifest.
5. NovusUI does **NOT** silently execute ItemsAdder's `/iazip` by default (unless a separate explicit opt-in `auto-rebuild` setting is enabled).
6. NovusUI reports added/skipped/collided files, rollback availability, and the exact next command: run `/iazip` manually.
7. Admin manually runs `/iazip` to build and dispatch the final server pack.

### 6.2 Nexo & CraftEngine Staging Workflows
- **Nexo:** `/novusui pack stage nexo <project>` stages a self-contained pack under `plugins/Nexo/pack/external_packs/NovusUI/` (or ZIP) and instructs admin to run the verified Nexo reload command (`/nexo reload all`).
- **CraftEngine:** `/novusui pack stage craftengine <project>` stages via verified CraftEngine 26.11 API/resource structure and instructs admin to run the verified CraftEngine reload command (e.g., `/ce reload all`, pending official doc verification).

### 6.3 Built-in Default UI & In-Game Visual Setup Editor (Owner Requirement)
- **Built-in Default UI:** NovusUI must ship a working built-in default welcome/showcase UI out of the box so admins can test and experience the plugin immediately after installation without authoring JSON first.
- **In-Game Visual Setup Editor (`/novusui setup` / `/novusgui setup`):** Running `/novusui setup` (or `/novusgui setup` alias, plus `/novusui edit <id>`) opens an **In-Game Visual Setup Editor** directly inside the Minecraft server.
- **Feature Parity with Web Editor:** The in-game editor must share the same `UiDocument` v1 schema and provide:
  - Interactive canvas with live preview
  - Component palette (`Panel`, `Text`, `Image`, `Item`, `Button`, `List`, `Scroll`, `InputBox`)
  - Property inspector (position, size, anchors, style, text, asset ID, actions)
  - Drag / resize / move / align tools
  - Save / export directly to `plugins/NovusUI/pages/<id>.json`

### 6.4 Core Admin Command Surface
- `/novusui setup` / `/novusui edit <id>` (aliases `/novusgui setup`, `/novusgui edit <id>`)
- `/novusui open <page> [player]` / `/novusui close [player]` / `/novusui list`
- `/novusui import scan|validate|preview <project>`
- `/novusui iazip [project]` (alias `/novusgui iazip [project]`)
- `/novusui pack stage <itemsadder|nexo|craftengine|standalone> <project>`
- `/novusui pack status|collisions|rollback <transaction-id>`
- `/novusui doctor`, `/novusui reload`, `/novusui debug <stats|session|cursor|render|pack|protocol|trace>`
- Permissions: `novusui.admin`, `novusui.setup`, `novusui.import`, `novusui.pack.stage`, `novusui.debug`, `novusui.use`.
