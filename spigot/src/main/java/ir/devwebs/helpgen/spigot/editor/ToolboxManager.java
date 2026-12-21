package ir.devwebs.helpgen.spigot.editor;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.camera.Locations;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Tagged tools never capture interactions with ordinary player items.    |
 * >------------------------------------------------------------------------<
 */
public final class ToolboxManager implements Listener {
    private final HelpGen plugin;
    private final NamespacedKey key;
    private static final Material[] TOOLS = {
        Material.BLAZE_ROD,
        Material.ENDER_EYE,
        Material.CLOCK,
        Material.BOOK,
        Material.ARMOR_STAND,
        Material.EMERALD,
        Material.COMPASS,
        Material.REDSTONE,
        Material.NETHER_STAR
    };
    private static final String[] LABELS = {
        "route",
        "camera-pose",
        "timing",
        "caption",
        "npc",
        "rewards",
        "destination",
        "remove-stage",
        "preview"
    };

    /**
     * <------------------------------------------------------------------------>
     * | Initialize ToolboxManager with plugin.                                 |
     * >------------------------------------------------------------------------<
     */
    public ToolboxManager(HelpGen plugin) {
        this.plugin = plugin;
        key = new NamespacedKey(plugin, "toolbox");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Require enough free storage before issuing the kit.                    |
     * >------------------------------------------------------------------------<
     */
    public void give(Player player, String id, String stage) {
        Schema.require(
                plugin.settings().contains("tutorials." + id + ".steps." + stage), "Unknown stage");
        Schema.require(
                Arrays.stream(player.getInventory().getStorageContents())
                                .filter(Objects::isNull)
                                .count()
                        >= TOOLS.length,
                "Free 9 inventory slots");
        for (int i = 0; i < TOOLS.length; i++) {
            ItemStack item = new ItemStack(TOOLS[i]);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(Lang.text("style.name", Lang.text("tools." + LABELS[i])));
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.values());
            meta.setLore(Arrays.asList(id + " / " + stage, Lang.text("tools.click")));
            meta.getPersistentDataContainer()
                    .set(key, PersistentDataType.STRING, id + ":" + stage + ":" + i);
            item.setItemMeta(meta);
            player.getInventory().addItem(item);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve the stage from the tagged tool and recheck administrative      |
     * | access.                                                                |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void use(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta() || !event.getAction().name().startsWith("RIGHT"))
            return;
        String code =
                item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (code == null) return;
        event.setCancelled(true);
        Player p = event.getPlayer();
        if (!p.hasPermission("helpgen.admin")) return;
        String[] parts = code.split(":");
        String id = parts[0], stage = parts[1];
        String root = "tutorials." + id;
        String path = root + ".steps." + stage;
        String mode = plugin.settings().getString(root + ".mode");
        try {
            switch (Integer.parseInt(parts[2])) {
                case 0:
                    Location at =
                            event.getClickedBlock() == null
                                    ? p.getLocation()
                                    : event.getClickedBlock().getLocation().add(.5, 1, .5);
                    plugin.commands()
                            .admin(p, new String[] {mode, "path", id, stage, Locations.pack(at)});
                    break;
                case 1:
                    int index = Schema.keys(plugin.settings(), path + ".frames").size() + 1;
                    plugin.commands()
                            .admin(
                                    p,
                                    new String[] {
                                        mode, "frame", id, stage, String.valueOf(index), "1s"
                                    });
                    break;
                case 2:
                    plugin.menus().browse(p, path + ".frames", 0);
                    break;
                case 3:
                    plugin.menus()
                            .ask(
                                    p,
                                    Lang.raw("tools.caption"),
                                    value ->
                                            plugin.commands()
                                                    .admin(
                                                            p,
                                                            new String[] {
                                                                mode, "text", id, stage, "1", "5s",
                                                                value
                                                            }));
                    break;
                case 4:
                    plugin.edit(c -> c.set(path + ".mode", "npc"));
                    plugin.menus().browse(p, root + ".npc", 0);
                    break;
                case 5:
                    plugin.menus().rewards(p, id);
                    break;
                case 6:
                    plugin.commands().admin(p, new String[] {mode, "loc", id, stage});
                    break;
                case 7:
                    plugin.menus()
                            .ask(
                                    p,
                                    Lang.raw("prompts.removeStage", stage),
                                    value -> {
                                        if (stage.equals(value))
                                            plugin.commands()
                                                    .admin(
                                                            p,
                                                            new String[] {
                                                                mode, "remove", id, stage
                                                            });
                                    });
                    break;
                case 8:
                    plugin.playback().launch(p, id, true, false, stage);
                    break;
                default:
                    break;
            }
        } catch (Exception failure) {
            Lang.error(p, failure);
        }
    }
}
