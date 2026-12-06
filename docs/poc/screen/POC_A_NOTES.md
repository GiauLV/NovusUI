# POC-A: BossBar Screen-Space Renderer (`novusui-render-screen`)

## Architecture Overview
POC-A implements a clean-room, backend-neutral screen-space renderer (`BossBarScreenRenderer`, backend ID `novusui:screen-bossbar`) behind `novusui-render-api`.

### 1. Partitioned `BossBar.Color.WHITE` Layers
Instead of rebuilding and retransmitting the entire UI on every cursor movement or hover highlight, `BossBarScreenRenderer` partitions rendering across dedicated Adventure `BossBar` instances (`BossBar.Color.WHITE`, `BossBar.Overlay.PROGRESS`, `progress = 0.0f`), one per `RenderLayer`:
- `STATIC`: Panels, borders, static labels, background sprites.
- `DYNAMIC`: Live counters, placeholder text, list rows, item badges.
- `HOVER`: Hover highlights and tooltips.
- `CURSOR`: Virtual pointer cursor glyph.
- `ANIMATION`: Animated elements.

`SceneDiffEngine.dirtyLayers(previousScene, currentScene)` determines which layers changed; unchanged layers are never retransmitted.

### 2. Zero-Width Advance Reset (`AdvanceEncoder`)
- Uses a power-of-two Private Use Area (PUA) spacing glyph table (`U+E100..U+E113`) covering `±512, ±256, ±128, ±64, ±32, ±16, ±8, ±4, ±2, ±1` pixels.
- Every encoded primitive moves from screen center (`0`) to `targetX`, emits its glyph/text, and immediately emits `AdvanceEncoder.resetToCenter(penX)` so the net horizontal advance of every encoded layer is **strictly `0`**.
- Because Minecraft centers BossBar titles by total advance, `netAdvance == 0` locks the coordinate origin at the exact horizontal center of the viewport.

### 3. Clean-Room 24-bit RGB Metadata (`MetadataColorEncoder`)
- **Bits 23..22**: `PrimitiveType` (`RECT`, `GLYPH`, `SPRITE`, `CURSOR`)
- **Bits 21..19**: `RenderLayer` ordinal (`0..4`)
- **Bits 18..8**: Signed virtual Y offset (`-1024..+1023`, biased by `+1024`)
- **Bits 7..1**: 7-bit auxiliary payload (`0..127`)
- **Bit 0**: Anti-grey parity bit guaranteeing `!(R == G && G == B)` so metadata vertices never collide with vanilla greyscale text (`0xFFFFFF`, `0xAAAAAA`, `0x555555`, `0x3F3F3F`).

### 4. Clean-Room GLSL Shaders (No `GameTime` / `globals.glsl`)
- **`1.21.11` (pack format `75`)**: `overlays/mc_1_21_11/shaders/core/text.vsh` & `text.fsh` (`#version 150`), decodes Y-offset metadata and bypasses distance fog for screen-space UI.
- **`26.1–26.2` (pack formats `84–88`)**: `overlays/mc_26_1/shaders/core/text.vsh` & `text.fsh`, handles the unshaded `1x1` UI lightmap and `seeThrough`/`nameTag` phase split.
- **`26.3` experimental (pack format `97`)**: `overlays/mc_26_3/shaders/core/text.vsh` & `text.fsh` + `shaders/include/novus_metadata.glsl` (`#version 330 core`), using Shaderc `#include` and explicit `layout(location = N)` qualifiers.

### 5. Packet Budget & Foreign BossBar Guard
- `BossBarBudget` enforces a default cap of **`12,000` characters** and **`32,768` UTF-8 bytes** per BossBar (well below the `20,000`-char client BossBar warning threshold), dropping overflow nodes cleanly rather than overflowing client packets.
- Invisible (`alpha == 0`) and empty nodes are filtered via `SceneDiffEngine.isVisible` before encoding.
- `BossBarGuard` suppresses foreign BossBars only while a full-screen NovusUI GUI is open (never suppressing NovusUI's own registered BossBar UUIDs) and drains suppressed bar IDs on `closeSession` for restoration. PacketEvents integration is `SOFT_OPTIONAL` and degrades gracefully when absent.
