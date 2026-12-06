# NovusUI — Open Questions Requiring Owner Decisions

**Compiled:** 2026-12-06  
**Lead Reviewer:** `arch-reviewer`  

> **Scope Rule:** This document lists **only** decisions that genuinely require project owner input. Already-decided requirements (`NovusUI` name, `/novusui` + `/novusgui` alias, Paper `1.21.11` + Java `25`, ItemsAdder pack authority, manual `/iazip` workflow, Dual-POC gate, and clean-room mandate) are **not** re-asked here.

---

## Resolved Decisions (Owner Approved — 2026-12-06)

| ID | Priority | Decision | Approved Choice |
| :--- | :--- | :--- | :--- |
| **OQ-1** | P0 | Live ItemsAdder version & `text_effects` shader collision policy | Server runs **ItemsAdder `5.0.0-beta-8`**. Never auto-overwrite IA files; `/novusui doctor` & `/novusui iazip` detect collisions, guide admin to disable IA `text_effects` or test clean shader-merge during POC-A. |
| **OQ-2** | P0 | Guaranteed v1.0 client versions (ViaVersion) | Officially support **`1.21.11–26.2`** at v1.0; mark **`26.3` (Shaderc)** experimental until verified on live 26.3 clients in POC-A. |
| **OQ-3** | P0 | `BossBar.Color.WHITE` blanking & foreign BossBar suppression (POC-A) | Approved: reserve `BossBar.Color.WHITE` for NovusUI (blank bar sprites) and temporarily suppress foreign BossBars only while full-screen GUI is active. |
| **OQ-4** | P1 | v1.0 parity scope vs v1.1+ deferrals | Focused **Core v1.0** (GUIs, HUDs, Cursor/Scroll/Drag/Input, `panel`/`text`/`image`/`item`/`list`/`scroll`, Keyframe Animations, PAPI/IA/Nexo/CE, Web Editor, Diagnostics). Defer Minimap, 3D Skin Mannequin, ModelEngine, and custom Scripting to **v1.1+**. |
| **OQ-5** | P1 | In-World UI (`novusui-render-world`) priority | **Experimental / opt-in** in v1.0 (used for POC-B comparison and simple world panels); Screen-Space UI is primary. |
| **OQ-6** | P1 | Web Visual Editor hosting & deployment model | Include **token-authenticated live preview bridge** (using a dedicated secondary Pterodactyl port) + Web Editor bundle workflow in **v1.0**. |
| **OQ-7** | P1 | Bedrock / Geyser v1.0 scope | **Out of scope** for v1.0 (detect Floodgate/Geyser players and skip shader-based HUD/GUI gracefully). |
| **OQ-8** | P1 | Default bundled font & starter assets | Bundle 1 **SIL OFL** open-source font (with full `LICENSE`) + original NovusUI-authored geometric/pixel UI & cursor sprites. |
| **OQ-9** | P2 | Optional companion client mod | Keep `InputSource` interface mod-ready in architecture, defer actual Fabric/NeoForge mod to post-v1.0 (`100%` vanilla in v1.0). |
| **OQ-10** | P2 | Public Maven coordinates & package | Locked to **`dev.novus.ui`** (`dev.novus.ui:novusui-api`). |

---

## P0 — Blocking (Must Decide Before Production Implementation / Pack Staging)

### OQ-1: Production ItemsAdder Version & Core Shader Collision Policy
- **Decision Needed:** Confirm the exact ItemsAdder version running on the production server (`5.0.0-beta-8` as stated in `PROJECT_BRIEF.md` vs `4.0.18` provided in `PLUGINS/`), and approve the policy if ItemsAdder's `text_effects` (`assets/minecraft/shaders/core/text.*`) collides with NovusUI's screen-space shader.
- **Why It Matters:** `ItemsAdder_4.0.18.jar` bundles `internal/shaders/text_effects/` targeting `1_21_6_to_11`, `26_1_plus`, and `26_2_plus`. Ultimate UI's own docs require disabling `text_effects.enabled` and `extract_internal_utility_assets` in ItemsAdder. NovusUI must never silently overwrite ItemsAdder shaders.
- **What Changes:** `ItemsAdderPackAdapter` schema validation, `pack stage` collision behavior, and whether POC-A can use core text shaders on the live server.
- **Options:**
  1. Confirm live IA version, and allow NovusUI docs/`/novusui doctor` to instruct admins to disable IA `text_effects` (or merge cleanly via a documented shader-merge adapter) if screen-space shaders are used.
  2. Keep IA `text_effects` untouched and require a compatible shader-merge strategy or prefer POC-B (Display Entities) if shader merging proves fragile.
