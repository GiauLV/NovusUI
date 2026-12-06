# NovusUI — Project Status

**Last Updated:** 2026-12-06  
**Current Milestone:** M0 — Wave 0 Scaffold & Frozen Contracts

## Milestone Progress
- **Discovery & Audit:** DONE (`docs/discovery/` — 9 deliverables complete).
- **M0 (Scaffold & Contracts):** DONE (`scaffold-contracts`).
  - `CURRENT_REQUIREMENTS.md` updated with Built-in Default UI & In-Game Visual Setup Editor (`/novusui setup` / `/novusgui setup`).
  - `docs/DECISIONS.md`, `docs/INTERFACE_CONTRACTS.md`, `docs/STATUS.md`, `swarm/TASK_BOARD.md` created.
  - 15-module Gradle 9.0.0 project + Java 25 toolchain (`C:\Users\PC\.jdks\jdk-25.0.5.1+2`) + frozen interfaces verified (`./gradlew projects` and `./gradlew compileJava testClasses` passed).
- **Wave 1 (Parallel Implementation):** READY TO START.
  - `doc-layout`: `novusui-document`, `novusui-layout`, `novusui-animation`
  - `input-core`: `novusui-input`
  - `render-screen`: `novusui-render-api`, `novusui-render-screen` (POC-A)
  - `render-world`: `novusui-render-world` (POC-B)
  - `pack-assets`: `novusui-assets`, `novusui-pack`, `novusui-integrations`
- **Wave 2 (Runtime & Editor):** WAITING on Wave 1.
  - `runtime-editor`: `novusui-api`, `novusui-core`, `novusui-editor`, `novusui-examples`, `novusui-tests`
