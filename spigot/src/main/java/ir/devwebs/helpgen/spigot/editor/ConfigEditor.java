package ir.devwebs.helpgen.spigot.editor;

import ir.devwebs.helpgen.core.config.ListEditor;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.*;

public final class ConfigEditor {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the ConfigEditor utility class.               |
     * >------------------------------------------------------------------------<
     */
    private ConfigEditor() {}

    /**
     * <------------------------------------------------------------------------>
     * | Resolve a help folder alias after verifying the stored lesson mode.    |
     * >------------------------------------------------------------------------<
     */
    public static String path(ConfigurationSection root, String input) {
        if (!input.startsWith("help.")) return input;
        String[] parts = input.split("\\.", 4);
        Schema.require(parts.length >= 3, "Expected help.mode.id");
        String base = "tutorials." + parts[2];
        Schema.require(parts[1].equals(root.getString(base + ".mode")), "Wrong mode");
        return base + (parts.length == 4 ? "." + parts[3] : "");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check whether a user-defined entry may be created or removed.          |
     * >------------------------------------------------------------------------<
     */
    public static boolean dynamic(String name) {
        return name.matches(
                "(skins|pools|workflows)\\.[a-z0-9_-]+|tutorials\\.[^.]+\\.steps\\.[^.]+\\.texts\\.\\d+\\.lang\\.[a-z_]+");
    }

    /**
     * <------------------------------------------------------------------------>
     * | All list operations and scalar edits pass through the same validated   |
     * | snapshot.                                                              |
     * >------------------------------------------------------------------------<
     */
    public static void edit(
            YamlConfiguration tree, String op, String input, String value, CommandSender sender) {
        String key = path(tree, input);
        Schema.require(
                !key.equals("settings.language") && !key.equals("schema"), "Read-only setting");
        if (op.equals("set")) Editor.set(tree, key, value, sender);
        else if (op.equals("toggle")) {
            Schema.require(tree.isBoolean(key), "Expected a boolean");
            tree.set(key, !tree.getBoolean(key));
        } else if (op.equals("unset")) {
            Schema.require(dynamic(key) && tree.contains(key), "Unknown setting: " + key);
            tree.set(key, null);
        } else {
            Schema.require(tree.isList(key), "Expected a list");
            tree.set(key, ListEditor.edit(tree.getStringList(key), op, value));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply one permission-checked configuration request to a detached       |
     * | snapshot.                                                              |
     * >------------------------------------------------------------------------<
     */
    public static void run(HelpGen plugin, CommandSender sender, String[] args) throws Exception {
        if (args.length == 1) {
            plugin.menus().browse(Editor.player(sender), "", 0);
            return;
        }
        Schema.require(args.length >= 3, "/hg config <action> <path> [value]");
        String key = path(plugin.settings(), args[2]);
        String op = args[1];
        if (op.equals("get")) {
            Schema.require(!key.equals("storage.password"), "Hidden");
            Object value = plugin.settings().get(key);
            Schema.require(value != null, "Unknown setting: " + key);
            Lang.send(
                    sender,
                    "reports.property",
                    key,
                    value instanceof ConfigurationSection
                            ? ((ConfigurationSection) value).getKeys(false)
                            : value);
            return;
        }
        String input = (op.equals("toggle") || op.equals("unset")) ? "" : Editor.join(args, 3);
        if (key.equals("settings.language") && op.equals("set"))
            plugin.configs().switchLanguage(sender, input);
        else plugin.edit(tree -> edit(tree, op, key, input, sender));
        ir.devwebs.helpgen.spigot.command.CommandFeedback.setting(plugin, sender, key);
    }
}
