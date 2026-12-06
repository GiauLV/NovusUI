package dev.novus.ui.render.world;

/**
 * Backend-neutral specification for a single world-space Display Entity.
 */
public record DisplaySpec(
        String nodeId,
        DisplayKind kind,
        int zOrder,
        float centerVirtualX,
        float centerVirtualY,
        double zOffsetMeters,
        float widthMeters,
        float heightMeters,
        int argbColor,
        String text,
        float textScale,
        String materialKey,
        int amount
) {
    /**
     * Approximate Minecraft protocol packet bytes for spawning this display entity
     * (AddEntity ~48B + SetEntityData metadata ~120-260B depending on kind/text).
     */
    public int estimatedSpawnPacketBytes() {
        int baseAddEntity = 48;
        return switch (kind) {
            case TEXT_DISPLAY -> baseAddEntity + 140 + (text == null ? 0 : text.length() * 2);
            case ITEM_DISPLAY -> baseAddEntity + 150 + (materialKey == null ? 0 : materialKey.length());
            case BLOCK_DISPLAY -> baseAddEntity + 128 + (materialKey == null ? 0 : materialKey.length());
        };
    }

    /**
     * Approximate Minecraft protocol packet bytes for updating this display entity's metadata/transform.
     */
    public int estimatedUpdatePacketBytes() {
        return switch (kind) {
            case TEXT_DISPLAY -> 84 + (text == null ? 0 : text.length() * 2);
            case ITEM_DISPLAY -> 76;
            case BLOCK_DISPLAY -> 68;
        };
    }
}
