package ir.devwebs.helpgen.spigot.menu;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.editor.Editor;
import ir.devwebs.helpgen.spigot.reward.RewardManager;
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
 * | Copies items without withdrawing them from the administrator's         |
 * | inventory.                                                             |
 * >------------------------------------------------------------------------<
 */
public final class RewardMenu {
    private final HelpGen plugin;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize RewardMenu with plugin.                                     |
     * >------------------------------------------------------------------------<
     */
    public RewardMenu(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Map this page to absolute reward slots and make copies of edited       |
     * | items.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public void rewards(Player p, String id, int page) {
        String path = "tutorials." + id;
        ConfigurationSection t = plugin.settings().getConfigurationSection(path);
        Menu menu = new Menu("rewards", Lang.raw("rewards.rewards") + id, 27, true);
        menu.rewardId = id;
        menu.rewardPage = page;
        if (page > 0)
            menu.button(
                    19,
                    Material.PAPER,
                    Lang.raw("rewards.previous"),
                    r -> rewards(p, id, page - 1));
        menu.button(25, Material.PAPER, Lang.raw("rewards.next"), r -> rewards(p, id, page + 1));
        for (int slot = 1; slot <= 18; slot++) {
            int number = slot + page * 18;
            ItemStack item = RewardManager.item(t, number);
            Menu.Action edit =
                    right -> {
                        if (right) {
                            plugin.edit(copy -> copy.set(path + ".reward.items." + number, null));
                            rewards(p, id, page);
                        } else
                            plugin.menus()
                                    .ask(
                                            p,
                                            Lang.raw("prompts.item-diamond-2-hand-or-clear"),
                                            value -> {
                                                plugin.edit(
                                                        copy ->
                                                                Editor.set(
                                                                        copy,
                                                                        path
                                                                                + ".reward.items."
                                                                                + number,
                                                                        value,
                                                                        p));
                                                rewards(p, id, page);
                                            });
                    };
            if (item == null)
                menu.button(
                        slot - 1,
                        Material.GRAY_STAINED_GLASS_PANE,
                        Lang.raw("rewards.slot") + number,
                        edit);
            else menu.put(slot - 1, item, edit);
        }
        menu.button(
                18,
                Material.ARROW,
                Lang.raw("rewards.back"),
                r -> plugin.menus().browse(p, path, 0));
        menu.button(
                20,
                Material.LEVER,
                Lang.raw("rewards.enabled") + t.getBoolean("reward.enabled"),
                r -> {
                    plugin.edit(
                            copy ->
                                    copy.set(
                                            path + ".reward.enabled",
                                            !t.getBoolean("reward.enabled")));
                    rewards(p, id, page);
                });
        menu.button(
                22,
                Material.GOLD_INGOT,
                Lang.raw("rewards.money") + t.getDouble("reward.money"),
                r ->
                        plugin.menus()
                                .ask(
                                        p,
                                        Lang.raw("prompts.amount"),
                                        value -> {
                                            plugin.edit(
                                                    copy ->
                                                            Editor.set(
                                                                    copy,
                                                                    path + ".reward.money",
                                                                    value,
                                                                    p));
                                            rewards(p, id, page);
                                        }));
        menu.button(
                24,
                Material.COMPARATOR,
                Lang.raw("rewards.all-reward-settings"),
                r -> plugin.menus().browse(p, path + ".reward", 0));
        menu.button(
                26,
                Material.BOOK,
                Lang.raw("rewards.copy-from-your-inventory"),
                r -> {},
                Lang.raw("rewards.right-click-a-reward-to-remove"));
        menu.open(p);
    }
}
