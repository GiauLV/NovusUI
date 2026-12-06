# POC-B: World-Space Display Entity Renderer Notes

**Module:** `novusui-render-world` (`dev.novus.ui.render.world`)  
**Backend ID:** `world-display`  
**Status:** Implemented & Unit-Tested (M1 POC-B)

---

## 1. Architecture Summary

POC-B renders NovusUI `RenderScene` trees into world-space `TextDisplay`, `ItemDisplay`, and `BlockDisplay` entities anchored on a `WorldPanelPlane` in front of the viewer:

- **Per-Viewer Visibility:** Every spawned Display Entity sets `setVisibleByDefault(false)` and is revealed exclusively to the owning player via `Player.showEntity(Plugin, Entity)`.
- **No Forced Spectator Lock:** `WorldRendererConfig.DEFAULT.lockSpectatorMode()` is `false`. `AimRaycaster` projects the player's eye ray `(yaw, pitch)` onto the `WorldPanelPlane` to produce `PointerState` coordinates without forcing `GameMode.SPECTATOR` or fighting client camera rotation.
- **Idempotent Teardown:** `WorldEntityTracker` tracks entities by `sessionId`, `viewerId`, and `worldId` and guarantees clean idempotent removal on `closeSession`, `PlayerQuitEvent`, `PlayerChangedWorldEvent`, `WorldUnloadEvent`, and `PluginDisableEvent`.

---

## 2. Entity Count & Packet Volume Comparison (POC-B vs POC-A)

| Metric (40-node UI page, 1 viewer, 20 TPS cursor move) | POC-A (`BossBar` + Core Text Shader) | POC-B (`Display Entities`) |
|---|---|---|
| **Server Entities Spawned** | `0` (client-side BossBar overlay) | `N + 1` entities (e.g. `41` entities for 40 nodes + cursor) |
| **Initial Open Packet Count** | `1–4` BossBar `ADD` packets (1 per partitioned layer) | `2 * (N + 1)` packets (`AddEntity` + `SetEntityData` per entity = `82` packets) |
| **Initial Open Packet Bytes** | ~`2–8 KB` (UTF-8 glyph payload across 1–4 BossBars) | ~`7.5–10 KB` (~`180–240 B` per Display Entity) |
| **Idle Frame (No Dirty Nodes)** | `0` packets / `0 B` | `0` packets / `0 B` |
| **Pointer Move (Cursor Only, 20 TPS)** | `1` BossBar `UPDATE_NAME` packet (~`120–300 B/tick`, ~`2.4–6 KB/s`) | `1` `Teleport`/`SetEntityData` packet (~`90–140 B/tick`, ~`1.8–2.8 KB/s`) |
| **50 Concurrent Players (40 nodes each)** | `0` world entities; `50–200` BossBars | `2,050` server-tracked Display Entities (per-viewer hidden) |
| **Client Resource Pack Required?** | **Yes** (custom font + clean-room GLSL text shader) | **No** (vanilla Display Entities work out-of-the-box) |
| **Shader-Pack / Optifine / Iris Risk** | Medium (core text shader interaction) | Low (standard entity rendering, though depth/lighting varies by world) |
| **World Obstruction Risk** | None (true 2D HUD overlay) | Medium (blocks/entities between eye and panel can occlude UI if close) |

---

## 3. POC-B Tradeoff Assessment

- **Strengths:** Zero resource-pack dependency for basic panels/items/text; crisp world-space 3D scaling via JOML `Transformation`; clean per-viewer isolation; trivial ViaVersion compatibility (`1.19.4+` through `26.3`).
- **Weaknesses:** Linear entity count (`O(N)` entities per open UI); at 50 players with complex 60-node menus (`3,000+` entities), server entity-tick/tracking overhead is non-trivial compared to POC-A's `0` entities; world-space panels can be occluded by nearby terrain unless placed close or rendered with `seeThrough`.
- **Recommendation for Production Gate:** Use **POC-A** as the primary full-screen HUD/menu renderer when the NovusUI resource pack is active, and retain **POC-B** as the zero-pack fallback / in-world diegetic panel backend.
