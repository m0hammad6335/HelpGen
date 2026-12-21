package ir.devwebs.helpgen.spigot.command;

import ir.devwebs.helpgen.core.config.ListEditor;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.*;
import ir.devwebs.helpgen.spigot.config.FieldGuide;
import ir.devwebs.helpgen.spigot.editor.*;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <------------------------------------------------------------------------>
 * | Resolve suggestions from argument position and the actual lesson,      |
 * | stage and setting types.                                               |
 * >------------------------------------------------------------------------<
 */
public final class CommandHints {
    private final HelpGen plugin;
    private final ConfigurationSection config;
    private final Set<String> choices = new LinkedHashSet<>();
    private boolean op;
    private String[] a;
    private int pos;
    private static final String[] ENGINES = {
        "yaml",
        "sqlite",
        "h2",
        "hsqldb",
        "derby",
        "mysql",
        "mariadb",
        "postgresql",
        "sqlserver",
        "oracle"
    };

    /**
     * <------------------------------------------------------------------------>
     * | Initialize CommandHints with plugin.                                   |
     * >------------------------------------------------------------------------<
     */
    public CommandHints(HelpGen plugin) {
        this.plugin = plugin;
        this.config = plugin.settings();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize CommandHints with config.                                   |
     * >------------------------------------------------------------------------<
     */
    CommandHints(ConfigurationSection config) {
        this.config = config;
        this.plugin = null;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check the sender's permissions before exposing any configuration       |
     * | paths.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public List<String> suggest(CommandSender sender, boolean player, String[] args) {
        if (!sender.hasPermission(player ? "helpgen.use" : "helpgen.admin"))
            return Collections.emptyList();
        return complete(player, sender.isOp(), args);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve the current argument and filter suggestions by the typed       |
     * | prefix.                                                                |
     * >------------------------------------------------------------------------<
     */
    List<String> complete(boolean player, boolean operator, String... args) {
        if (args.length == 0) return Collections.emptyList();
        choices.clear();
        op = operator;
        a = args;
        pos = a.length - 1;
        if (player) player();
        else admin();
        String prefix = a[pos].toLowerCase(Locale.ROOT);
        if (choices.isEmpty()) end();
        return choices.stream()
                .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix))
                .limit(256)
                .collect(Collectors.toList());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Add using values in CommandHints.                                      |
     * >------------------------------------------------------------------------<
     */
    private void add(String... values) {
        Collections.addAll(choices, values);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Hint using value in CommandHints.                                      |
     * >------------------------------------------------------------------------<
     */
    private void hint(String value) {
        add(Lang.hint(value));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Offer the terminal marker without adding another argument to the       |
     * | command.                                                               |
     * >------------------------------------------------------------------------<
     */
    private void end() {
        hint("enter");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve ids for command hints.                                         |
     * >------------------------------------------------------------------------<
     */
    private Set<String> ids() {
        return Schema.keys(config, "tutorials");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Names in CommandHints.                                                 |
     * >------------------------------------------------------------------------<
     */
    private void names() {
        if (plugin != null) plugin.getServer().getOnlinePlayers().forEach(p -> add(p.getName()));
        hint("player");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Languages in CommandHints.                                             |
     * >------------------------------------------------------------------------<
     */
    private void languages() {
        if (op) {
            if (plugin != null) choices.addAll(plugin.configs().languages().available());
            else add("en");
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Speed in CommandHints.                                                 |
     * >------------------------------------------------------------------------<
     */
    private void speed() {
        add("0.25", "0.5", "1", "1.5", "2", "4");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Player in CommandHints.                                                |
     * >------------------------------------------------------------------------<
     */
    private void player() {
        if (pos == 0) {
            add("docs");
            choices.addAll(Defaults.RESERVED);
            for (String id : ids())
                if (!config.getBoolean("tutorials." + id + ".draft")
                        && config.getBoolean("tutorials." + id + ".enabled")) add(id);
        } else if (pos == 1)
            switch (a[0]) {
                case "docs":
                case "use":
                    choices.addAll(Defaults.MODES);
                    break;
                case "language":
                    choices.addAll(config.getStringList("settings.languages"));
                    break;
                case "speed":
                    speed();
                    break;
                case "party":
                    add("invite", "accept", "leave", "start");
                    break;
                case "assistant":
                    add("dismiss");
                    end();
                    break;
                case "answer":
                    hint("number");
                    break;
                case "search":
                    hint("query");
                    break;
                case "category":
                    for (String id : ids())
                        add(config.getString("tutorials." + id + ".category", "General"));
                    break;
                default:
                    end();
            }
        else if (pos == 2 && a[0].equals("party")) {
            if (a[1].equals("invite")) names();
            if (a[1].equals("start"))
                for (String id : ids())
                    if (config.getBoolean("tutorials." + id + ".party")) add(id);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Admin in CommandHints.                                                 |
     * >------------------------------------------------------------------------<
     */
    private void admin() {
        if (pos == 0) {
            add("menu", "help", "list", "reload", "workflow", "config", "lab");
            if (op) add("lang");
            choices.addAll(Defaults.MODES);
            choices.addAll(EditorManager.COMMANDS);
            return;
        }
        String root = a[0].toLowerCase(Locale.ROOT);
        if (Defaults.MODES.contains(root)) {
            mode(root);
            return;
        }
        if (root.equals("config")) {
            settings();
            return;
        }
        switch (root) {
            case "lab":
                if (pos == 1) choices.addAll(Defaults.MODES);
                break;
            case "lang":
                if (pos == 1) languages();
                break;
            case "workflow":
                if (pos == 1) choices.addAll(Schema.keys(config, "workflows"));
                break;
            case "pack":
                if (pos == 1) {
                    hint("format");
                    end();
                }
                break;
            case "search":
                if (pos == 1) hint("query");
                break;
            case "template":
                if (pos == 1) choices.addAll(Templates.names());
                else if (pos == 2) hint("name");
                break;
            case "skin":
                if (pos == 1) {
                    choices.addAll(Schema.keys(config, "skins"));
                    hint("name");
                } else if (pos == 2) hint("username");
                break;
            case "database":
                if (pos == 1) add("migrate");
                if (pos == 2) add(config.getString("storage.type"));
                if (pos == 3) {
                    add(ENGINES);
                    choices.remove(a[2]);
                }
                if (pos == 4) {
                    hint("url");
                    end();
                }
                break;
            case "director":
                if (pos == 1)
                    add("jump", "back", "pause", "resume", "live", "speed", "seek", "stop", "next");
                else if (pos == 2)
                    switch (a[1]) {
                        case "jump":
                            for (String id : ids())
                                choices.addAll(config.getStringList("tutorials." + id + ".order"));
                            break;
                        case "speed":
                            speed();
                            break;
                        case "seek":
                            hint("seconds");
                            break;
                        default:
                            end();
                    }
                break;
            case "import":
                if (pos == 1) {
                    hint("name");
                    if (plugin != null) {
                        String[] exports =
                                new java.io.File(plugin.getDataFolder(), "exports").list();
                        if (exports != null)
                            for (String file : exports)
                                if (file.endsWith(".yml"))
                                    add(file.substring(0, file.length() - 4));
                    }
                } else if (pos == 2) {
                    hint("name");
                    end();
                } else if (pos == 3) {
                    add("here");
                    end();
                }
                break;
            case "copy":
            case "paste":
                if (pos == 1)
                    for (String id : ids()) {
                        add(id);
                        for (String stage : config.getStringList("tutorials." + id + ".order"))
                            add(id + ".steps." + stage);
                    }
                break;
            case "favorite":
                if (pos == 1) choices.addAll(config.getKeys(true));
                break;
            case "undo":
            case "redo":
            case "web":
            case "backup":
            case "performance":
            case "list":
            case "help":
            case "menu":
            case "reload":
                end();
                break;
            default:
                if (pos == 1) {
                    choices.addAll(ids());
                    if (root.equals("validate")) end();
                } else if (pos == 2)
                    switch (root) {
                        case "rollback":
                            hint("revision");
                            break;
                        case "duplicate":
                            hint("name");
                            break;
                        case "toolbox":
                        case "pathpreview":
                            choices.addAll(config.getStringList("tutorials." + a[1] + ".order"));
                            end();
                            break;
                        default:
                            end();
                    }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve lesson IDs, stage names and action parameters for a renderer.  |
     * >------------------------------------------------------------------------<
     */
    private void mode(String mode) {
        if (pos == 1) {
            add(
                    "create", "command", "delete", "editor", "info", "preview", "add", "remove",
                    "swap", "loc", "frame", "text", "task", "path", "wand", "reward", "set",
                    "record");
            return;
        }
        String action = a[1];
        if (pos == 2) {
            if (action.equals("create")) hint("name");
            else
                for (String id : ids())
                    if (mode.equals(config.getString("tutorials." + id + ".mode"))) add(id);
            return;
        }
        String base = "tutorials." + a[2];
        ConfigurationSection lesson = config.getConfigurationSection(base);
        if (lesson == null) return;
        List<String> stages = lesson.getStringList("order");
        switch (action) {
            case "create":
            case "delete":
            case "editor":
            case "preview":
                end();
                return;
            case "command":
                if (pos == 3) hint("command");
                return;
            case "add":
                if (pos == 3) hint("stage");
                else if (pos == 4) {
                    add(String.valueOf(stages.size() + 1));
                    end();
                }
                return;
            case "record":
                if (pos == 3) add("start", "stop", "save");
                else if (pos == 4) {
                    choices.addAll(stages);
                    end();
                }
                return;
            case "set":
            case "reward":
                String key = action.equals("set") ? base : base + ".reward";
                if (pos == 3) {
                    ConfigurationSection root = config.getConfigurationSection(key);
                    if (root != null)
                        for (String path : root.getKeys(true))
                            if (!root.isConfigurationSection(path)) add(path);
                    if (action.equals("reward")) {
                        add("items.1");
                        end();
                    }
                } else value(key + "." + a[3], pos - 4);
                return;
        }
        if (pos == 3) {
            choices.addAll(stages);
            if (action.equals("info")) end();
            return;
        }
        String stage = "steps." + a[3] + ".";
        switch (action) {
            case "remove":
                if (pos == 4) {
                    add(String.valueOf(stages.indexOf(a[3]) + 1));
                    end();
                }
                break;
            case "swap":
                if (pos == 4) indices(stages.size());
                break;
            case "loc":
            case "path":
                if (pos == 4) {
                    if (action.equals("path")) add("@here", "clear", "undo");
                    else end();
                }
                if (pos == 4 || !Arrays.asList("undo", "clear", "@here", "here").contains(a[4]))
                    pose(pos - 4);
                break;
            case "task":
                if (pos == 4) indices(lesson.getStringList(stage + "tasks").size() + 1);
                else task();
                break;
            case "frame":
            case "text":
                if (pos == 4) indices(Schema.keys(lesson, stage + action + "s").size() + 1);
                else if (pos == 5) {
                    add("0s", "0.5s", "1s", "3s", "5s");
                    hint("seconds");
                } else if (!a[5].equals("0s")) {
                    if (action.equals("frame")) {
                        if (pos == 6) end();
                        if (pos == 6 || !a[6].equals("here")) pose(pos - 6);
                    } else if (pos == 6) hint("message");
                }
                break;
            default:
                end();
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Suggest only the arguments needed by the selected event type.          |
     * >------------------------------------------------------------------------<
     */
    private void task() {
        if (pos == 5) {
            add(
                    "command",
                    "applied",
                    "menu",
                    "button",
                    "exit",
                    "open",
                    "close",
                    "visit",
                    "click",
                    "break",
                    "place",
                    "pickup",
                    "craft",
                    "inventory",
                    "wear",
                    "kill",
                    "region",
                    "signal",
                    "custom",
                    "clear");
            return;
        }
        String kind = a[5];
        if (kind.equals("clear")) return;
        if (kind.equals("visit")) {
            if (pos == 6) add("@here");
            if (pos > 6 && a[6].equals("@here")) {
                if (pos == 7) hint("radius");
                return;
            }
            if (pos == 10) hint("radius");
            else if (pos < 10) pose(pos - 6);
        } else if (pos == 6) {
            if (kind.equals("command")) {
                add("/tutorial", "/hg");
                hint("command");
            } else if (kind.equals("applied")) add("/hg", "/helpgen");
            else if (Arrays.asList("menu", "button", "exit").contains(kind))
                choices.addAll(Schema.keys(config, "interface"));
            else if (kind.equals("open") || kind.equals("close"))
                choices.addAll(FieldGuide.targets(config, kind));
            else {
                choices.addAll(FieldGuide.targets(config, kind));
                if (choices.isEmpty()) hint("target");
            }
        } else if (kind.equals("command") && a[6].equals("/tutorial") && pos == 7)
            choices.addAll(Defaults.RESERVED);
        else if (kind.equals("button") && pos == 7) {
            for (int i = 0; i < 54; i++) add(String.valueOf(i));
        } else if ((kind.equals("command") || kind.equals("applied"))
                && pos == 7
                && (a[6].equals("/hg") || a[6].equals("/helpgen"))) {
            choices.addAll(Defaults.MODES);
            choices.addAll(EditorManager.COMMANDS);
            add("menu", "help", "list", "reload", "workflow", "config", "lab");
            if (op) add("lang");
        } else if (Arrays.asList("open", "close", "break", "place", "click", "pickup", "kill")
                .contains(kind)) {
            if (pos == 7) {
                add("@target", "@");
                end();
            } else if (a[7].equals("@") && pos < 12) pose(pos - 8);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Offer world, coordinates and orientation in the order accepted by the  |
     * | pose parser.                                                           |
     * >------------------------------------------------------------------------<
     */
    private void pose(int offset) {
        String[] parts = {"world", "x", "y", "z", "yaw", "pitch"};
        if (offset < parts.length) hint(parts[offset]);
        if (offset == 0 && plugin != null)
            plugin.getServer().getWorlds().forEach(world -> add(world.getName()));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Filter configuration paths by the requested editor operation.          |
     * >------------------------------------------------------------------------<
     */
    private void settings() {
        if (pos == 1) {
            add("get", "set", "toggle", "unset");
            choices.addAll(ListEditor.OPERATIONS);
            return;
        }
        if (pos == 2) {
            for (String key : config.getKeys(true)) {
                if (!a[1].equals("get") && key.equals("schema")) continue;
                if (!op && key.equals("settings.language")) continue;
                if (a[1].equals("get") && key.equals("storage.password")) continue;
                if (!a[1].equals("get") && config.isConfigurationSection(key)) continue;
                if (ListEditor.OPERATIONS.contains(a[1]) && !config.isList(key)) continue;
                if (a[1].equals("toggle") && !config.isBoolean(key)) continue;
                if (a[1].equals("unset") && !ConfigEditor.dynamic(key)) continue;
                add(key);
                if (key.startsWith("tutorials.")) {
                    String id = key.split("\\.")[1];
                    add(
                            "help."
                                    + config.getString("tutorials." + id + ".mode")
                                    + "."
                                    + key.substring(10));
                }
            }
            return;
        }
        String key;
        try {
            key = ConfigEditor.path(config, a[2]);
        } catch (IllegalArgumentException invalid) {
            return;
        }
        switch (a[1]) {
            case "set":
                value(key, pos - 3);
                break;
            case "append":
                value(key, pos - 3);
                break;
            case "insert":
            case "replace":
            case "remove":
            case "move":
                if (pos == 3 || pos == 4 && a[1].equals("move"))
                    indices(config.getStringList(key).size() + (a[1].equals("insert") ? 1 : 0));
                else if (pos >= 4 && !a[1].equals("remove") && !a[1].equals("move"))
                    value(key, pos - 4);
                break;
            default:
                end();
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Indices using size in CommandHints.                                    |
     * >------------------------------------------------------------------------<
     */
    private void indices(int size) {
        for (int i = 1; i <= Math.min(size, 100); i++) add(String.valueOf(i));
        if (size > 100) add(String.valueOf(size));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Choose valid suggestions from the path and stored scalar type.         |
     * >------------------------------------------------------------------------<
     */
    private void value(String path, int offset) {
        if (path.endsWith(".loc") || path.endsWith(".spawn")) {
            if (offset == 0) add("@here", "here");
            if (offset == 0 || !Arrays.asList("here", "@here").contains(a[pos - offset]))
                pose(offset);
            return;
        }
        if (offset == 1
                && path.contains(".reward.items.")
                && !Arrays.asList("clear", "hand").contains(a[pos - 1])) {
            hint("amount");
            end();
            return;
        }
        if (config.isList(path) && offset > 0 && a[pos - 1].equals("|")) offset = 0;
        if (offset > 0) {
            String kind = a[pos - offset];
            if (offset == 1
                    && (path.endsWith(".tasks")
                            || path.endsWith(".objective")
                            || path.endsWith(".conditions")
                            || path.contains(".actions.")
                            || path.endsWith(".effect")
                            || path.endsWith("view.icon")
                            || path.endsWith(".track"))) {
                if (kind.equals("command") || kind.equals("applied")) add("/hg", "/tutorial");
                else if (kind.equals("player") || kind.equals("head")) names();
                else choices.addAll(FieldGuide.targets(config, kind));
            }
            if (offset == 2 && a[pos - 1].equalsIgnoreCase("/hg")) {
                choices.addAll(Defaults.MODES);
                choices.addAll(EditorManager.COMMANDS);
                add("menu", "config", "lab", "list", "reload");
            }
            if (offset == 2 && a[pos - 1].equalsIgnoreCase("/tutorial")) {
                choices.addAll(Defaults.RESERVED);
                add("docs");
                choices.addAll(ids());
            }
            if (path.endsWith(".layers") && offset <= 3)
                hint(new String[] {"x", "y", "z", "message"}[offset]);
            if (config.isList(path)) {
                if (pos > 0 && a[1].equals("set")) add("|");
                end();
            }
            return;
        }
        if (path.equals("settings.language")) {
            languages();
            return;
        }
        if (path.equals("storage.password")
                || path.equals("storage.user")
                || path.equals("storage.url")) {
            hint("value");
            return;
        }
        choices.addAll(FieldGuide.options(config, path));
        if (path.contains(".reward.items.")) {
            add("hand", "clear");
            hint("material");
        }
        if (path.endsWith(".layers")) hint("x");
        if (config.isList(path) && (!a[0].equals("config") || a[1].equals("set"))) add("[]");
        if (FieldGuide.duration(path)) hint("seconds");
        if (config.get(path) instanceof Number) {
            add(config.getString(path));
            String[] range = FieldGuide.range(path);
            if (range.length == 2) add(range);
            hint("number");
        }
        if (choices.isEmpty() || config.isList(path)) hint("value");
    }
}