- **Recommended Default:** Verify live IA version first; adopt Option 1 (never auto-overwrite, detect collision in `/novusui doctor`, and test shader merge vs disabling `text_effects` during POC-A).
- **Reversibility:** High before v1.0 release; medium once server packs are deployed to players.
- **Consequences:** Delaying this blocks `ItemsAdderPackAdapter` finalization and POC-A live-server testing.

### OQ-2: Exact Guaranteed Client Version Matrix (`1.21.11` vs `1.21.11`–`26.3`)
- **Decision Needed:** Confirm which Minecraft client versions via ViaVersion are **guaranteed supported at v1.0 launch** (`1.21.11` only, `1.21.11–26.2`, or full `1.21.11–26.3`).
- **Why It Matters:** `1.21.11` (`pack_format 75`), `26.1–26.2` (`84–88`, unshaded UI lightmap & `seeThrough` render phase split), and `26.3` (`97.1`, mandatory Shaderc `#include` + `layout(location = ...)`) each require separate shader overlays and real-client verification.
- **What Changes:** Number of shader overlays in `novusui-pack`, `pack.mcmeta` `min_format`/`max_format` range, and the v1.0 QA/test matrix.
- **Options:**
  1. Guarantee `1.21.11` + `26.1–26.2` at v1.0; mark `26.3` experimental until Shaderc overlay is tested on live 26.3 clients.
  2. Guarantee full `1.21.11–26.3` at v1.0 (requires building and testing the `26.3` Shaderc overlay before v1.0 release).
- **Recommended Default:** Option 2 if `26.3` test clients are available during POC-A; otherwise Option 1 for v1.0 with `26.3` gated behind real-client verification.
- **Reversibility:** High (overlays can be added incrementally in minor releases).
- **Consequences:** Shipping an untested `26.3` shader causes `FAILED_RELOAD` for `26.3` ViaVersion clients.

### OQ-3: `WHITE` BossBar Texture Blanking & Foreign BossBar Suppression (POC-A)
- **Decision Needed:** Approve whether NovusUI's screen-space renderer (POC-A) may blank vanilla `BossBar.Color.WHITE` (`white_background.png` / `white_progress.png`) server-wide and suppress/demote foreign BossBars while a full-screen NovusUI GUI is open.
- **Why It Matters:** `voidrp-ui` demonstrates that BossBar-based screen UI requires hiding the vanilla bar texture; blanking `WHITE` affects any other plugin on the server that uses `BossBar.Color.WHITE`.
- **What Changes:** `novusui-render-screen` transport design and `PacketEvents` `BossBarGuard` behavior.
- **Options:**
  1. Reserve `BossBar.Color.WHITE` for NovusUI (blank its bar sprites in RP) and restore/allow other BossBar colors (`BLUE`, `GREEN`, `RED`, `PURPLE`, `YELLOW`, `PINK`).
  2. Investigate alternative non-blanking sprite/shader tricks during POC-A, or fall back to POC-B if `WHITE` BossBar reservation conflicts with existing server plugins.
- **Recommended Default:** Option 1 (reserve `WHITE` for NovusUI, filter foreign BossBars only while full-screen GUI is active), validated in POC-A.
- **Reversibility:** High during POC-A; low after server pack & plugin integrations depend on it.
- **Consequences:** Other plugins using `BossBar.Color.WHITE` would render invisible bars unless switched to another BossBar color.

---

## P1 — Important (Decide Before Feature Freeze / M2+)

### OQ-4: v1.0 Parity Scope for Advanced Ultimate UI Features
- **Decision Needed:** Confirm which Ultimate UI v1.4.9 features are **mandatory for v1.0** vs **deferred to v1.1+**: specifically (a) Minimap / World Map + Waypoints, (b) 3D Player Skin Mannequins (`type: skin`), (c) ModelEngine 3D Models (`type: model`), and (d) `.uui`-style custom scripting language.
- **Why It Matters:** `Ultimate UI` has 100 doc pages covering all of these, but building minimap tile renderers, 3D mannequin rigs, and a custom scripting VM in v1.0 dramatically increases scope and security surface.
- **What Changes:** `novusui-document` schema, `novusui-integrations`, and milestone schedule.
- **Options:**
  1. **Focused v1.0 Core:** Full-screen GUIs, HUDs, Cursor/Scroll/Drag/Input, `panel`/`text`/`image`/`item`/`list`/`scroll`, Keyframe Animations, PAPI/IA/Nexo/CE, Web Editor, Diagnostics; defer Minimap, 3D Skin Mannequin, ModelEngine, and custom scripting to v1.1+.
  2. **Full Parity v1.0:** Include all four in v1.0.
