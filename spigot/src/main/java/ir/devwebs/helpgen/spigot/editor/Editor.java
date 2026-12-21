package ir.devwebs.helpgen.spigot.editor;

import ir.devwebs.helpgen.core.Timeline;
import ir.devwebs.helpgen.spigot.camera.Locations;
import ir.devwebs.helpgen.spigot.config.Defaults;
import ir.devwebs.helpgen.spigot.config.Features;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.reward.RewardManager;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | All editor entry points use the same validated mutations and 1-based   |
 * | indices.                                                               |
 * >------------------------------------------------------------------------<
 */
public final class Editor {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Editor utility class.                     |
     * >------------------------------------------------------------------------<
     */
    private Editor() {}

    /**
     * <------------------------------------------------------------------------>
     * | Reject console use for operations requiring a pose or inventory.       |
     * >------------------------------------------------------------------------<
     */
    public static Player player(CommandSender sender) {
        Schema.require(sender instanceof Player, "This action needs a player");
        return (Player) sender;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep whitespace between message words after positional arguments.      |
     * >------------------------------------------------------------------------<
     */
    public static String join(String[] args, int start) {
        Schema.require(args.length > start, "Missing value. See /hg help");
        return String.join(" ", Arrays.copyOfRange(args, start, args.length));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Parse the input using the existing YAML type before validation.        |
     * >------------------------------------------------------------------------<
     */
    public static void set(
            YamlConfiguration config, String path, String input, CommandSender sender) {
        Schema.require(
                !path.equals("schema") && !path.equals("settings.language"), "Read-only setting");
        Object old = config.get(path);
        if (path.matches("tutorials\\.[^.]+\\.reward\\.items\\.[0-9]+")) {
            int number = Integer.parseInt(path.substring(path.lastIndexOf('.') + 1));
            Schema.require(number >= 1, "Slots start at 1");
            if (input.equals("clear")) config.set(path, null);
            else if (input.equals("hand")) {
                ItemStack held = player(sender).getInventory().getItemInMainHand();
                Schema.require(!held.getType().isAir(), "Hold an item");
                config.set(path, held.clone());
            } else {
                RewardManager.parse(input);
                config.set(path, input);
            }
            return;
        }
        if (old == null
                && (path.matches("(skins|pools|workflows)\\.[a-z0-9_-]+")
                        || path.matches(
                                "tutorials\\.[^.]+\\.steps\\.[^.]+\\.texts\\.\\d+\\.lang\\.[a-z_]+"))) {
            if (input.equals("clear")) return;
            old =
                    (path.startsWith("pools.") || path.startsWith("workflows."))
                            ? new ArrayList<String>()
                            : "";
        }
        Schema.require(
                old != null && !(old instanceof ConfigurationSection), "Unknown setting: " + path);
        if (old instanceof Boolean) {
            Schema.require(
                    input.equalsIgnoreCase("true") || input.equalsIgnoreCase("false"),
                    "Use true or false");
            config.set(path, Boolean.parseBoolean(input));
        } else if (old instanceof Integer) config.set(path, Integer.parseInt(input));
        else if (old instanceof Number) config.set(path, Double.parseDouble(input));
        else if (old instanceof List) {
            List<String> list = new ArrayList<>();
            if (!input.equals("[]")) list.addAll(Arrays.asList(input.split("\\s*\\|\\s*")));
            config.set(path, list);
        } else if ((path.endsWith(".loc") || path.endsWith(".npc.spawn"))
                && input.equals("@here")) {
            config.set(path, Locations.pack(player(sender).getLocation()));
        } else config.set(path, input.equals("''") ? "" : input);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Maintain the stage order and its named sections in one detached        |
     * | configuration.                                                         |
     * >------------------------------------------------------------------------<
     */
    public static void stage(
            ConfigurationSection t, String action, String[] args, CommandSender sender) {
        Schema.require(args.length >= 4, "Expected a stage name");
        String name = args[3];
        Schema.identifier(name);
        List<String> order = t.getStringList("order");
        int current = order.indexOf(name);
        if (action.equals("add")) {
            Schema.require(current < 0, "Stage already exists");
            if (args.length > 4)
                Schema.require(
                        Integer.parseInt(args[4]) == order.size() + 1,
                        "Next: " + (order.size() + 1));
            order.add(name);
            Defaults.step(t, name);
        } else {
            Schema.require(current >= 0, "Unknown stage: " + name);
            switch (action) {
                case "remove":
                    if (args.length > 4)
                        Schema.require(
                                Integer.parseInt(args[4]) == current + 1, "Wrong stage index");
                    order.remove(current);
                    t.set("steps." + name, null);
                    break;
                case "swap":
                    Timeline.swap(order, current + 1, Integer.parseInt(join(args, 4)));
                    break;
                case "loc":
                    t.set(
                            "steps." + name + ".loc",
                            args.length > 4
                                    ? join(args, 4)
                                    : Locations.pack(player(sender).getLocation()));
                    break;
                case "task":
                    Schema.require(args.length >= 6, "Expected task index and rule or clear");
                    String taskPath = "steps." + name + ".tasks";
                    List<String> tasks = t.getStringList(taskPath);
                    String spec = join(args, 5);
                    if (spec.contains("@target")) {
                        int distance = t.getRoot().getInt("editor.target-distance", 8);
                        org.bukkit.block.Block block = player(sender).getTargetBlockExact(distance);
                        Schema.require(
                                block != null, "Look at a block within " + distance + " blocks");
                        spec =
                                spec.replace(
                                        "@target",
                                        "@ "
                                                + block.getWorld().getName()
                                                + " "
                                                + block.getX()
                                                + " "
                                                + block.getY()
                                                + " "
                                                + block.getZ());
                    }
                    if (spec.contains("@here")) {
                        org.bukkit.Location at = player(sender).getLocation();
                        spec =
                                spec.replace(
                                        "@here",
                                        at.getWorld().getName()
                                                + " "
                                                + at.getX()
                                                + " "
                                                + at.getY()
                                                + " "
                                                + at.getZ());
                    }
                    Timeline.set(
                            tasks, Integer.parseInt(args[4]), spec.equals("clear") ? null : spec);
                    t.set(taskPath, tasks);
                    break;
                case "path":
                    String path = "steps." + name + ".path";
                    List<String> points = t.getStringList(path);
                    String value = join(args, 4);
                    if (value.equals("undo")) Timeline.set(points, points.size(), null);
                    else if (value.equals("clear")) points.clear();
                    else
                        points.add(
                                value.equals("@here")
                                        ? Locations.pack(player(sender).getLocation())
                                        : value);
                    t.set(path, points);
                    break;
                case "frame":
                case "text":
                    cue(
                            t.getConfigurationSection("steps." + name),
                            args,
                            sender,
                            action.equals("frame"));
                    break;
                default:
                    throw new IllegalArgumentException("Unknown action. See /hg help");
            }
        }
        t.set("order", order);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Delete on zero duration and compact all subsequent numeric keys.       |
     * >------------------------------------------------------------------------<
     */
    private static void cue(
            ConfigurationSection step, String[] args, CommandSender sender, boolean frame) {
        Schema.require(args.length >= 6, "Expected index and duration, e.g. 1 0.5s");
        int index = Integer.parseInt(args[4]);
        String group = frame ? "frames" : "texts";
        int size = Schema.keys(step, group).size();
        int ticks = Timeline.ticks(args[5]);
        Timeline.index(index, size, ticks > 0);
        String key = group + "." + index;
        if (ticks == 0) {
            for (int i = index; i < size; i++) {
                String source = group + "." + (i + 1);
                ir.devwebs.helpgen.spigot.config.ConfigFiles.copy(
                        step, group + "." + i, step.getConfigurationSection(source));
            }
            step.set(group + "." + size, null);
            return;
        }
        step.set(key + ".time", args[5]);
        if (frame) {
            step.set(
                    key + ".loc",
                    args.length > 6 ? join(args, 6) : Locations.pack(player(sender).getLocation()));
            Features.frame(step.getConfigurationSection(key));
        } else step.set(key + ".message", join(args, 6));
    }
}
