package ir.devwebs.helpgen.spigot.npc;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.platform.TaskScheduler;
import ir.devwebs.helpgen.spigot.text.Lang;
import ir.devwebs.helpgen.spigot.text.MessageManager;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.inventory.*;
import org.bukkit.plugin.Plugin;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Companion actors and equipment belong to a single lesson instance.     |
 * >------------------------------------------------------------------------<
 */
public final class Actors {
    private final HelpGen plugin;
    private final Player player;
    private final ConfigurationSection config;
    private final List<LivingEntity> cast = new ArrayList<>();
    private ArmorStand seat;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Actors with plugin, player, config.                         |
     * >------------------------------------------------------------------------<
     */
    public Actors(HelpGen plugin, Player player, ConfigurationSection config) {
        this.plugin = plugin;
        this.player = player;
        this.config = config;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Companion syntax is TYPE followed by the visible speaker name.         |
     * >------------------------------------------------------------------------<
     */
    public void move(Location anchor) throws Exception {
        int i = 0;
        for (String line : config.getStringList("npc.companions")) {
            String[] parts = line.split(" ", 2);
            Location point = anchor.clone().add((i % 2 == 0 ? 1 : -1) * (i / 2 + 1) * 1.5, 0, 0);
            if (i == cast.size()) {
                LivingEntity actor =
                        (LivingEntity)
                                point.getWorld().spawnEntity(point, EntityType.valueOf(parts[0]));
                cast.add(actor);
                actor.setPersistent(false);
                actor.setAI(false);
                actor.setGravity(false);
                actor.setInvulnerable(true);
                actor.setCollidable(false);
                actor.setSilent(true);
                if (parts.length > 1) {
                    actor.setCustomName(
                            MessageManager.color(
                                    Lang.style(parts[1]).replace("{player}", player.getName())));
                    actor.setCustomNameVisible(true);
                }
                for (Player viewer : Bukkit.getOnlinePlayers()) hide(viewer);
            } else TaskScheduler.teleport(cast.get(i), point);
            i++;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Populate only explicitly configured native equipment slots.            |
     * >------------------------------------------------------------------------<
     */
    public void equip(LivingEntity entity) throws Exception {
        EntityEquipment armor = entity.getEquipment();
        if (armor == null) return;
        for (String slot :
                Arrays.asList("helmet", "chestplate", "leggings", "boots", "hand", "offhand")) {
            String value = config.getString("npc." + slot, "");
            if (value.isEmpty()) continue;
            ItemStack item = plugin.hooks().item(value);
            switch (slot) {
                case "helmet":
                    armor.setHelmet(item);
                    break;
                case "chestplate":
                    armor.setChestplate(item);
                    break;
                case "leggings":
                    armor.setLeggings(item);
                    break;
                case "boots":
                    armor.setBoots(item);
                    break;
                case "hand":
                    armor.setItemInMainHand(item);
                    break;
                case "offhand":
                    armor.setItemInOffHand(item);
                    break;
                default:
                    break;
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Native actions are used when supported by the selected living model.   |
     * >------------------------------------------------------------------------<
     */
    public void emote(LivingEntity entity, String action) {
        if (seat != null) {
            seat.remove();
            seat = null;
        }
        if (entity instanceof Player) ((Player) entity).setSneaking(action.equals("sneak"));
        switch (action) {
            case "sit":
                seat =
                        entity.getWorld()
                                .spawn(entity.getLocation().subtract(0, .5, 0), ArmorStand.class);
                seat.setPersistent(false);
                seat.setVisible(false);
                seat.setGravity(false);
                seat.setMarker(true);
                seat.addPassenger(entity);
                break;
            case "wave":
            case "point":
                entity.swingMainHand();
                if (action.equals("wave"))
                    plugin.tasks()
                            .later(
                                    player,
                                    () -> {
                                        if (entity.isValid()) entity.swingMainHand();
                                    },
                                    8);
                break;
            case "offhand":
                entity.swingOffHand();
                break;
            case "sleep":
                if (entity instanceof Player) ((Player) entity).sleep(entity.getLocation(), true);
                if (entity instanceof Villager) ((Villager) entity).sleep(entity.getLocation());
                break;
            default:
                break;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Recognize companion models and the auxiliary seat.                     |
     * >------------------------------------------------------------------------<
     */
    public boolean owns(Entity entity) {
        return cast.contains(entity) || entity.equals(seat);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Suppress the cast on non-owner clients.                                |
     * >------------------------------------------------------------------------<
     */
    public void hide(Player viewer) throws Exception {
        if (viewer.equals(player)) return;
        java.lang.reflect.Method hide;
        try {
            hide = Player.class.getMethod("hideEntity", Plugin.class, Entity.class);
        } catch (NoSuchMethodException unavailable) {
            return;
        }
        if (seat != null) hide.invoke(viewer, plugin, seat);
        for (Entity actor : cast) hide.invoke(viewer, plugin, actor);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Remove the complete cast and any temporary seat.                       |
     * >------------------------------------------------------------------------<
     */
    public void clear() {
        for (Entity actor : cast) actor.remove();
        cast.clear();
        if (seat != null) seat.remove();
        seat = null;
    }
}