- **Recommended Default:** Option 1 (Focused v1.0 Core), while keeping `novusui-document` and `ComponentFactory` extensible for v1.1+ additions.
- **Reversibility:** High (additive features in v1.1+).
- **Consequences:** Choosing Option 2 significantly delays v1.0 delivery and increases testing surface.

### OQ-5: In-World UI Backend (`novusui-render-world`) Priority
- **Decision Needed:** Should in-world UI (floating Display Entity panels) be an **experimental/secondary mode** or a **first-class v1.0 supported mode**?
- **Why It Matters:** `spec/ARCHITECTURE.md` recommends keeping `novusui-render-world` experimental until POC-B passes, because world-space occlusion, lighting, and camera/movement interactions are harder to guarantee across 30–50 players.
- **What Changes:** Scope of `novusui-render-world` after POC-B benchmarking.
- **Options:**
  1. Experimental backend in v1.0 (used for POC-B comparison and opt-in world panels).
  2. First-class v1.0 mode with full parity to screen UI.
- **Recommended Default:** Option 1.
- **Reversibility:** High.
- **Consequences:** Option 2 doubles rendering QA effort across every widget and animation.

### OQ-6: Web Visual Editor Hosting & Deployment Model
- **Decision Needed:** How should `novusui-editor` be hosted and accessed by server admins?
- **Why It Matters:** `PROJECT_BRIEF.md` and `spec/ARCHITECTURE.md` forbid embedding an unauthenticated browser/editor server inside `novusui-core` on public interfaces.
- **What Changes:** Packaging and auth design of `novusui-editor`.
- **Options:**
  1. Standalone static web app (hosted locally or on a private admin origin) that imports/exports NovusUI JSON bundles and assets, with no live server port required.
  2. Optional authenticated preview bridge (localhost-bound or token-authenticated) + standalone web app.
- **Recommended Default:** Option 1 for v1.0 (bundle import/export + `/novusui reload`), adding Option 2 only after security review.
- **Reversibility:** High.
- **Consequences:** Option 1 eliminates remote-code/CSRF/Pterodactyl port-exposure risks in v1.0.

### OQ-7: Bedrock / Geyser Support Scope
- **Decision Needed:** Are Bedrock clients (via Geyser/Floodgate) in scope for v1.0, or explicitly unsupported?
- **Why It Matters:** Bedrock clients cannot execute Java GLSL core shaders (`text.vsh`/`text.fsh`), and even Ultimate UI requires separate `/uui bedrock build` + `/geyser reload` while lacking map support.
- **What Changes:** `novusui-integrations` (Floodgate detection) and fallback UI behavior.
- **Options:**
  1. Out of scope for v1.0: detect Bedrock/Floodgate players if present and fail gracefully (skip custom HUD/GUI or log/notify cleanly without breaking their client).
  2. Provide a basic Chest/Form fallback for Bedrock in v1.0.
- **Recommended Default:** Option 1 for v1.0.
- **Reversibility:** High.
- **Consequences:** Bedrock players will not see custom shader-based UIs in v1.0 under Option 1.

### OQ-8: Default Bundled Font License & Original Starter Assets
- **Decision Needed:** Approve the open-source font family (e.g., SIL OFL-licensed pixel/clean UI font) and original starter theme assets to bundle with NovusUI.
- **Why It Matters:** Clean-room rules prohibit bundling Inter (unless license/attribution is verified) or any competitor/proprietary textures.
- **What Changes:** `novusui-pack` default font atlas and starter example project.
- **Options:**
  1. Bundle an explicitly verified SIL OFL / Apache-2.0 font + original NovusUI-authored geometric/pixel UI sprites.
  2. Rely on Minecraft's built-in `default` font only until admin imports custom fonts.
- **Recommended Default:** Option 1 (ship 1 clean SIL OFL font + minimal original cursor/panel sprites).
- **Reversibility:** High.
- **Consequences:** Option 2 makes out-of-the-box examples look less polished.

---

## P2 — Optional (Can Be Decided Later)

### OQ-9: Optional Companion Client Mod (Post-v1.0)
- **Decision Needed:** Should NovusUI reserve a plugin-channel protocol for a future optional Fabric/NeoForge companion mod (for raw mouse/keyboard/clipboard input, similar to `voidrp-client-info`), or explicitly exclude client mods long-term?
- **Recommended Default:** Keep `InputSource` interface mod-ready, but defer any companion mod to post-v1.0.
- **Reversibility:** High.

### OQ-10: Final Public Maven Coordinates & Package Name
- **Decision Needed:** Confirm whether `dev.novus.ui` (provisional in `README_FIRST.md`) is the final Maven groupId / Java package for `novusui-api`.
- **Recommended Default:** `dev.novus.ui` (`dev.novus.ui:novusui-api`).
- **Reversibility:** Low once `novusui-api` v1.0.0 is published to external developers.
