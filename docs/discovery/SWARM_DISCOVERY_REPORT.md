# NovusUI — SWARM Discovery Report

**Coordinator:** `coordinator` (`Gemini 4 Hydrogen (Medium)`)  
**Date:** 2026-12-06  
**Target Repository:** `d:\novusmc\dataall036\NovusUI` (`https://github.com/GiauLV/NovusUI`)

---

## 1. Swarm Execution Summary

| Agent | Role & Scope | Status | Output / Board Ref |
| :--- | :--- | :--- | :--- |
| `kit-auditor` | Audited all 14 kit markdown docs & recorded sizes for all 5 `PLUGINS/*.jar` | Completed | `#65`, `PROJECT_INVENTORY.md`, `CURRENT_REQUIREMENTS.md` |
| `jar-cradgacha-ia` | Static JAR audit of `CradGacha-1.0.5`, `ItemsAdder_4.0.18`, `MovementUI-1.1.5` + IA/Nexo docs | Completed | `#66` |
| `jar-voidrp-ce` | Static JAR audit of `voidrp-ui-0.4.0-all` & `craft-engine-paper-plugin-26.11` + `internals.md` / CE docs | Completed | `#67` |
| `uui-researcher` | Ultimate UI (`v1.4.9`) research across BuiltByBit & all 100 doc pages on `xqedii.dev` | Completed | `#70` |
| `compat-risk-auditor` | Version matrix (`1.21.11`–`26.3`), Paper/Java 25, PacketEvents/ViaVersion, 30–50 player risks | Completed | `#71`, `COMPATIBILITY_MATRIX.md`, `RISK_REGISTER.md` |
| `arch-reviewer` | Reconciled all findings into reference audit, architecture review, P0/P1/P2 questions & summary | Completed | `#72`, `REFERENCE_AUDIT.md`, `TECHNICAL_ARCHITECTURE_REVIEW.md`, `OPEN_QUESTIONS.md`, `DISCOVERY_SUMMARY.md` |
| `monitor-2` | Swarm stall monitor | Completed | `#68` |

---

## 2. Conflicts & Discrepancies Reconciled

1. **Kit `SWARM_PLAN.md` Duplicate ID (`kit-auditor` `#65`):**
   - `swarm/SWARM_PLAN.md` assigned `SWARM-02` twice (compatibility audit vs POC-A). Resolved by separating discovery workstreams cleanly per deliverable ownership so no two workers edited the same file.
2. **ItemsAdder Version Mismatch (`kit-auditor` `#65`, `jar-cradgacha-ia` `#66`):**
   - Kit docs cite `ItemsAdder 5.0.0-beta-8` (which matches the live BluefoxHost server plugin list), whereas `NovusUI-Antigravity-Kit/PLUGINS/` contains `ItemsAdder_4.0.18.jar`. Flagged as **P0 `OQ-1`** in `OPEN_QUESTIONS.md`.
3. **Unlisted JARs in `PLUGINS/` (`kit-auditor` `#65`):**
   - `MovementUI-1.1.5.jar` and `ItemsAdder_4.0.18.jar` were present alongside the 3 expected JARs (`CradGacha`, `VoidRP-UI`, `CraftEngine`). All 5 JARs were statically audited.
4. **Ultimate UI BuiltByBit Gate vs Docs (`uui-researcher` `#70`):**
   - `builtbybit.com/resources/ultimate-ui.105345/` is Cloudflare-gated (`UNKNOWN` `plugin.yml` dependencies / Java floor), while all 100 official docs pages on `xqedii.dev` were `VERIFIED` via `/api/docs/tree`.
5. **Hash Terminology (`kit-auditor` `#65`):**
   - Separated **SHA-256** (NovusUI staging manifest & integrity tracking) from **SHA-1** (Minecraft resource pack dispatch verification).

---

## 3. Unresolved Items Requiring Owner Input

See [OPEN_QUESTIONS.md](file:///d:/novusmc/dataall036/NovusUI/docs/discovery/OPEN_QUESTIONS.md) for full details:
- **P0 (Blocking):** `OQ-1` (Live IA version & `text_effects` shader collision policy), `OQ-2` (Guaranteed v1.0 client versions: `1.21.11–26.2` vs `1.21.11–26.3`), `OQ-3` (`BossBar.Color.WHITE` blanking/suppression for POC-A).
- **P1 (Important):** `OQ-4` (v1.0 parity scope vs v1.1+ deferrals), `OQ-5` (In-World UI experimental vs first-class), `OQ-6` (Web Editor deployment model), `OQ-7` (Bedrock/Geyser v1.0 scope), `OQ-8` (Bundled SIL OFL font & starter assets).
- **P2 (Optional):** `OQ-9` (Optional companion mod protocol reservation), `OQ-10` (Final Maven coordinates `dev.novus.ui`).

---

## 4. Coordinator Assessment

**Readiness Classification:** **`PARTIALLY READY — READY FOR POC & FOUNDATION (M0–M1), CONDITIONAL FOR PRODUCTION RENDERER`**

- All 14 kit documents and all 5 reference JARs were audited without modifying original files or writing premature plugin code.
- `M0` (Gradle 15-module skeleton), `M1` (API, Document, Layout, Asset Importer/SHA-256 staging), and the **Dual-POC gate** (`POC-A` screen-space BossBar+shader vs `POC-B` Display Entity+ray-plane) are technically unblocked.
- Production renderer lock-in and `ItemsAdderPackAdapter` shader staging remain blocked until the owner resolves **OQ-1**, **OQ-2**, and **OQ-3**.

