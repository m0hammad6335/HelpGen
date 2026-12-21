package ir.devwebs.helpgen.spigot.menu;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.editor.Editor;
import ir.devwebs.helpgen.spigot.editor.EditorManager;
import ir.devwebs.helpgen.spigot.editor.Templates;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Admin palette for commands that operate on whole lessons or the        |
 * | server.                                                                |
 * >------------------------------------------------------------------------<
 */
public final class StudioMenu {
    private final HelpGen plugin;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize StudioMenu with plugin.                                     |
     * >------------------------------------------------------------------------<
     */
    public StudioMenu(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Each entry invokes the same handler used by command dispatch.          |
     * >------------------------------------------------------------------------<
     */
    public void open(Player p) {
        Menu menu = new Menu("studio", Lang.raw("editor.authoring-tools"), 54, true);
        int index = 0;
        for (String action : EditorManager.COMMANDS) {
            String hint = syntax(action);
            menu.button(
                    index++,
                    MenuIcons.command("/hg " + action),
                    "&b" + action,
                    right -> {
                        if (action.equals("favorite")) search(p, "", 0, true);
                        else if (action.equals("search"))
                            plugin.menus()
                                    .ask(
                                            p,
                                            Lang.raw("prompts.search-settings-or-values"),
                                            value -> search(p, value, 0, false));
                        else if (hint.isEmpty()) plugin.workshop().run(p, new String[] {action});
                        else
                            plugin.menus()
                                    .ask(
                                            p,
                                            action + " " + hint,
                                            value ->
                                                    plugin.workshop()
                                                            .run(
                                                                    p,
                                                                    (action + " " + value)
                                                                            .split(" +")));
                    },
                    hint);
        }
        menu.button(
                36,
                Material.LIME_DYE,
                Lang.raw("editor.new-pool"),
                r ->
                        plugin.menus()
                                .ask(
                                        p,
                                        Lang.raw("prompts.name-100-diamond-1-50-gold-ingot"),
                                        v -> {
                                            String[] entry = v.split(" ", 2);
                                            Schema.identifier(entry[0]);
                                            Schema.require(
                                                    entry.length == 2,
                                                    "Expected a name and a pool");
                                            plugin.edit(
                                                    copy ->
                                                            Editor.set(
                                                                    copy,
                                                                    "pools." + entry[0],
                                                                    entry[1],
                                                                    p));
                                        }));
        menu.button(
                37,
                Material.NAME_TAG,
                Lang.raw("editor.translate-caption"),
                r ->
                        plugin.menus()
                                .ask(
                                        p,
                                        Lang.raw(
                                                "prompts.lesson-stage-caption-number-language-text"),
                                        v -> {
                                            String[] args = v.split(" ", 5);
                                            Schema.require(
                                                    args.length == 5, "Incomplete translation");
                                            String path =
                                                    "tutorials."
                                                            + args[0]
                                                            + ".steps."
                                                            + args[1]
                                                            + ".texts."
                                                            + args[2]
                                                            + ".lang."
                                                            + args[3];
                                            plugin.edit(copy -> Editor.set(copy, path, args[4], p));
                                        }));
        menu.button(
                38,
                Material.CLOCK,
                Lang.raw("editor.record-camera"),
                r ->
                        plugin.menus()
                                .ask(
                                        p,
                                        Lang.raw("prompts.lesson-start-stop-save-stage"),
                                        v -> {
                                            String[] args = v.split(" ");
                                            plugin.recording()
                                                    .command(
                                                            p,
                                                            args[0],
                                                            args.length > 2 ? args[2] : "intro",
                                                            args[1]);
                                        }));
        menu.button(45, Material.ARROW, Lang.raw("editor.back-label"), r -> plugin.menus().home(p));
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Display the command arguments needed for this studio action.           |
     * >------------------------------------------------------------------------<
     */
    private String syntax(String op) {
        switch (op) {
            case "pack":
            case "undo":
            case "redo":
            case "web":
            case "backup":
            case "performance":
                return "";
            case "database":
                return Lang.raw("editor.migrate-source-target-url");
            case "director":
                return Lang.raw("editor.jump-pause-resume-back-seek-speed-value");
            case "skin":
                return Lang.raw("editor.name-username");
            case "template":
                return Lang.raw("editor.type-name") + Templates.names();
            case "rollback":
                return Lang.raw("editor.name-revision");
            case "duplicate":
                return Lang.raw("editor.name-copy");
            case "copy":
            case "paste":
                return Lang.raw("editor.lesson-steps-stage");
            case "toolbox":
            case "pathpreview":
                return Lang.raw("editor.lesson-stage");
            default:
                return Lang.raw("editor.lesson");
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Search names and scalar values. Never include a storage credential in  |
     * | a result.                                                              |
     * >------------------------------------------------------------------------<
     */
    public void search(Player p, String query, int page, boolean favorites) {
        Menu menu =
                new Menu(
                        "search",
                        favorites ? Lang.raw("editor.favorites") : Lang.raw("editor.search"),
                        54,
                        true);
        int index = 0;
        for (String path : plugin.settings().getKeys(true)) {
            if (path.startsWith("storage.") || path.equals("storage")) continue;
            boolean favorite =
                    plugin.data(p.getUniqueId()).getStringList("bookmarks").contains(path);
            String value =
                    plugin.settings().isConfigurationSection(path)
                            ? ""
                            : plugin.settings().getString(path, "");
            if (favorites
                    ? !favorite
                    : !(path + " " + value)
                            .toLowerCase(Locale.ROOT)
                            .contains(query.toLowerCase(Locale.ROOT))) continue;
            int slot = index++ - page * 45;
            if (slot < 0 || slot >= 45) continue;
            menu.button(
                    slot,
                    favorite ? Material.NETHER_STAR : Material.PAPER,
                    path,
                    right -> {
                        if (right) {
                            toggle(p, path);
                            search(p, query, page, favorites);
                        } else {
                            int split = path.lastIndexOf('.');
                            plugin.menus()
                                    .browse(
                                            p,
                                            plugin.settings().isConfigurationSection(path)
                                                    ? path
                                                    : split < 0 ? "" : path.substring(0, split),
                                            0);
                        }
                    },
                    "&7" + value,
                    Lang.raw("editor.right-click-to-bookmark"));
        }
        if (page > 0)
            menu.button(
                    45,
                    Material.ARROW,
                    Lang.raw("editor.back-label"),
                    r -> search(p, query, page - 1, favorites));
        if (index > (page + 1) * 45)
            menu.button(
                    53,
                    Material.ARROW,
                    Lang.raw("editor.next-label"),
                    r -> search(p, query, page + 1, favorites));
        menu.button(49, Material.BOOK, Lang.raw("editor.studio"), r -> open(p));
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Persist a path bookmark in the operator's personal record.             |
     * >------------------------------------------------------------------------<
     */
    public void toggle(Player p, String path) throws Exception {
        String key = plugin.settings().contains(path) ? path : "tutorials." + path;
        Schema.require(plugin.settings().contains(key), "Unknown bookmark");
        plugin.save(
                p.getUniqueId(),
                data -> {
                    List<String> list = data.getStringList("bookmarks");
                    if (!list.remove(key)) list.add(key);
                    data.set("bookmarks", list);
                });
    }
}
