# NovusUI — Architecture & Engineering Decisions

**Status:** Active (M0 Scaffold)  
**Last Updated:** 2026-12-06

---

## ADR-001: Java 25 Toolchain & Paper 1.21.11 Baseline
- **Decision:** Pin Java `25` (`C:\Program Files\Java\jdk-25.0.2`) and Paper API `1.21.11-R0.1-SNAPSHOT` (`https://repo.papermc.io/repository/maven-public/`).
- **Rationale:** Matches target production server environment. Compiling against a newer Paper API risks runtime linkage failures on `1.21.11`.

## ADR-002: Dual-Backend POC Gate Before Production Renderer Lock
- **Decision:** Both `novusui-render-screen` (POC-A: BossBar + clean-room GLSL text shader) and `novusui-render-world` (POC-B: Display Entities) must implement the same `RendererBackend` SPI in `novusui-render-api` and consume the same `UiDocument` / `LayoutTree` / `RenderScene` contracts.
- **Rationale:** Production renderer choice must be backed by measured packet bytes/sec, entity count, ViaVersion (`1.21.11`–`26.3`) compatibility, and shader-pack behavior.

## ADR-003: Non-Destructive Resource Pack & ItemsAdder Staging
- **Decision:** NovusUI owns only the `novusui` namespace. `/novusui iazip` (and `/novusgui iazip`) atomically stages into `plugins/ItemsAdder/contents/novusui/` with a SHA-256 `StagingManifest` and never invokes `/iazip` automatically by default.
- **Rationale:** Prevents silent overwrites of user/provider files and supports idempotent dry-run and rollback (`/novusui pack rollback <tx>`).

## ADR-004: Built-in Default UI & In-Game Visual Setup Editor (`/novusui setup`)
- **Decision:** Ship a built-in default welcome/showcase UI out of the box and an in-game visual setup editor accessible via `/novusui setup` (and `/novusgui setup`), sharing the exact `UiDocument` v1 schema with the standalone Web Editor (`novusui-editor`).
- **Rationale:** Admins must be able to test and visually author/edit UIs directly in-game immediately upon installation without requiring an external web server.

## ADR-005: Java-First Public API & Clean-Room Mandate
- **Decision:** All public APIs in `novusui-api` and shared contract modules are pure Java 25. All code, shaders, schemas, and assets are clean-room originals.
- **Rationale:** Ensures zero Kotlin type leakage to Java plugin consumers and strict license/IP compliance.
