# NovusUI — Discovery Summary

**Compiled:** 2026-12-06  
**Lead Reviewer:** `arch-reviewer`  
**Discovery Artifacts:**
- [PROJECT_INVENTORY.md](file:///d:/novusmc/dataall036/NovusUI/docs/discovery/PROJECT_INVENTORY.md) (`kit-auditor`)
- [CURRENT_REQUIREMENTS.md](file:///d:/novusmc/dataall036/NovusUI/docs/discovery/CURRENT_REQUIREMENTS.md) (`kit-auditor`)
- [REFERENCE_AUDIT.md](file:///d:/novusmc/dataall036/NovusUI/docs/discovery/REFERENCE_AUDIT.md) (`arch-reviewer`)
- [COMPATIBILITY_MATRIX.md](file:///d:/novusmc/dataall036/NovusUI/docs/discovery/COMPATIBILITY_MATRIX.md) (`compat-risk-auditor`)
- [RISK_REGISTER.md](file:///d:/novusmc/dataall036/NovusUI/docs/discovery/RISK_REGISTER.md) (`compat-risk-auditor`)
- [TECHNICAL_ARCHITECTURE_REVIEW.md](file:///d:/novusmc/dataall036/NovusUI/docs/discovery/TECHNICAL_ARCHITECTURE_REVIEW.md) (`arch-reviewer`)
- [OPEN_QUESTIONS.md](file:///d:/novusmc/dataall036/NovusUI/docs/discovery/OPEN_QUESTIONS.md) (`arch-reviewer`)

---

## 1. What NovusUI Is
NovusUI is an original, clean-room Paper `1.21.11` (Java `25`) UI engine targeting `30–50` concurrent players and vanilla clients (`1.21.11`–`26.3` via ViaVersion). It aims for functional parity with **Ultimate UI** (`v1.4.9`) while delivering a cleaner Java-first public API, strict UUID session isolation, non-destructive resource-pack staging (with ItemsAdder as primary pack authority via `/novusui iazip` / `/novusgui iazip` + manual `/iazip`), a standalone web visual editor, and built-in telemetry/diagnostics.

---

## 2. What Is Verified
- **Reference Plugins (Static JAR Audits):**
  - **VoidRP-UI (`0.4.0`):** Verified screen-space BossBar transport (`PAGE_BARS`/`HOVER_BAR`/`CURSOR_BAR`), `white_background`/`white_progress` blanking, zero-width BossBar advance reset, 24-bit RGB metadata packing, `shaders/core/text.*` vs `rendertype_text.vsh` (`< 776` protocol threshold), `PacketAim` + `MotionCodec`, and `WorldSurface` Display Entity fallback.
  - **CradGacha (`1.0.5`):** Verified Display Entity world-space UI (`TextDisplay`/`ItemDisplay`/`BlockDisplay`), `SpectatorRig`/`CameraLock`/`BodyDouble`, `ClickArea` hitboxes, bounded PNG/GIF importer (`2 MB`, `64` frames), and `.installed.sha1` staging tracker.
  - **MovementUI (`1.1.5`):** Verified `ArmorStand`-mounted `STEER_VEHICLE` + `HELD_ITEM_SLOT` discrete grid navigation pattern.
  - **ItemsAdder (`4.0.18`):** Verified `contents/<namespace>/` schema, `internal/shaders/text_effects` (`1_21_6_to_11`, `26_1_plus`, `26_2_plus`), `FontImageWrapper`, and `ItemsAdderPackCompressedEvent`.
  - **CraftEngine (`26.11`):** Verified `CraftEngineImages`, `BukkitAdaptor` (avoiding shaded Adventure in `core`), and `AsyncResourcePackCacheEvent.registerExternalResourcePack(Path)` + `AbstractPackManager.updateConflictChecker`.
- **Official Documentation:**
  - **Ultimate UI (`v1.4.9`):** Extracted all 100 official doc pages on `xqedii.dev` (full element/layout/animation/input/world/API surface, plus confirmation that it requires disabling IA `text_effects` & `_iainternal`, Nexo `default_assets`, and Oraxen `default_assets`).
  - **Nexo:** Verified `plugins/Nexo/pack/external_packs/` merge workflow, `/nexo reload all`, and `NexoItemsLoadedEvent`.
  - **Minecraft `1.21.11`–`26.3`:** Verified `pack_format` (`75.0` -> `97.1`), `min_format`/`max_format` (`supported_formats` forbidden `>= 65`), `1.21.11` `core/text.*` consolidation, `26.1` unshaded UI lightmap & Paper remapper removal, `26.2` `seeThrough`/`nameTag` render phase split, and `26.3` Shaderc (`#include` + `layout(location = ...)`).
  - **Live Environment:** Paper `1.21.11-132` on Java `25.0.2` verified running cleanly in swarm `#56`.

---

## 3. What Remains Unknown
- **Ultimate UI Internals & `plugin.yml`:** BuiltByBit resource page is Cloudflare-gated; `instant-cursor` packet transport, `shaders-rendering` internals, Java version, and Folia/PacketEvents requirements in `plugin.yml` are `UNKNOWN`.
- **Live Server ItemsAdder Version:** Kit docs state `5.0.0-beta-8`, whereas `PLUGINS/` contains `ItemsAdder_4.0.18.jar`; live server IA schema/shader interaction is unverified.
- **Runtime Benchmarks & Client Shader Compatibility:** Actual packet bytes/sec, 30–50 player MSPT impact, Iris/OptiFine shader-mod behavior, and `26.3` Shaderc compilation on real clients are untested until POC-A / POC-B.

---

## 4. Recommended Architecture
- **15-Module Gradle Build** compiled against **Paper `1.21.11` / Java `25`**, with strict server-thread isolation for Bukkit mutations and lock-free snapshots for `PacketEvents` aim/protocol listeners.
- **Dual-Backend POC Gate First:** Implement minimal **POC-A** (`novusui-render-screen`: partitioned BossBar layers + clean-room `core/text.*` shader without mandatory `GameTime`) and **POC-B** (`novusui-render-world`: Display Entities + ray-plane aim without mandatory Spectator lock) behind `novusui-render-api` (`RenderNode` diffing), benchmark both on `1.21.11`–`26.3`, and lock the production renderer from evidence.
- **Non-Destructive Pack Pipeline:** Logical `asset:` IDs -> validated import staging -> `ResourcePackProviderAdapter` (`ItemsAdder`, `Nexo`, `CraftEngine`, `Standalone`) with `novusui` namespace isolation, SHA-256 staging manifests, atomic writes, collision aborts, and `/novusui pack rollback <tx-id>`.
- **Multi-Overlay `pack.mcmeta`:** Separate `1.21.11` (`75`), `26.1–26.2` (`84–88`), and `26.3` (`97` Shaderc) overlays.

---

## 5. What Blocks Implementation
1. **Owner P0 Decisions (`OPEN_QUESTIONS.md` OQ-1 to OQ-3):**
   - Confirm production ItemsAdder version (`4.0.18` vs `5.0.0-beta-8`) and `text_effects` shader collision policy (**OQ-1**).
   - Confirm guaranteed v1.0 client versions (`1.21.11`–`26.2` vs `1.21.11`–`26.3`) (**OQ-2**).
   - Approve `BossBar.Color.WHITE` blanking/suppression policy for POC-A (**OQ-3**).
2. **Engineering Gate:** Dual-POC (`POC-A` vs `POC-B`) benchmark must run before locking the production renderer.

---

## 6. What Can Be Deferred (Post-v1.0 / P1–P2)
- Minimap / World Map + Waypoints, 3D Player Skin Mannequins, ModelEngine 3D models, and custom `.uui`-style scripting (OQ-4).
- First-class In-World UI parity beyond experimental POC-B (OQ-5).
- Live authenticated Web Editor preview bridge (use standalone bundle import/export first) (OQ-6).
- Bedrock / Geyser fallback UI (OQ-7).
- Optional Fabric/NeoForge companion client mod (OQ-9).

---

## 7. Implementation Readiness Classification
> **Classification: `READY FOR IMPLEMENTATION (M0–M1 & Dual-POC)`**
>
> - **All P0, P1, and P2 decisions (`OQ-1`–`OQ-10`) were resolved by the project owner on 2026-12-06** (see [OPEN_QUESTIONS.md](file:///d:/novusmc/dataall036/NovusUI/docs/discovery/OPEN_QUESTIONS.md)).
> - **Next Gate:** Execute **M0** (15-module Gradle scaffold under `dev.novus.ui`), **M1** (Core API, Document, Layout, Asset Importer/SHA-256 staging), and **Dual-POC (`POC-A` vs `POC-B`)** benchmark on Paper `1.21.11`–`26.2` before locking the production renderer.
