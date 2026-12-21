package ir.devwebs.helpgen.spigot.display;

import ir.devwebs.helpgen.core.view.ViewAnchor;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.integration.VirtualEntity;
import ir.devwebs.helpgen.spigot.platform.TaskScheduler;
import ir.devwebs.helpgen.spigot.platform.Versions;
import ir.devwebs.helpgen.spigot.text.MessageManager;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Maintains a private group of display layers for one viewer.            |
 * >------------------------------------------------------------------------<
 */
public final class DisplayManager {
    private final HelpGen plugin;
    private final Player owner;
    private final ConfigurationSection config;
    private final List<Entity> lines = new ArrayList<>();
    private final List<VirtualEntity> packets = new ArrayList<>();
    private final Map<Entity, TextPanel> panels = new HashMap<>();
    private Entity icon;
    private Entity hitbox;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize DisplayManager with plugin, owner, config.                  |
     * >------------------------------------------------------------------------<
     */
    public DisplayManager(HelpGen plugin, Player owner, ConfigurationSection config) {
        this.plugin = plugin;
        this.owner = owner;
        this.config = config;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Match interaction targets against current labels and their hitbox.     |
     * >------------------------------------------------------------------------<
     */
    public boolean owns(Entity entity) {
        return lines.contains(entity) || entity.equals(icon) || entity.equals(hitbox);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Limit label visibility to the owner on supported servers.              |
     * >------------------------------------------------------------------------<
     */
    public void hide(Player viewer) {
        for (Entity entity : lines) hide(viewer, entity);
        if (icon != null) hide(viewer, icon);
        if (hitbox != null) hide(viewer, hitbox);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Limit label visibility to the owner on supported servers.              |
     * >------------------------------------------------------------------------<
     */
    private void hide(Player viewer, Entity entity) {
        if (viewer.equals(owner)) return;
        try {
            Player.class
                    .getMethod("hideEntity", org.bukkit.plugin.Plugin.class, Entity.class)
                    .invoke(viewer, plugin, entity);
        } catch (ReflectiveOperationException legacy) {
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Pull an occluded caption toward the viewer, leaving a gap from the     |
     * | obstruction.                                                           |
     * >------------------------------------------------------------------------<
     */
    private Location visible(Location point) {
        Location eye = owner.getEyeLocation();
        if (config.getBoolean("view.see-through")
                || !config.getBoolean("view.smart")
                || eye.getWorld() != point.getWorld()) return point;
        Vector delta = point.toVector().subtract(eye.toVector());
        if (delta.lengthSquared() < .01 || delta.lengthSquared() > 4096) return point;
        RayTraceResult hit =
                eye.getWorld()
                        .rayTraceBlocks(eye, delta, delta.length(), FluidCollisionMode.NEVER, true);
        return hit == null
                ? point
                : hit.getHitPosition()
                        .subtract(delta.normalize().multiply(.2))
                        .toLocation(eye.getWorld());
    }

    /**
     * <------------------------------------------------------------------------>
     * | The first caption uses the main anchor. Extra layers carry independent |
     * | offsets.                                                               |
     * >------------------------------------------------------------------------<
     */
    public void render(String text, Location destination, Location head, int age) throws Exception {
        if (text.isEmpty()) {
            clear();
            return;
        }
        Location base = visible(head == null ? anchor(destination, age) : head);
        String[] parts = text.split("\n", -1);
        int index = 0;
        for (String part : parts) {
            double y = (parts.length - 1 - index) * config.getDouble("view.spacing");
            renderLine(index++, base.clone().add(0, y, 0), part);
        }
        for (String layer : config.getStringList("view.layers")) {
            String[] fields = layer.split(" ", 4);
            if (fields.length == 4) {
                Location point =
                        base.clone()
                                .add(
                                        Double.parseDouble(fields[0]),
                                        Double.parseDouble(fields[1]),
                                        Double.parseDouble(fields[2]));
                renderLine(
                        index++,
                        point,
                        MessageManager.color(fields[3].replace("{player}", owner.getName())));
            }
        }
        while (lines.size() > index) {
            Entity removed = lines.remove(lines.size() - 1);
            panels.remove(removed);
            removed.remove();
        }
        while (packets.size() > index) packets.remove(packets.size() - 1).remove();
        if (!config.getString("view.icon", "").isEmpty()) {
            Location pos =
                    base.clone().add(0, parts.length * config.getDouble("view.spacing") + .3, 0);
            if (icon == null) {
                icon = Versions.icon(pos, config.getString("view.icon"));
                for (Player viewer : Bukkit.getOnlinePlayers()) hide(viewer, icon);
            } else TaskScheduler.teleport(icon, pos);
        }
        if (config.getBoolean("view.interactive") && Versions.MODERN) {
            if (hitbox == null) {
                hitbox = Versions.display(base, "INTERACTION");
                for (Player viewer : Bukkit.getOnlinePlayers()) hide(viewer, hitbox);
            } else TaskScheduler.teleport(hitbox, base);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Create missing renderers lazily and update existing ones in place.     |
     * >------------------------------------------------------------------------<
     */
    private void renderLine(int index, Location position, String text) throws Exception {
        position.setYaw((float) config.getDouble("view.yaw"));
        position.setPitch((float) config.getDouble("view.pitch"));
        if (plugin.hooks().packets()) {
            if (packets.size() <= index)
                packets.add(plugin.hooks().virtual(owner, position, "ARMOR_STAND", "", true));
            VirtualEntity entity = packets.get(index);
            entity.move(position);
            entity.text(text);
            return;
        }
        boolean modern = Versions.MODERN && config.getBoolean("view.modern");
        if (lines.size() <= index) {
            Entity entity = Versions.display(position, modern ? "TEXT_DISPLAY" : "ARMOR_STAND");
            if (entity instanceof ArmorStand) {
                ArmorStand stand = (ArmorStand) entity;
                stand.setVisible(false);
                stand.setMarker(!config.getBoolean("view.interactive"));
                stand.setCustomNameVisible(true);
            }
            lines.add(entity);
            if (modern) panels.put(entity, new TextPanel(entity, config));
            for (Player viewer : Bukkit.getOnlinePlayers()) hide(viewer, entity);
        }
        Entity entity = lines.get(index);
        if (modern)
            panels.get(entity)
                    .update(
                            text,
                            position,
                            owner.getWorld() == position.getWorld()
                                    ? owner.getLocation().distance(position)
                                    : 0);
        else if (!text.equals(entity.getCustomName())) entity.setCustomName(text);
        if (!entity.getLocation().equals(position)) TaskScheduler.teleport(entity, position);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Transform eye-relative offsets into world coordinates.                 |
     * >------------------------------------------------------------------------<
     */
    private Location anchor(Location destination, int age) {
        String anchor = config.getString("view.anchor", "front");
        double height = config.getDouble("view.height");
        double side = config.getDouble("view.side");
        if (anchor.equals("fixed")) return destination.clone().add(side, height, 0);
        if (anchor.equals("block"))
            return destination.getBlock().getLocation().add(0.5 + side, 1 + height, 0.5);
        Location eye = owner.getEyeLocation();
        if (anchor.equals("orbit")) {
            eye.setYaw((float) (age * config.getDouble("view.orbit-speed") / 20));
            eye.setPitch(0);
        }
        ViewAnchor delta =
                ViewAnchor.offset(
                        anchor,
                        eye.getYaw(),
                        eye.getPitch(),
                        config.getDouble("view.distance"),
                        side,
                        height,
                        config.getDouble("view.horizontal-offset"),
                        config.getDouble("view.vertical-offset"));
        return eye.add(delta.x, delta.y, delta.z);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Remove every display layer before switching renderer or stage.         |
     * >------------------------------------------------------------------------<
     */
    public void clear() {
        for (Entity line : lines) line.remove();
        for (VirtualEntity entity : packets) entity.remove();
        panels.clear();
        lines.clear();
        packets.clear();
        if (icon != null) icon.remove();
        if (hitbox != null) hitbox.remove();
        icon = hitbox = null;
    }
}
