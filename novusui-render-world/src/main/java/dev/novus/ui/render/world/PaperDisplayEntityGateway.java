package dev.novus.ui.render.world;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * Paper 1.21.11 {@link DisplayEntityGateway} implementation backed by
 * {@link TextDisplay}, {@link ItemDisplay}, and {@link BlockDisplay}.
 * <p>
 * All spawned entities have {@code setVisibleByDefault(false)} and are shown exclusively
 * to the owning viewer via {@link Player#showEntity(Plugin, Entity)}.
 */
public final class PaperDisplayEntityGateway implements DisplayEntityGateway {

    private final Plugin plugin;
    private final float viewRange;

    public PaperDisplayEntityGateway(Plugin plugin, float viewRange) {
        this.plugin = plugin;
        this.viewRange = viewRange;
    }

    @Override
    public DisplayEntityHandle spawn(UUID viewerId, UUID worldId, WorldPanelPlane plane, DisplaySpec spec) {
        World world = Bukkit.getWorld(worldId);
        if (world == null) {
            throw new IllegalStateException("Cannot spawn Display Entity: world " + worldId + " is not loaded");
        }

        Location loc = toLocation(world, plane, spec);
        Display entity = switch (spec.kind()) {
            case TEXT_DISPLAY -> world.spawn(loc, TextDisplay.class, td -> {
                td.setVisibleByDefault(false);
                applyCommonDisplayProps(td);
                applyTextProps(td, spec);
            });
            case ITEM_DISPLAY -> world.spawn(loc, ItemDisplay.class, id -> {
                id.setVisibleByDefault(false);
                applyCommonDisplayProps(id);
                applyItemProps(id, spec);
            });
            case BLOCK_DISPLAY -> world.spawn(loc, BlockDisplay.class, bd -> {
                bd.setVisibleByDefault(false);
                applyCommonDisplayProps(bd);
                applyBlockProps(bd, spec);
            });
        };

        return new DisplayEntityHandle(entity.getUniqueId(), spec.nodeId(), spec.kind(), viewerId, worldId);
    }

    @Override
    public void update(UUID viewerId, WorldPanelPlane plane, DisplayEntityHandle handle, DisplaySpec spec) {
        Entity entity = Bukkit.getEntity(handle.entityId());
        if (entity == null || !entity.isValid()) {
            return;
        }
        World world = entity.getWorld();
        entity.teleport(toLocation(world, plane, spec));

        if (entity instanceof TextDisplay td && spec.kind() == DisplayKind.TEXT_DISPLAY) {
            applyTextProps(td, spec);
        } else if (entity instanceof ItemDisplay id && spec.kind() == DisplayKind.ITEM_DISPLAY) {
            applyItemProps(id, spec);
        } else if (entity instanceof BlockDisplay bd && spec.kind() == DisplayKind.BLOCK_DISPLAY) {
            applyBlockProps(bd, spec);
        }
    }

    @Override
    public void remove(DisplayEntityHandle handle) {
        Entity entity = Bukkit.getEntity(handle.entityId());
        if (entity != null && entity.isValid()) {
            entity.remove();
        }
    }

    @Override
    public void enforcePerViewerVisibility(UUID viewerId, DisplayEntityHandle handle) {
        Player viewer = Bukkit.getPlayer(viewerId);
        Entity entity = Bukkit.getEntity(handle.entityId());
        if (viewer != null && viewer.isOnline() && entity != null && entity.isValid()) {
            entity.setVisibleByDefault(false);
            viewer.showEntity(plugin, entity);
        }
    }

    private Location toLocation(World world, WorldPanelPlane plane, DisplaySpec spec) {
        Vec3 pos = plane.toWorldPosition(spec.centerVirtualX(), spec.centerVirtualY(), spec.zOffsetMeters());
        // Display entities face +Z in local space; rotate by (yaw + 180) so front faces the viewer.
        float entityYaw = plane.yawDeg() + 180.0f;
        float entityPitch = -plane.pitchDeg();
        return new Location(world, pos.x(), pos.y(), pos.z(), entityYaw, entityPitch);
    }

    private void applyCommonDisplayProps(Display display) {
        display.setBillboard(Display.Billboard.FIXED);
        display.setBrightness(new Display.Brightness(15, 15));
        display.setViewRange(viewRange);
        display.setShadowRadius(0.0f);
        display.setShadowStrength(0.0f);
        display.setInterpolationDuration(1);
        display.setTeleportDuration(1);
    }

    private void applyTextProps(TextDisplay td, DisplaySpec spec) {
        String text = spec.text() == null ? "" : spec.text();
        td.text(Component.text(text));
        td.setSeeThrough(false);
        td.setShadowed(false);
        td.setLineWidth(4096);

        if (" ".equals(text)) {
            // Solid/translucent rect quad via TextDisplay background + transformation scale.
            td.setBackgroundColor(Color.fromARGB(spec.argbColor()));
            float sx = Math.max(0.01f, spec.widthMeters() * 4.0f);
            float sy = Math.max(0.01f, spec.heightMeters() * 4.0f);
            td.setTransformation(new Transformation(
                    new Vector3f(0f, -spec.heightMeters() * 0.5f, 0f),
                    new AxisAngle4f(),
                    new Vector3f(sx, sy, 1.0f),
                    new AxisAngle4f()
            ));
        } else {
            td.setBackgroundColor(Color.fromARGB(0x00000000));
            float scale = Math.max(0.1f, spec.textScale() * 0.5f);
            td.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new AxisAngle4f(),
                    new Vector3f(scale, scale, 1.0f),
                    new AxisAngle4f()
            ));
        }
    }

    private void applyItemProps(ItemDisplay id, DisplaySpec spec) {
        Material mat = spec.materialKey() == null ? Material.STONE : Material.matchMaterial(spec.materialKey());
        if (mat == null || !mat.isItem()) {
            mat = Material.PAPER;
        }
        id.setItemStack(new ItemStack(mat, Math.max(1, spec.amount())));
        id.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
        float size = Math.max(0.05f, Math.min(spec.widthMeters(), spec.heightMeters()));
        id.setTransformation(new Transformation(
                new Vector3f(0f, 0f, 0f),
                new AxisAngle4f(),
                new Vector3f(size, size, 0.02f),
                new AxisAngle4f()
        ));
    }

    private void applyBlockProps(BlockDisplay bd, DisplaySpec spec) {
        Material mat = spec.materialKey() == null ? Material.BLACK_CONCRETE : Material.matchMaterial(spec.materialKey());
        if (mat == null || !mat.isBlock()) {
            mat = Material.BLACK_CONCRETE;
        }
        BlockData data = mat.createBlockData();
        bd.setBlock(data);
        bd.setTransformation(new Transformation(
                new Vector3f(-spec.widthMeters() * 0.5f, -spec.heightMeters() * 0.5f, -0.01f),
                new AxisAngle4f(),
                new Vector3f(spec.widthMeters(), spec.heightMeters(), 0.02f),
                new AxisAngle4f()
        ));
    }
}
