package ir.devwebs.helpgen.spigot.editor;

import ir.devwebs.helpgen.core.storage.Filesafe;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.bridge.TutorialMapper;
import ir.devwebs.helpgen.spigot.camera.CinemaPack;
import ir.devwebs.helpgen.spigot.camera.Locations;
import ir.devwebs.helpgen.spigot.camera.Route;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.menu.StudioMenu;
import ir.devwebs.helpgen.spigot.menu.TimelineMenu;
import ir.devwebs.helpgen.spigot.playback.Session;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | High-level authoring operations. The same dispatcher backs the editor  |
 * | and commands.                                                          |
 * >------------------------------------------------------------------------<
 */
public final class EditorManager {
    private final HelpGen plugin;
    public final ToolboxManager toolbox;
    private final Map<String, String> clipboard = new HashMap<>();
    public static final List<String> COMMANDS =
            Arrays.asList(
                    "undo",
                    "redo",
                    "backup",
                    "history",
                    "rollback",
                    "publish",
                    "draft",
                    "duplicate",
                    "copy",
                    "paste",
                    "export",
                    "import",
                    "template",
                    "validate",
                    "performance",
                    "analytics",
                    "timeline",
                    "toolbox",
                    "director",
                    "search",
                    "favorite",
                    "database",
                    "web",
                    "pathpreview",
                    "skin",
                    "pack");

