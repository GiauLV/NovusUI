# NovusUI — Project Inventory (NovusUI-Antigravity-Kit)

**Audit date:** 2026-12-06  
**Audited by:** `kit-auditor`  
**Kit root:** `d:\novusmc\dataall036\NovusUI_kit_extracted\NovusUI-Antigravity-Kit\`  
**Truth label:** All file paths, byte sizes, and contents below are **SOURCE VERIFIED** from direct inspection of the kit directory and its markdown files. JAR contents were NOT decompiled in this pass (only filenames and exact byte sizes are recorded here).

---

## 1. Complete File Inventory

### 1.1 Markdown / Specification Files (14 files — all read)

| # | Relative Path | Size (bytes) | Purpose | Read Status |
|---|---|---:|---|---|
| 1 | `README_FIRST.md` | 1,851 | Handoff entry point: codename, reading order, target server environment, provisional naming (`NovusUI` / `dev.novus.ui`), truth labels. | **Read** |
| 2 | `PROJECT_BRIEF.md` | 3,093 | Mission, IP/clean-room boundary, deployment constraints, 10 product principles, initial scope vs. non-scope. | **Read** |
| 3 | `ANTIGRAVITY_MASTER_PROMPT.md` | 9,698 | Binding execution prompt: mandatory first actions, non-negotiable constraints, architecture/implementation rules, SWARM protocol, milestones M0–M7, stop conditions, owner requirements (commands, reference JARs, Ultimate UI research, ItemsAdder/Nexo/CraftEngine workflows, provider safety). | **Read** |
| 4 | `spec/ARCHITECTURE.md` | 9,020 | Dual-backend rendering strategy (POC-A screen-space shader/text vs. POC-B world-space Display Entity), 15-module Gradle layout, session lifecycle state machine, threading rules, RP design, renderer/input/editor/API/observability contracts. | **Read** |
| 5 | `spec/FEATURE_MATRIX.md` | 2,599 | P0/P1/P2 feature matrix across Runtime, Rendering, Layout, Input, Widgets, Animation, Data, Pack, Editor, API, Ops, Compatibility, and Performance with acceptance targets. | **Read** |
| 6 | `spec/REFERENCE_FINDINGS.md` | 4,095 | Source-grounded findings for Ultimate UI (v1.4.9), VoidRP-UI 0.4.0 JAR + public internals doc, CradGacha 1.0.5 JAR, and architectural conclusions. | **Read** |
| 7 | `swarm/SWARM_PLAN.md` | 6,268 | 8-worker + 1-orchestrator concurrency plan, directory ownership, task breakdowns, orchestrator duties, execution waves 0–3. | **Read** |
| 8 | `swarm/TASK_BOARD.md` | 2,753 | Initial task board (`NUI-001` through `NUI-028`), all currently `TODO`, plus Definition of Done. | **Read** |
| 9 | `docs/OPEN_QUESTIONS.md` | 1,285 | 8 explicit unresolved decisions (Maven coords, client versions, optional companion mod, Web Editor hosting, Ultimate UI parity, world UI status, pack authority, font licensing). | **Read** |
| 10 | `docs/STATUS.md` | 1,618 | Pre-implementation status (`HANDOFF KIT PREPARED`), verified inputs, research limitations, unverified items, next action. | **Read** |
| 11 | `docs/REFERENCE_DEEP_AUDIT.md` | 11,670 | Detailed static audit notes for Ultimate UI, CradGacha 1.0.5, VoidRP-UI 0.4.0, CraftEngine 26.11, plus Nexo/ItemsAdder/CraftEngine integration targets and multi-provider policy. | **Read** |
| 12 | `docs/ASSET_IMPORT_AND_PACK_WORKFLOW.md` | 6,155 | Admin image import + staging UX, `/novusui` & `/novusgui` command contract, permissions, `ResourcePackProviderAdapter` interface, provider-specific staging, security/transactional safety, logical `asset:` YAML usage, acceptance tests. | **Read** |
| 13 | `docs/ULTIMATE_UI_PARITY_AUDIT.md` | 1,947 | Parity audit checklist and dependency classification rules (`HARD_REQUIRED`, `SOFT_OPTIONAL`, `FEATURE_REQUIRED`, `PROVIDER`, `CLIENT_OPTIONAL`); marks audit incomplete pending JS-enabled browser inspection. | **Read** |
| 14 | `docs/CRAFTENGINE_NEXO_ITEMSADDER_ADAPTERS.md` | 2,504 | Adapter isolation rules and conflict/merge strategy for CraftEngine, Nexo, ItemsAdder, and shared vanilla files (`shaders`, `font`, `sounds.json`, `pack.mcmeta`). | **Read** |

### 1.2 Binary JARs in `PLUGINS/` (5 files — not decompiled in this pass)

| # | Relative Path | Size (bytes) | Audit Status in Kit Docs | Notes |
|---|---|---:|---|---|
| 1 | `PLUGINS/CradGacha-1.0.5.jar` | 4,609,311 | Metadata/classes summarized in `REFERENCE_FINDINGS.md` & `REFERENCE_DEEP_AUDIT.md` | Listed in `ANTIGRAVITY_MASTER_PROMPT.md` & `NUI-022` for static audit. |
| 2 | `PLUGINS/craft-engine-paper-plugin-26.11.jar` | 11,573,936 | Metadata/API classes summarized in `REFERENCE_DEEP_AUDIT.md` | Listed in `ANTIGRAVITY_MASTER_PROMPT.md` & `NUI-022` for static audit + official docs check. |
| 3 | `PLUGINS/ItemsAdder_4.0.18.jar` | 4,722,070 | **Not mentioned in kit docs** | Kit docs reference ItemsAdder `5.0.0-beta-8`, whereas `PLUGINS/` contains `4.0.18`. |
| 4 | `PLUGINS/MovementUI-1.1.5.jar` | 66,970 | **Not mentioned in kit docs** | Present in `PLUGINS/` but omitted from `REFERENCE_DEEP_AUDIT.md`, `STATUS.md`, `ANTIGRAVITY_MASTER_PROMPT.md`, and `TASK_BOARD.md`. |
| 5 | `PLUGINS/voidrp-ui-0.4.0-all.jar` | 1,400,599 | Metadata/classes summarized in `REFERENCE_FINDINGS.md` & `REFERENCE_DEEP_AUDIT.md` | Listed in `ANTIGRAVITY_MASTER_PROMPT.md` & `NUI-022` for static audit. |

---

## 2. Important Decisions Already Established

1. **Identity & Commands:** Official plugin name is `NovusUI`, provisional Java package `dev.novus.ui`. Primary command `/novusui`, compatibility alias `/novusgui` (same dispatcher and permissions).
2. **Runtime Target:** Paper `1.21.11`, Java `25`, Pterodactyl hosting, `30–50` peak concurrent players.
3. **Clean-Room Rule:** Original code, assets, shaders, schemas, and editor UI only. Never copy or decompile competitor UIs (Ultimate UI, CradGacha, VoidRP-UI) into implementation.
4. **Vanilla-First Baseline:** No client mod required for baseline rendering or look-driven pointer.
5. **Dual-POC Gate Before Production Renderer:** Must build and compare POC-A (screen-space shader/text via bossbar) and POC-B (world-space Display Entity) before selecting the production renderer.
6. **Java-First Public API:** Kotlin allowed internally only if Kotlin types do not leak into Java API.
7. **Multi-Module Gradle Architecture:** 15 modules (`novusui-api`, `novusui-core`, `novusui-document`, `novusui-layout`, `novusui-render-api`, `novusui-render-screen`, `novusui-render-world`, `novusui-input`, `novusui-animation`, `novusui-pack`, `novusui-integrations`, `novusui-assets`, `novusui-editor`, `novusui-examples`, `novusui-tests`).
8. **Dynamic vs. Static Separation:** Dynamic UI data (text, balances, rows, cooldowns) must never require a server restart or RP rebuild.
9. **Two-Step ItemsAdder Workflow:** `/novusui iazip <project>` (and `/novusgui iazip <project>`) stages only NovusUI-owned files into `plugins/ItemsAdder/contents/novusui/`; admin manually runs `/iazip`. No silent auto-execution of `/iazip` by default.
10. **Single Authoritative Pack Provider:** ItemsAdder, Nexo, CraftEngine, and PacketEvents are optional adapters. Never send two competing server resource packs.
11. **Logical Asset IDs:** UI documents reference logical IDs (e.g., `shop:shop_bg`), never provider-specific or obfuscated final paths.

---

## 3. Conflicts & Inconsistencies Between Documents

1. **Duplicate Worker ID (`SWARM-02`) in `swarm/SWARM_PLAN.md`:**
   - Lines 19–27 define `SWARM-02 — Render POC-A: Screen-space shader transport` owning `docs/compatibility/`, `docs/research/` with Paper/Java 25/ViaVersion compatibility tasks (overlapping `SWARM-01`'s ownership of `docs/compatibility/`, `docs/research/`).
   - Lines 29–36 define a second `SWARM-02 — Render POC-A: Screen-space shader transport` owning `novusui-render-screen/`, `docs/poc/screen/`.
   - *Resolution needed:* Confirm compatibility audit stays under `SWARM-01` (or `compat-risk-auditor`) and `SWARM-02` owns only `novusui-render-screen/` & `docs/poc/screen/`.
2. **ItemsAdder Version Mismatch (`5.0.0-beta-8` vs. `4.0.18`):**
   - `README_FIRST.md`, `PROJECT_BRIEF.md`, `ANTIGRAVITY_MASTER_PROMPT.md`, and `swarm/SWARM_PLAN.md` state ItemsAdder `5.0.0-beta-8` is installed.
   - `PLUGINS/` actually contains `ItemsAdder_4.0.18.jar`.
   - *Resolution needed:* Confirm target ItemsAdder version on the actual server and verify content schema for both if needed.
3. **Unlisted Reference JARs (`MovementUI-1.1.5.jar`, `ItemsAdder_4.0.18.jar`):**
   - `ANTIGRAVITY_MASTER_PROMPT.md` (lines 103–106), `docs/STATUS.md` (line 12), and `swarm/TASK_BOARD.md` (`NUI-022`) refer to "all three uploaded reference JARs" (`CradGacha-1.0.5.jar`, `voidrp-ui-0.4.0-all.jar`, `craft-engine-paper-plugin-26.11.jar`), omitting `MovementUI-1.1.5.jar` and `ItemsAdder_4.0.18.jar`.
4. **Target Minecraft Version Scope (`1.21.11` vs. `1.21.11–26.3`):**
   - `README_FIRST.md`, `PROJECT_BRIEF.md`, and `spec/FEATURE_MATRIX.md` focus on Paper `1.21.11` server + ViaVersion client matrix (`1.21.11+`).
   - `ANTIGRAVITY_MASTER_PROMPT.md` (line 100) states "Target PaperMC server/client ecosystem: Minecraft 1.21.11 through 26.3", while `docs/OPEN_QUESTIONS.md` #2 leaves exact guaranteed client versions open.
5. **Hash Algorithm Terminology (`SHA-1` vs. `SHA-256`):**
   - `ANTIGRAVITY_MASTER_PROMPT.md` (line 49) and `spec/ARCHITECTURE.md` (line 61) reference `SHA-1/hash verification` (standard for MC server RP dispatch).
   - `docs/ASSET_IMPORT_AND_PACK_WORKFLOW.md` (line 107) requires `Manifest with SHA-256`.
   - *Clarification needed:* Use SHA-256 for internal staging/asset manifests and SHA-1 where Minecraft's resource-pack protocol requires it.
6. **CraftEngine Command Naming:**
   - `docs/REFERENCE_DEEP_AUDIT.md` (line 115) mentions `/novusui crafengine` (typo) or `/novusui pack stage craftengine`.
   - `docs/ASSET_IMPORT_AND_PACK_WORKFLOW.md` (line 36) specifies `/novusui pack stage craftengine <project>` without a top-level shortcut.
7. **Minor Editorial Defects:**
   - `README_FIRST.md` has duplicate step number `5.` (lines 13–14).
   - `swarm/SWARM_PLAN.md` `SWARM-06` has two separate `Tasks:` blocks (lines 67 and 73).

---

## 4. Missing Information & Unresolved Gaps

1. **Ultimate UI Parity & Dependencies:** `https://xqedii.dev/docs/plugins/ultimate-ui` returned only a JS loading shell; BuiltByBit Dependencies tab did not expose values. Exact dependencies and full feature list are **NOT PUBLICLY EXPOSED / UNVERIFIED**.
2. **CraftEngine 26.11 Official Pack Schema:** `plugins/CraftEngine/resources/<pack>/` and `/ce reload all` are community leads only; official 26.11 docs/API must be verified.
3. **ItemsAdder Content Schema:** Exact `font_images.yml` / content schema for the target ItemsAdder version (`4.0.18` vs. `5.0.0-beta-8`) is not yet verified against official docs.
4. **Required Missing Docs (from `ANTIGRAVITY_MASTER_PROMPT.md`):** `docs/DECISIONS.md`, `docs/INTERFACE_CONTRACTS.md`, `docs/TEST_EVIDENCE.md`, and `docs/research/ARTIFACT_*.md` do not exist yet.
5. **Open Design Questions (`docs/OPEN_QUESTIONS.md`):** 8 decisions remain open (final Maven coords, exact client version guarantees, optional companion mod policy, Web Editor hosting model, Ultimate UI mandatory parity scope, in-world UI status, pack authority edge cases, custom font licensing).
6. **Runtime & Toolchain Verification:** Paper `1.21.11` + Java `25` runtime, ViaVersion protocol detection, shader-pack compatibility, and 30–50 player load budgets have not been tested yet.
