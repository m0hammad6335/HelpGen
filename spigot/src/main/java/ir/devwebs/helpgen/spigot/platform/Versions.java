package ir.devwebs.helpgen.spigot.platform;

import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.reward.RewardManager;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;

/**
 * <------------------------------------------------------------------------>
 * | Isolate optional display methods so Spigot 1.16 can load the same      |
 * | classes.                                                               |
 * >------------------------------------------------------------------------<
 */
public final class Versions {
    public static final boolean MODERN = TaskScheduler.present("org.bukkit.entity.TextDisplay");

    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Versions utility class.                   |
     * >------------------------------------------------------------------------<
     */
    private Versions() {}

    /**
     * <------------------------------------------------------------------------>
     * | Discover optional modern display controls once, without linking old    |
     * | servers to the API.                                                    |
     * >------------------------------------------------------------------------<
     */
    private static Method displayOption(String name) {
        try {
            return Class.forName("org.bukkit.entity.Display").getMethod(name, int.class);
        } catch (ReflectiveOperationException | LinkageError unsupported) {
            return null;
        }
    }

    private static final Method TELEPORT_DURATION = displayOption("setTeleportDuration");
    private static final Method INTERPOLATION_DURATION = displayOption("setInterpolationDuration");

    /**
     * <------------------------------------------------------------------------>
     * | Spawn a temporary, gravity-free entity without saving it with the      |
     * | world.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public static Entity display(Location at, String kind) {
        Entity entity = at.getWorld().spawnEntity(at, EntityType.valueOf(kind));
        entity.setPersistent(false);
        entity.setGravity(false);
        entity.setInvulnerable(true);
        if (kind.endsWith("_DISPLAY")) {
            try {
                if (TELEPORT_DURATION != null) TELEPORT_DURATION.invoke(entity, 0);
                if (INTERPOLATION_DURATION != null) INTERPOLATION_DURATION.invoke(entity, 0);
            } catch (ReflectiveOperationException error) {
                entity.remove();
                throw new IllegalStateException("Display initialization failed", error);
            }
        }
        return entity;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Select an item, skull or block model for the caption header.           |
     * >------------------------------------------------------------------------<
     */
    public static Entity icon(Location at, String name) throws Exception {
        String[] parts = name.split(" ", 2);
        boolean block = parts[0].equalsIgnoreCase("block");
        boolean head = parts[0].equalsIgnoreCase("head");
        boolean itemPrefix = parts[0].equalsIgnoreCase("item");
        if (block || head || itemPrefix)
            Schema.require(
                    parts.length == 2 && !parts[1].trim().isEmpty(), "Invalid item: " + name);
        if (MODERN && block) {
            Material material = Material.matchMaterial(parts[1]);
            Schema.require(material != null && material.isBlock(), "Invalid item: " + name);
            org.bukkit.block.data.BlockData data = material.createBlockData();
            Entity icon = display(at, "BLOCK_DISPLAY");
            Class.forName("org.bukkit.entity.BlockDisplay")
                    .getMethod("setBlock", org.bukkit.block.data.BlockData.class)
                    .invoke(icon, data);
            return icon;
        }
        ItemStack item;
        if (head) {
            item = new ItemStack(Material.PLAYER_HEAD);
            org.bukkit.inventory.meta.SkullMeta meta =
                    (org.bukkit.inventory.meta.SkullMeta) item.getItemMeta();
            meta.setOwner(parts[1]);
            item.setItemMeta(meta);
        } else item = RewardManager.parse(block || itemPrefix ? parts[1] : name);
        if (MODERN) {
            Entity icon = display(at, "ITEM_DISPLAY");
            Class.forName("org.bukkit.entity.ItemDisplay")
                    .getMethod("setItemStack", ItemStack.class)
                    .invoke(icon, item);
            return icon;
        }
        ArmorStand stand = (ArmorStand) display(at, "ARMOR_STAND");
        stand.setVisible(false);
        stand.setMarker(true);
        stand.getEquipment().setHelmet(item);
        return stand;
    }
}
