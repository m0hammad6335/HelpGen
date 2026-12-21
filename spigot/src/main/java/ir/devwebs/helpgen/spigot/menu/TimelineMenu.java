package ir.devwebs.helpgen.spigot.menu;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | One row per stage. Two clicks move a virtual icon without moving real  |
 * | items.                                                                 |
 * >------------------------------------------------------------------------<
 */
public final class TimelineMenu {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the TimelineMenu utility class.               |
     * >------------------------------------------------------------------------<
     */
    private TimelineMenu() {}

    /**
     * <------------------------------------------------------------------------>
     * | Display five stages with links to their frame, text and effect         |
     * | editors.                                                               |
     * >------------------------------------------------------------------------<
     */
    public static void open(HelpGen plugin, Player player, String id, int page) {
        String root = "tutorials." + id;
        ConfigurationSection lesson = plugin.settings().getConfigurationSection(root);
        Schema.require(lesson != null, "Unknown lesson");
        Menu menu = new Menu("timeline", Lang.raw("editor.timeline-label") + id, 54, true);
        int[] selected = {-1};
        List<String> order = lesson.getStringList("order");
        for (int i = page * 5; i < Math.min(order.size(), page * 5 + 5); i++) {
            int index = i;
            int slot = i % 5 * 9;
            String name = order.get(i);
            String path = root + ".steps." + name;
            menu.button(
                    slot,
                    Material.BOOK,
                    "&b" + name,
                    right -> {
                        if (right) plugin.menus().browse(player, path, 0);
                        else if (selected[0] == -1) {
                            selected[0] = index;
                            Lang.send(player, "chat.picked", name);
                        } else {
                            Collections.swap(order, selected[0], index);
                            plugin.edit(copy -> copy.set(root + ".order", order));
                            open(plugin, player, id, page);
                        }
                    },
                    Lang.raw("editor.pick-up-then-click-another-stage"),
                    Lang.raw("editor.right-click-to-edit"));
            menu.button(
                    slot + 1,
                    Material.ENDER_EYE,
                    Lang.raw("editor.preview-label"),
                    right -> {
                        player.closeInventory();
                        plugin.playback().launch(player, id, true, false, name);
                    });
            menu.button(
                    slot + 2,
                    Material.CLOCK,
                    Lang.raw("editor.frames")
                            + Schema.keys(plugin.settings(), path + ".frames").size(),
                    r -> plugin.menus().browse(player, path + ".frames", 0));
            menu.button(
                    slot + 3,
                    Material.PAPER,
                    Lang.raw("editor.captions")
                            + Schema.keys(plugin.settings(), path + ".texts").size(),
                    r -> plugin.menus().browse(player, path + ".texts", 0));
            menu.button(
                    slot + 4,
                    Material.FIREWORK_STAR,
                    Lang.raw("editor.effects"),
                    r -> plugin.menus().browse(player, path, 0));
            menu.button(
                    slot + 5,
                    Material.BLAZE_ROD,
                    Lang.raw("editor.toolbox"),
                    r -> plugin.workshop().toolbox.give(player, id, name));
            menu.button(
                    slot + 6,
                    Material.COMPASS,
                    Lang.raw("editor.show-path"),
                    r -> plugin.workshop().run(player, new String[] {"pathpreview", id, name}));
        }
        menu.button(
                49,
                Material.ARROW,
                Lang.raw("editor.editor"),
                r -> plugin.menus().browse(player, root, 0));
        if (page > 0)
            menu.button(
                    45,
                    Material.PAPER,
                    Lang.raw("editor.previous-label"),
                    r -> open(plugin, player, id, page - 1));
        if (order.size() > page * 5 + 5)
            menu.button(
                    53,
                    Material.PAPER,
                    Lang.raw("editor.next-label"),
                    r -> open(plugin, player, id, page + 1));
        menu.open(player);
    }
}
