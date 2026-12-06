# 1. Installation & Quickstart

## Requirements
- **Server:** Paper `1.21.11` (or compatible Paper fork)
- **Java:** Java `25`
- **Optional Plugins (Soft Dependencies):**
  - `PacketEvents` (recommended for low-latency aim tracking & foreign BossBar suppression during full-screen GUIs)
  - `ViaVersion` (client protocol detection for `1.21.11`–`26.2` / experimental `26.3`)
  - `PlaceholderAPI` (dynamic placeholder bindings)
  - `ItemsAdder` (`5.0.0-beta-8`), `Nexo`, or `CraftEngine` (`26.11`) for unified resource-pack delivery
  - `floodgate` (graceful Bedrock detection & skip in v1.0)

---

## Installation
1. Download `NovusUI-0.1.0-SNAPSHOT.jar` from [GitHub Releases](https://github.com/GiauLV/NovusUI/releases).
2. Drop the JAR into your server's `plugins/` folder.
3. Start or restart the server.
4. Run `/novusui doctor` in console or in-game to inspect environment status, active pack provider, and any shader collisions (such as ItemsAdder `text_effects`).

---

## First-Time Test
- Open the built-in default UI:
  ```text
  /novusui open welcome
  ```
- Open the **In-Game Visual Setup Editor** directly inside Minecraft:
  ```text
  /novusui setup
  ```
- Check runtime metrics & session telemetry:
  ```text
  /novusui debug stats
  ```
