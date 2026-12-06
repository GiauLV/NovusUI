# NovusUI — SWARM Task Board

Legend: `TODO`, `IN_PROGRESS`, `BLOCKED`, `REVIEW`, `DONE`. A task is not DONE without artifact + tests + evidence.

| ID | Owner | Task | Depends on | Status |
|---|---|---|---|---|
| NUI-001 | `scaffold-contracts` | M0: 15-module Gradle scaffold, docs, and frozen Java contracts | None | DONE |
| NUI-002 | `doc-layout` | `novusui-document`: Versioned `UiDocument` v1 schema, JSON/YAML, validation | NUI-001 | TODO |
| NUI-003 | `doc-layout` | `novusui-layout`: Deterministic `LayoutEngine`, anchors, flex, clip, scroll | NUI-001 | TODO |
| NUI-004 | `doc-layout` | `novusui-animation`: Keyframe timeline, easing, reduced-motion, dirty lerp | NUI-001 | TODO |
| NUI-005 | `input-core` | `novusui-input`: `PointerState`, `AimTracker`, drag/click, `HitTester`, tests | NUI-001 | TODO |
| NUI-006 | `render-screen` | `novusui-render-api`: `RenderNode` tree, `SceneDiff`, `RendererBackend` SPI | NUI-001 | TODO |
| NUI-007 | `render-screen` | `novusui-render-screen`: POC-A BossBar + clean-room GLSL shaders + `BossBarGuard` | NUI-006 | TODO |
| NUI-008 | `render-world` | `novusui-render-world`: POC-B Display Entity renderer + `AimRaycaster` + comparison | NUI-006 | TODO |
| NUI-009 | `pack-assets` | `novusui-assets`: Importer, PNG/GIF validation, SHA-256 `StagingManifest`, rollback | NUI-001 | TODO |
| NUI-010 | `pack-assets` | `novusui-pack`: Deterministic ZIP, multi-overlay `pack.mcmeta`, sprites, SIL OFL font | NUI-009 | TODO |
| NUI-011 | `pack-assets` | `novusui-integrations`: ItemsAdder (`5.0.0-beta-8` / `/novusui iazip`), Nexo, CraftEngine `26.11`, Standalone, PAPI/Via/Floodgate | NUI-010 | TODO |
| NUI-012 | `runtime-editor` | `novusui-api` & `novusui-core`: Plugin bootstrap, UUID sessions, commands (`/novusui` + `/novusgui`) | Wave 1 | TODO |
| NUI-013 | `runtime-editor` | Built-in Default UI + In-Game Visual Setup Editor (`/novusui setup` / `/novusui edit`) | NUI-012 | TODO |
| NUI-014 | `runtime-editor` | `novusui-editor`: Web Visual Editor + token-authenticated live preview bridge | NUI-002 | TODO |
| NUI-015 | `runtime-editor` | `novusui-examples` & `novusui-tests`: Sample plugin + 50-session stress benchmark | NUI-012 | TODO |
