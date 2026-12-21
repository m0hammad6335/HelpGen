package ir.devwebs.helpgen.spigot.command;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.camera.Locations;
import ir.devwebs.helpgen.spigot.config.Defaults;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.editor.Editor;
import ir.devwebs.helpgen.spigot.editor.EditorManager;
import ir.devwebs.helpgen.spigot.menu.PlayerMenus;
import ir.devwebs.helpgen.spigot.text.Lang;

import net.md_5.bungee.api.chat.*;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | The dispatcher is also used for inventory actions and captured editor  |
 * | input.                                                                 |
 * >------------------------------------------------------------------------<
 */
public final class CommandManager implements TabExecutor, Listener {
    private final HelpGen plugin;
    private final NamespacedKey wand;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize CommandManager with plugin.                                 |
     * >------------------------------------------------------------------------<
     */
    public CommandManager(HelpGen plugin) {
        this.plugin = plugin;
        wand = new NamespacedKey(plugin, "route");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Report invalid arguments to the sender without aborting command        |
     * | dispatch.                                                              |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        try {
            if (args.length > 0 && args[args.length - 1].equals(Lang.hint("enter")))
                args = Arrays.copyOf(args, args.length - 1);
            if (command.getName().equals("tutorial")) tutorial(Editor.player(sender), args);
            else {
                admin(sender, args);
                if (sender instanceof Player)
                    plugin.interactions().applied((Player) sender, label, args);
            }
        } catch (Exception failure) {
            Lang.error(sender, failure);
        }
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve player controls before treating a token as a tutorial name.    |
     * >------------------------------------------------------------------------<
     */
    public void tutorial(Player player, String[] args) throws Exception {
        Schema.require(player.hasPermission("helpgen.use"), "Permission denied");
        if (args.length > 0
                && (args[0].equalsIgnoreCase("use") || args[0].equalsIgnoreCase("docs"))) {
            if (!player.hasPermission("helpgen.admin")) {
                plugin.playback()
                        .start(
                                player.getUniqueId(),
                                plugin.settings()
                                        .getString("handbook.player-lesson", "docs_player"));
            } else if (args.length == 1) plugin.menus().handbook(player);
            else {
                String mode = args[1].toLowerCase(Locale.ROOT);
                Schema.require(Defaults.MODES.contains(mode), "/tutorial use [npc|spect|view]");
                plugin.playback()
                        .start(
                                player.getUniqueId(),
                                plugin.settings().getString("handbook." + mode + ".lesson"));
            }
            return;
        }
        if (args.length > 0 && PlayerMenus.command(plugin, player, args)) return;
        if (args.length == 0 || args[0].equals("menu") || args[0].equals("list")) {
            plugin.menus().catalog(player, 0);
        } else if (Defaults.RESERVED.contains(args[0])) plugin.playback().control(player, args[0]);
        else plugin.playback().start(player.getUniqueId(), args[0].toLowerCase(Locale.ROOT));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Dispatch a GUI or workflow command with the original sender's          |
     * | permissions.                                                           |
     * >------------------------------------------------------------------------<
     */
    public void executeLine(CommandSender sender, String line, boolean workflow) throws Exception {
        String[] parts = line.trim().replaceFirst("^/", "").split(" +");
        if (parts[0].equalsIgnoreCase("tutorial")) {
            tutorial(Editor.player(sender), Arrays.copyOfRange(parts, 1, parts.length));
            return;
        }
        if (parts[0].equalsIgnoreCase("hg") || parts[0].equalsIgnoreCase("helpgen"))
            parts = Arrays.copyOfRange(parts, 1, parts.length);
        Schema.require(
                !workflow || parts.length == 0 || !parts[0].equalsIgnoreCase("workflow"),
                "Recursive workflow");
        admin(sender, parts);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check permission again because GUI actions can also reach this method. |
     * >------------------------------------------------------------------------<
     */
    public void admin(CommandSender sender, String[] args) throws Exception {
        Schema.require(sender.hasPermission("helpgen.admin"), "Permission denied");
        String root = args.length == 0 ? "menu" : args[0].toLowerCase(Locale.ROOT);
        if (root.equals("workflow")) {
            if (args.length == 1) {
                plugin.menus().workflows(Editor.player(sender), 0);
                return;
            }
            Schema.identifier(args[1]);
            List<String> lines = plugin.settings().getStringList("workflows." + args[1]);
            Schema.require(!lines.isEmpty(), "Empty or unknown workflow");
            for (String line : lines) executeLine(sender, line, true);
            Lang.send(sender, "feedback.workflow", args[1], lines.size());
            return;
        }
        if (EditorManager.COMMANDS.contains(root)) {
            plugin.workshop().run(sender, args);
            CommandFeedback.tool(plugin, sender, args);
            return;
        }
        switch (root) {
            case "lab":
                Schema.require(args.length == 2, "/hg lab <view|spect|npc>");
                String draft =
                        ir.devwebs.helpgen.spigot.config.CourseLab.open(
                                plugin, Editor.player(sender), args[1]);
                Lang.send(sender, "feedback.lab", draft, args[1]);
                return;
            case "menu":
                plugin.menus().home(Editor.player(sender));
                return;
            case "help":
                if (sender instanceof Player) plugin.menus().help((Player) sender);
                else
                    sender.sendMessage(
                            plugin.settings()
                                    .getStringList("handbook.commands")
                                    .toArray(new String[0]));
                return;
            case "reload":
                plugin.reloadSettings();
                break;
            case "list":
                Lang.send(sender, "reports.list", plugin.playback().tutorials());
                return;
            case "lang":
                Schema.require(sender.isOp(), "Operator required");
                if (args.length == 1) {
                    plugin.menus().language(Editor.player(sender), 0);
                    return;
                }
                Schema.require(args.length == 2, "/hg lang <name>");
                plugin.configs().switchLanguage(sender, args[1]);
                Lang.send(sender, "chat.language", args[1]);
                return;
            case "config":
                ir.devwebs.helpgen.spigot.editor.ConfigEditor.run(plugin, sender, args);
                return;
            default:
                Schema.require(Defaults.MODES.contains(root), "/hg help");
                if (args.length == 1) {
                    plugin.menus().mode(Editor.player(sender), root, 0);
                    return;
                }
                Schema.require(args.length >= 3, "/hg " + root + " <action> <name>");
                String action = args[1];
                String id = args[2];
                Schema.identifier(id);
                String path = "tutorials." + id;
                ConfigurationSection t = plugin.settings().getConfigurationSection(path);
                if (action.equals("create")) {
                    Schema.require(t == null, "Already exists");
                    Schema.require(!id.equals("docs"), "Reserved name: docs");
                    plugin.edit(
                            copy ->
                                    Defaults.tutorial(
                                            copy, id, root, plugin.playback().tutorials().size()));
                    break;
                }
                Schema.require(
                        t != null && root.equals(t.getString("mode")),
                        "Unknown " + root + " tutorial");
                switch (action) {
                    case "command":
                        Schema.require(args.length == 4, "Expected command alias");
                        Schema.identifier(args[3]);
                        plugin.edit(
                                copy ->
                                        ir.devwebs.helpgen.spigot.editor.ConfigEditor.edit(
                                                copy,
                                                "append",
                                                path + ".commands",
                                                args[3],
                                                sender));
                        break;
                    case "record":
                        Schema.require(args.length >= 4, "Expected start, stop or save");
                        plugin.recording()
                                .command(
                                        Editor.player(sender),
                                        id,
                                        args.length > 4 ? args[4] : "intro",
                                        args[3]);
                        return;
                    case "editor":
                        plugin.menus().browse(Editor.player(sender), path, 0);
                        return;
                    case "preview":
                        Schema.require(
                                plugin.playback().begin(Editor.player(sender), id, true),
                                "Preview could not start");
                        return;
                    case "info":
                        info(sender, t, args);
                        return;
                    case "delete":
                        plugin.edit(copy -> copy.set(path, null));
                        break;
                    case "reward":
                        if (args.length == 3) {
                            plugin.menus().rewards(Editor.player(sender), id);
                            return;
                        }
                        plugin.edit(
                                copy ->
                                        Editor.set(
                                                copy,
                                                path + ".reward." + args[3],
                                                Editor.join(args, 4),
                                                sender));
                        break;
                    case "wand":
                        Schema.require(
                                args.length == 4 && t.getStringList("order").contains(args[3]),
                                "Expected stage");
                        giveWand(Editor.player(sender), id, args[3]);
                        break;
                    case "set":
                        Schema.require(args.length > 4, "Expected setting and value");
                        plugin.edit(
                                copy ->
                                        Editor.set(
                                                copy,
                                                path + "." + args[3],
                                                Editor.join(args, 4),
                                                sender));
                        break;
                    default:
                        plugin.edit(
                                copy ->
                                        Editor.stage(
                                                copy.getConfigurationSection(path),
                                                action,
                                                args,
                                                sender));
                }
        }
        CommandFeedback.lesson(plugin, sender, args);
    }

    /**
     * <------------------------------------------------------------------------>
     * | List leaf settings and attach actionable shortcuts for in-game         |
     * | senders.                                                               |
     * >------------------------------------------------------------------------<
     */
    private void info(CommandSender sender, ConfigurationSection t, String[] args) {
        ConfigurationSection section =
                args.length > 3 ? t.getConfigurationSection("steps." + args[3]) : t;
        Schema.require(section != null, "Unknown stage");
        for (String key : section.getKeys(true)) {
            if (!section.isConfigurationSection(key))
                Lang.send(sender, "reports.property", key, section.get(key));
        }
        if (sender instanceof Player) {
            for (String action : Arrays.asList("editor", "preview", "reward")) {
                TextComponent button =
                        new TextComponent(Lang.text("chat.action", Lang.style(action)));
                button.setClickEvent(
                        new ClickEvent(
                                ClickEvent.Action.RUN_COMMAND,
                                "/hg " + args[0] + " " + action + " " + args[2]));
                ((Player) sender).spigot().sendMessage(button);
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Store the lesson and stage in persistent item data, independent of its |
     * | display name.                                                          |
     * >------------------------------------------------------------------------<
     */
    private void giveWand(Player player, String id, String stage) {
        ItemStack rod = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = rod.getItemMeta();
        meta.setDisplayName(Lang.text("tools.wand", id, stage));
        meta.setLore(Arrays.asList(Lang.text("tools.point"), Lang.text("tools.undo")));
        meta.addEnchant(Enchantment.DURABILITY, 1, true);
        meta.addItemFlags(ItemFlag.values());
        meta.getPersistentDataContainer().set(wand, PersistentDataType.STRING, id + ":" + stage);
        rod.setItemMeta(meta);
        Schema.require(player.getInventory().addItem(rod).isEmpty(), "Inventory full");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Append the selected block position, or remove the last point when      |
     * | sneaking.                                                              |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void wand(PlayerInteractEvent event) {
        if (event.getAction() != Action.LEFT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND)
            return;
        Player p = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta() || !p.hasPermission("helpgen.admin")) return;
        String link =
                item.getItemMeta()
                        .getPersistentDataContainer()
                        .get(wand, PersistentDataType.STRING);
        if (link == null) return;
        event.setCancelled(true);
        String[] parts = link.split(":");
        String point =
                p.isSneaking()
                        ? "undo"
                        : Locations.pack(event.getClickedBlock().getLocation().add(0.5, 1, 0.5));
        try {
            String mode = plugin.settings().getString("tutorials." + parts[0] + ".mode", "npc");
            admin(p, new String[] {mode, "path", parts[0], parts[1], point});
        } catch (Exception error) {
            Lang.error(p, error);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Aliases are evaluated against the current snapshot, including after    |
     * | reload.                                                                |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void alias(PlayerCommandPreprocessEvent event) {
        String[] args = event.getMessage().substring(1).split(" +");
        if (args.length == 0) return;
        String alias = args[0].toLowerCase(Locale.ROOT);
        String[] target = null;
        if (plugin.settings().getStringList("settings.aliases").contains(alias)) {
            target = Arrays.copyOfRange(args, 1, args.length);
        } else {
            for (String id : plugin.playback().tutorials()) {
                if (plugin.settings()
                        .getStringList("tutorials." + id + ".commands")
                        .contains(alias)) {
                    target = new String[] {id};
                    break;
                }
            }
        }
        if (target == null) return;
        event.setCancelled(true);
        try {
            tutorial(event.getPlayer(), target);
        } catch (Exception failure) {
            Lang.error(event.getPlayer(), failure);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Scope suggestions to the chosen mode and the sender's permissions.     |
     * >------------------------------------------------------------------------<
     */
    @Override
    public List<String> onTabComplete(
            CommandSender sender, Command command, String label, String[] args) {
        return new CommandHints(plugin).suggest(sender, command.getName().equals("tutorial"), args);
    }
}