    /**
     * <------------------------------------------------------------------------>
     * | Initialize EditorManager with plugin.                                  |
     * >------------------------------------------------------------------------<
     */
    public EditorManager(HelpGen plugin) {
        this.plugin = plugin;
        toolbox = new ToolboxManager(plugin);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Serialize a single subtree, keeping imported nodes independent from    |
     * | their source.                                                          |
     * >------------------------------------------------------------------------<
     */
    private String snapshot(String path) {
        ConfigurationSection section = plugin.settings().getConfigurationSection(path);
        Schema.require(
                section != null && path.startsWith("tutorials."), "Choose a lesson or section");
        YamlConfiguration copy = new YamlConfiguration();
        ir.devwebs.helpgen.spigot.config.ConfigFiles.copy(copy, "value", section);
        return copy.saveToString();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Validate and publish a detached lesson or stage subtree.               |
     * >------------------------------------------------------------------------<
     */
    private void paste(String target, String yaml, boolean fresh, Location at) throws Exception {
        Schema.require(target.startsWith("tutorials."), "Invalid target");
        YamlConfiguration copy = new YamlConfiguration();
        copy.loadFromString(yaml);
        ConfigurationSection source = copy.getConfigurationSection("value");
        Schema.require(source != null, "Missing value");
        if (source.contains("mode") && source.contains("order")) {
            source.set("commands", new ArrayList<String>());
            source.set("draft", true);
            if (at != null) translate(source, at);
        }
        plugin.edit(
                root -> {
                    Schema.require(!fresh || !root.contains(target), "Target exists");
                    String[] parts = target.split("\\.");
                    if (parts.length == 4 && parts[2].equals("steps") && !root.contains(target)) {
                        Schema.identifier(parts[3]);
                        String orderPath = "tutorials." + parts[1] + ".order";
                        List<String> order = root.getStringList(orderPath);
                        order.add(parts[3]);
                        root.set(orderPath, order);
                    }
                    ir.devwebs.helpgen.spigot.config.ConfigFiles.copy(root, target, source);
                });
    }

    /**
     * <------------------------------------------------------------------------>
     * | Offset every absolute pose relative to the first non-dynamic stage.    |
     * >------------------------------------------------------------------------<
     */
    private void translate(ConfigurationSection lesson, Location at) {
        Location base = null;
        for (String id : lesson.getStringList("order")) {
            String pose = lesson.getString("steps." + id + ".loc");
            if (!"here".equals(pose)) {
                base = Locations.read(pose, null);
                break;
            }
        }
        if (base == null) base = Locations.read(lesson.getString("npc.spawn", "here"), null);
        if (base == null)
            for (String path : lesson.getKeys(true))
                if (path.endsWith(".loc") && !lesson.getString(path, "here").equals("here")) {
                    base = Locations.read(lesson.getString(path), null);
                    break;
                }
        if (base == null) return;
        for (String path : new ArrayList<>(lesson.getKeys(true))) {
            if (path.endsWith(".loc") || path.equals("npc.spawn"))
                lesson.set(path, offset(lesson.getString(path), base, at));
            if (path.endsWith(".track") && lesson.getString(path, "").startsWith("loc "))
                lesson.set(path, "loc " + offset(lesson.getString(path).substring(4), base, at));
            if (path.endsWith(".path")) {
                List<String> nodes = new ArrayList<>();
                for (String node : lesson.getStringList(path)) nodes.add(offset(node, base, at));
                lesson.set(path, nodes);
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Preserve dynamic coordinates while translating absolute positions.     |
     * >------------------------------------------------------------------------<
     */
    private String offset(String value, Location base, Location to) {
        if ("here".equals(value)) return value;
        Location point = Locations.read(value, null);
        point.setWorld(to.getWorld());
        return Locations.pack(point.add(to.toVector().subtract(base.toVector())));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Dispatch an operator tool after the shared command permission check.   |
     * >------------------------------------------------------------------------<
     */
    public void run(CommandSender sender, String[] a) throws Exception {
        String op = a[0];
        String id = a.length > 1 ? a[1] : "";
        String extra = a.length > 2 ? a[2] : "";
        String path = "tutorials." + id;
        switch (op) {
            case "pack":
                Lang.send(
                        sender,
                        "reports.pack",
                        CinemaPack.build(
                                        plugin.getDataFolder(),
                                        id.isEmpty() ? 46 : Integer.parseInt(id))
                                .getName());
                break;
            case "undo":
            case "redo":
                plugin.history().restore(op.equals("redo"));
                break;
            case "backup":
                plugin.history().backup(plugin.settings());
                break;
            case "history":
                Lang.send(sender, "reports.revisions", plugin.history().revisions(id));
                break;
            case "rollback":
                plugin.history().rollback(id, extra);
                break;
            case "performance":
                sender.sendMessage(plugin.metrics().performance());
                break;
            case "analytics":
                sender.sendMessage(plugin.metrics().report(id));
                break;
            case "copy":
                clipboard.put(sender.getName(), snapshot(path));
                break;
            case "paste":
                Schema.require(clipboard.containsKey(sender.getName()), "Clipboard empty");
                paste(path, clipboard.get(sender.getName()), false, null);
                break;
            case "duplicate":
                Schema.identifier(extra);
                paste("tutorials." + extra, snapshot(path), true, null);
                break;
            case "export":
            case "import":
                Schema.identifier(id);
                File file = new File(plugin.getDataFolder(), "exports/" + id + ".yml");
                if (op.equals("export")) Filesafe.save(file.toPath(), snapshot(path));
                else {
                    String yaml =
                            new String(
                                    java.nio.file.Files.readAllBytes(file.toPath()),
                                    java.nio.charset.StandardCharsets.UTF_8);
                    String name = extra.isEmpty() ? id : extra;
                    Schema.identifier(name);
                    paste(
                            "tutorials." + name,
                            yaml,
                            true,
                            a.length > 3 && a[3].equals("here")
                                    ? Editor.player(sender).getLocation()
                                    : null);
                }
                break;
            case "draft":
            case "publish":
                Schema.require(plugin.playback().tutorials().contains(id), "Unknown lesson");
                if (op.equals("publish")) validate(id);
                plugin.edit(
                        copy -> {
                            copy.set(path + ".draft", op.equals("draft"));
                            if (op.equals("publish"))
                                copy.set(path + ".revision", copy.getInt(path + ".revision") + 1);
                        });
                break;
            case "validate":
                validate(id);
                break;
            case "template":
                Schema.identifier(extra);
                plugin.edit(copy -> Templates.create(copy, id, extra));
                break;
            case "timeline":
                TimelineMenu.open(plugin, Editor.player(sender), id, 0);
                break;
            case "toolbox":
                toolbox.give(Editor.player(sender), id, extra.isEmpty() ? "intro" : extra);
                break;
            case "director":
                director(Editor.player(sender), id, extra);
                break;
            case "pathpreview":
                Player viewer = Editor.player(sender);
                ConfigurationSection t = plugin.settings().getConfigurationSection(path);
                ConfigurationSection step =
                        t.getConfigurationSection("steps." + (extra.isEmpty() ? "intro" : extra));
                Location goal = Locations.read(step.getString("loc"), viewer.getLocation());
                Route route =
                        new Route(
                                t,
                                step,
                                viewer.getLocation(),
                                goal,
                                null,
                                null,
                                TutorialMapper.read(t).stage(step.getName()).get());
                for (Location point : route.preview())
                    viewer.spawnParticle(Particle.END_ROD, point, 1);
                for (String node : step.getStringList("path"))
                    viewer.spawnParticle(Particle.END_ROD, Locations.read(node, goal), 8);
                break;
            case "skin":
                Schema.identifier(id);
                Schema.require(!extra.isEmpty(), "Expected a skin name");
                plugin.edit(copy -> copy.set("skins." + id, extra));
                break;
            case "favorite":
                new StudioMenu(plugin).toggle(Editor.player(sender), id);
                break;
            case "search":
                String query = id.toLowerCase(Locale.ROOT);
                for (String key : plugin.settings().getKeys(true)) {
                    if (key.startsWith("storage.")) continue;
                    String value =
                            plugin.settings().isConfigurationSection(key)
                                    ? ""
                                    : plugin.settings().getString(key, "");
                    if ((key + " " + value).toLowerCase(Locale.ROOT).contains(query))
                        Lang.send(sender, "reports.match", key);
                }
                break;
            case "web":
                plugin.web().info(sender);
                break;
            case "database":
                Schema.require(
                        id.equals("migrate") && a.length >= 4,
                        "/hg database migrate <source> <target> [url]");
                Schema.require(
                        extra.equalsIgnoreCase(plugin.settings().getString("storage.type"))
                                && !extra.equalsIgnoreCase(a[3]),
                        "Select the active source and a different target");
                YamlConfiguration options = new YamlConfiguration();
                for (String key : Schema.keys(plugin.settings(), "storage"))
                    options.set(key, plugin.settings().get("storage." + key));
                options.set("type", a[3]);
                options.set("url", a.length > 4 ? a[4] : "");
                options.set("driver", "");
                plugin.history().backup(plugin.settings());
                Lang.send(sender, "reports.migrated", plugin.records().migrate(options));
                break;
            default:
                throw new IllegalArgumentException("Unknown tool");
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve worlds as well as schema constraints before publishing.        |
     * >------------------------------------------------------------------------<
     */
    private void validate(String id) {
        Schema.validate(plugin.settings());
        if (id.isEmpty()) return;
        Schema.require(plugin.playback().tutorials().contains(id), "Unknown lesson");
        ConfigurationSection lesson = plugin.settings().getConfigurationSection("tutorials." + id);
        Schema.require(!lesson.getStringList("order").isEmpty(), "No stages");
        Location example = Bukkit.getWorlds().get(0).getSpawnLocation();
        for (String path : lesson.getKeys(true)) {
            if (path.endsWith(".loc") || path.equals("npc.spawn"))
                Locations.read(lesson.getString(path), example);
            if (path.endsWith(".track") && lesson.getString(path, "").startsWith("loc "))
                Locations.read(lesson.getString(path).substring(4), example);
            if (path.endsWith(".path"))
                for (String point : lesson.getStringList(path)) Locations.read(point, example);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restrict manual timeline controls to reward-free previews.             |
     * >------------------------------------------------------------------------<
     */
    private void director(Player p, String op, String value) throws Exception {
        Session session = plugin.playback().sessions.get(p.getUniqueId());
        Schema.require(session != null && session.preview, "Start a preview first");
        switch (op) {
            case "live":
                plugin.playback().refresh(session);
                break;
            case "speed":
                session.clock.setSpeed(Double.parseDouble(value));
                break;
            case "back":
                session.jump(
                        session.config
                                .getStringList("order")
                                .get(Math.max(0, session.number() - 2)));
                break;
            case "jump":
                session.jump(value);
                break;
            case "seek":
                session.seek(ir.devwebs.helpgen.core.Timeline.ticks(value));
                break;
            default:
                plugin.playback().control(p, op);
        }
    }
}
