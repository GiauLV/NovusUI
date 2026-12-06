# NovusUI

**NovusUI** is a clean-room, production-oriented Minecraft UI framework for **Paper `1.21.11`–`26.2`** (with experimental `26.3` Shaderc support) on **Java `25`**, designed for **30–50+ concurrent players** on vanilla clients.

It provides screen-space BossBar + core text shader rendering (**POC-A**), experimental world-space Display Entity rendering (**POC-B**), a deterministic layout & keyframe animation engine, non-destructive Resource Pack adapters (**ItemsAdder `5.0.0-beta-8`**, **Nexo**, **CraftEngine `26.11`**, **Standalone**), an **In-Game Visual Setup Editor (`/novusui setup`)**, and a standalone **Web Visual Editor (`novusui-editor/`)** with a token-authenticated live preview bridge.

> **Download:** Grab `NovusUI-0.1.0-SNAPSHOT.jar` from [Releases](https://github.com/GiauLV/NovusUI/releases).

---

## Wiki & Documentation

### User & Admin Wiki
1. [Installation & Quickstart](docs/wiki/01-Installation-and-Quickstart.md)
2. [Commands & Permissions](docs/wiki/02-Commands-and-Permissions.md)
3. [In-Game Setup Editor (`/novusui setup`) & Web Editor](docs/wiki/03-In-Game-Setup-Editor-and-Web-Editor.md)
4. [Resource Packs & Asset Import (`ItemsAdder`, `Nexo`, `CraftEngine`, `Standalone`)](docs/wiki/04-Resource-Packs-and-Asset-Import.md)
5. [Developer Java API (`dev.novus.ui`)](docs/wiki/05-Developer-Java-API.md)

### Architecture, Discovery & Engineering Docs
- [Discovery Summary](docs/discovery/DISCOVERY_SUMMARY.md)
- [Technical Architecture Review](docs/discovery/TECHNICAL_ARCHITECTURE_REVIEW.md)
- [Compatibility Matrix (`1.21.11`–`26.3`)](docs/discovery/COMPATIBILITY_MATRIX.md)
- [Risk Register](docs/discovery/RISK_REGISTER.md)
- [Open Questions & Approved Decisions](docs/discovery/OPEN_QUESTIONS.md)
- [Interface Contracts](docs/INTERFACE_CONTRACTS.md)
- [Architecture Decisions (`DECISIONS.md`)](docs/DECISIONS.md)
- [Pack Pipeline Specification](docs/pack/PACK_PIPELINE.md)
- [POC-A Screen Renderer Notes](docs/poc/screen/POC_A_NOTES.md)
- [POC-B World Renderer Notes](docs/poc/world/POC_B_NOTES.md)
- [SWARM Task Board](swarm/TASK_BOARD.md)

---

## Building from Source

Requires **Java 25** (`JDK 25`).

```bash
./gradlew :novusui-core:shadowJar test build
```

The runnable Paper plugin JAR is generated at:
`novusui-core/build/libs/NovusUI-0.1.0-SNAPSHOT.jar`
