package ir.devwebs.helpgen.spigot.menu;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Player-facing paginated menu and navigation controls.                  |
 * >------------------------------------------------------------------------<
 */
public final class CatalogMenu {
    private final HelpGen plugin;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize CatalogMenu with plugin.                                    |
     * >------------------------------------------------------------------------<
     */
    public CatalogMenu(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Look up layout overrides before binding the player action.             |
     * >------------------------------------------------------------------------<
     */
    private void control(
            Menu menu,
            int base,
            String action,
            int slot,
            Material icon,
            String label,
            Menu.Action click) {
        String path = "menu.controls." + action;
        int offset = plugin.settings().getInt(path + ".slot", slot);
        Material material =
                Material.matchMaterial(plugin.settings().getString(path + ".icon", icon.name()));
        menu.button(
                base + offset,
                material,
                label,
                click,
                Lang.raw(
                        "style."
                                + (Arrays.asList("close", "next", "back").contains(action)
                                        ? action
                                        : action.equals("toggle") ? "switch" : "action")));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reserve the last row for controls and resolve colliding lesson slots   |
     * | in order.                                                              |
     * >------------------------------------------------------------------------<
     */
    public void catalog(Player p, int page) {
        ConfigurationSection options = plugin.settings().getConfigurationSection("menu");
        int capacity = (options.getInt("rows") - 1) * 9;
        Menu menu =
                new Menu(
                        "catalog",
                        Lang.config(plugin.settings(), "menu.title", "players.title"),
                        capacity + 9,
                        false);
        Set<Integer> occupied = new HashSet<>();
        int max = 0;
        for (String id : plugin.playback().tutorials()) {
            ConfigurationSection t = plugin.settings().getConfigurationSection("tutorials." + id);
            if (t.getBoolean("draft") || !t.getBoolean("enabled") || !t.getBoolean("menu.visible"))
                continue;
            boolean allowed = plugin.playback().allowed(p, t);
            if (!allowed && !options.getBoolean("show-locked")) continue;
            int slot = t.getInt("menu.slot");
            while (!occupied.add(slot)) slot++;
            max = Math.max(max, slot);
            if (slot / capacity != page) continue;
            int runs = plugin.playback().completions(p.getUniqueId(), id);
            List<String> lore = new ArrayList<>();
            for (String line : t.getStringList("menu.lore")) {
                lore.add(
                        plugin.words()
                                .format(
                                        p,
                                        line,
                                        id,
                                        t.getString("mode"),
                                        0,
                                        t.getStringList("order").size(),
                                        runs));
            }
            if (!allowed)
                lore.add(Lang.config(plugin.settings(), "settings.locked", "gameplay.locked"));
            menu.button(
                    slot % capacity,
                    allowed ? Material.matchMaterial(t.getString("menu.icon")) : Material.BARRIER,
                    t.getString("menu.title"),
                    r -> {
                        p.closeInventory();
                        plugin.playback().start(p.getUniqueId(), id);
                    },
                    lore.toArray(new String[0]));
        }
        if (page > 0)
            control(
                    menu,
                    capacity,
                    "back",
                    0,
                    Material.ARROW,
                    Lang.config(plugin.settings(), "menu.back-label", "players.back-label"),
                    r -> catalog(p, page - 1));
        if (max / capacity > page)
            control(
                    menu,
                    capacity,
                    "next",
                    8,
                    Material.ARROW,
                    Lang.config(plugin.settings(), "menu.next-label", "players.next-label"),
                    r -> catalog(p, page + 1));
        if (plugin.playback().active(p.getUniqueId()).isPresent()) {
            control(
                    menu,
                    capacity,
                    "stop",
                    2,
                    Material.REDSTONE,
                    Lang.config(plugin.settings(), "menu.stop-label", "players.stop-label"),
                    r -> {
                        p.closeInventory();
                        plugin.playback().control(p, "stop");
                    });
            control(
                    menu,
                    capacity,
                    "pause",
                    3,
                    Material.CLOCK,
                    Lang.config(plugin.settings(), "menu.pause-label", "players.pause-label"),
                    r -> {
                        plugin.playback()
                                .control(p, plugin.playback().paused(p) ? "resume" : "pause");
                        p.closeInventory();
                    });
        }
        control(
                menu,
                capacity,
                "close",
                4,
                Material.BARRIER,
                Lang.config(plugin.settings(), "menu.close-label", "players.close-label"),
                r -> p.closeInventory());
        String enabled = String.valueOf(!plugin.data(p.getUniqueId()).getBoolean("opt-out"));
        control(
                menu,
                capacity,
                "toggle",
                6,
                Material.LEVER,
                Lang.config(plugin.settings(), "menu.toggle-label", "players.toggle-label")
                        .replace("{enabled}", enabled),
                r -> {
                    plugin.playback().control(p, "toggle");
                    catalog(p, page);
                });
        if (!menu.actions.containsKey(capacity + 1)
                || !plugin
                        .settings()
                        .getConfigurationSection("menu.controls")
                        .getKeys(false)
                        .stream()
                        .anyMatch(key -> options.getInt("controls." + key + ".slot") == 1)) {
            menu.button(
                    capacity + 1,
                    Material.BOOK,
                    Lang.raw("players.progress"),
                    r -> PlayerMenus.progress(plugin, p, "progress", "", 0));
        }
        if (options.getBoolean("handbook-visible", true)) {
            control(
                    menu,
                    capacity,
                    "handbook",
                    5,
                    Material.WRITABLE_BOOK,
                    Lang.config(plugin.settings(), "menu.handbook-label", "players.handbook-label"),
                    r -> plugin.menus().handbook(p));
        }
        menu.open(p);
    }
}
