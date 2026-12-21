package ir.devwebs.helpgen.spigot.command;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Report the committed result. Never echo connection details, secrets or |
 * | the raw command string.                                                |
 * >------------------------------------------------------------------------<
 */
public final class CommandFeedback {
    /**
     * <------------------------------------------------------------------------>
     * | Static feedback helpers need no persistent state.                      |
     * >------------------------------------------------------------------------<
     */
    private CommandFeedback() {}

    /**
     * <------------------------------------------------------------------------>
     * | Show editable paths verbatim. Bound long values to one chat line.      |
     * >------------------------------------------------------------------------<
     */
    public static void setting(HelpGen plugin, CommandSender sender, String key) {
        Object value = plugin.settings().get(key);
        if (value == null) {
            Lang.send(sender, "feedback.cleared", key);
            return;
        }
        if (key.startsWith("storage.")
                || key.equals("settings.resource-pack")
                || key.startsWith("workflows.")
                || key.contains(".commands")
                || key.contains(".actions.")) {
            Lang.send(sender, "feedback.private", key);
            return;
        }
        if (value instanceof List) {
            Lang.send(sender, "feedback.list", key, ((List<?>) value).size());
            return;
        }
        String text =
                value instanceof ItemStack
                        ? ((ItemStack) value).getType().name()
                                + " × "
                                + ((ItemStack) value).getAmount()
                        : String.valueOf(value);
        text = text.replace('\n', ' ').replace('\r', ' ').replace('§', '&').replace('&', '＆');
        if (text.length() > 80) text = text.substring(0, 77) + "...";
        Lang.send(sender, "feedback.setting", key, text.isEmpty() ? "''" : text);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Read the stage after editing so deleted cues and renumbered lists      |
     * | report their final counts.                                             |
     * >------------------------------------------------------------------------<
     */
    static void lesson(HelpGen plugin, CommandSender sender, String[] a) {
        if (a[0].equalsIgnoreCase("reload")) {
            Lang.send(sender, "feedback.reload", plugin.playback().tutorials().size());
            return;
        }
        String id = a[2], path = "tutorials." + id + ".", stage = a.length > 3 ? a[3] : "";
        String key = path + "steps." + stage + ".";
        ConfigurationSection root = plugin.settings();
        switch (a[1]) {
            case "set":
                setting(plugin, sender, path + stage);
                return;
            case "reward":
                setting(plugin, sender, path + "reward." + stage);
                return;
            case "create":
                Lang.send(sender, "feedback.create", id, a[0]);
                return;
            case "delete":
                Lang.send(sender, "feedback.delete", id);
                return;
            case "loc":
                Lang.send(sender, "feedback.loc", id, stage, root.getString(key + "loc"));
                return;
            case "command":
            case "wand":
                Lang.send(sender, "feedback." + a[1], id, stage);
                return;
            case "path":
                Lang.send(
                        sender,
                        "feedback.path",
                        id,
                        stage,
                        root.getStringList(key + "path").size());
                return;
            case "frame":
            case "text":
            case "task":
                String group = key + a[1] + "s";
                boolean removed =
                        a[1].equals("task")
                                ? a[5].equals("clear")
                                : ir.devwebs.helpgen.core.Timeline.ticks(a[5]) == 0;
                Lang.send(
                        sender,
                        removed ? "feedback.removed" : "feedback.cue",
                        id,
                        stage,
                        a[1],
                        a[4],
                        a[1].equals("task")
                                ? root.getStringList(group).size()
                                : Schema.keys(root, group).size());
                return;
            default:
                Lang.send(
                        sender,
                        "feedback." + a[1],
                        id,
                        stage,
                        root.getStringList(path + "order").size(),
                        root.getStringList(path + "order").indexOf(stage) + 1);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Read-only reports and menus already communicate their result. Avoid    |
     * | duplicate success messages.                                            |
     * >------------------------------------------------------------------------<
     */
    static void tool(HelpGen plugin, CommandSender sender, String[] a) {
        String id = a.length > 1 ? a[1] : "", extra = a.length > 2 ? a[2] : "";
        switch (a[0]) {
            case "validate":
                if (id.isEmpty()) {
                    Lang.send(
                            sender, "feedback.validate-all", plugin.playback().tutorials().size());
                    return;
                }
                break;
            case "undo":
            case "redo":
            case "backup":
            case "rollback":
            case "publish":
            case "draft":
            case "duplicate":
            case "copy":
            case "paste":
            case "export":
            case "template":
            case "toolbox":
            case "director":
            case "pathpreview":
            case "skin":
            case "favorite":
                break;
            case "import":
                if (extra.isEmpty()) extra = id;
                break;
            default:
                return;
        }
        Lang.send(
                sender,
                "feedback." + a[0],
                id,
                extra,
                plugin.settings().getInt("tutorials." + id + ".revision"));
    }
}
