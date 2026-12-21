package ir.devwebs.helpgen.spigot.menu;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.editor.ConfigEditor;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

final class ListMenu {
    private final HelpGen plugin;
    private final Player player;
    private final String path;
    private final int parent;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize ListMenu with plugin, player, path, parent.                 |
     * >------------------------------------------------------------------------<
     */
    ListMenu(HelpGen plugin, Player player, String path, int parent) {
        this.plugin = plugin;
        this.player = player;
        this.path = path;
        this.parent = parent;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Render one page of editable list entries with one-based positions.     |
     * >------------------------------------------------------------------------<
     */
    void open(int requested) {
        List<String> entries = plugin.settings().getStringList(path);
        int page = Math.min(requested, Math.max(0, entries.size() - 1) / 45);
        Menu menu =
                new Menu(
                        "list",
                        Lang.raw("editor.listTitle") + path.substring(path.lastIndexOf('.') + 1),
                        54,
                        true);
        for (int i = page * 45; i < Math.min(entries.size(), (page + 1) * 45); i++) {
            int index = i + 1;
            menu.button(
                    i % 45,
                    Material.PAPER,
                    Lang.raw("style.index", index, entries.get(i)),
                    right -> {
                        if (right) change("remove", String.valueOf(index), page);
                        else
                            plugin.menus()
                                    .ask(
                                            player,
                                            Lang.raw("prompts.value"),
                                            value -> change("replace", index + " " + value, page));
                    },
                    Lang.raw("editor.change"));
        }
        menu.button(
                45,
                Material.ARROW,
                Lang.raw("editor.back"),
                r ->
                        plugin.menus()
                                .browse(player, path.substring(0, path.lastIndexOf('.')), parent));
        if (page > 0)
            menu.button(46, Material.PAPER, Lang.raw("editor.previous"), r -> open(page - 1));
        int slot = 48;
        for (String action : new String[] {"append", "insert", "move"})
            menu.button(
                    slot++,
                    Material.WRITABLE_BOOK,
                    Lang.raw("editor." + action),
                    r ->
                            plugin.menus()
                                    .ask(
                                            player,
                                            Lang.raw(
                                                    "prompts."
                                                            + (action.equals("append")
                                                                    ? "value"
                                                                    : action)),
                                            value -> change(action, value, page)));
        if (entries.size() > (page + 1) * 45)
            menu.button(53, Material.PAPER, Lang.raw("editor.next"), r -> open(page + 1));
        menu.open(player);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Submit a validated list operation and reopen the same page.            |
     * >------------------------------------------------------------------------<
     */
    private void change(String action, String input, int page) throws Exception {
        plugin.edit(tree -> ConfigEditor.edit(tree, action, path, input, player));
        open(page);
    }
}
