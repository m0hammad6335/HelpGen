package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.core.Motion;

import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.event.inventory.InventoryType;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Offer the same choices to command completion, inventories and Studio.  |
 * >------------------------------------------------------------------------<
 */
public final class FieldGuide {
    private static final Map<String, List<String>> ENUMS = new HashMap<>();
    private static final Map<String, String> RANGES = new HashMap<>();
    private static final Map<String, String> HELP = new HashMap<>();
    private static final List<String> ITEMS = new ArrayList<>(),
            BLOCKS = new ArrayList<>(),
            MOBS = new ArrayList<>();
    public static final List<String> TASKS =
            words(
                    "command applied menu button exit open close visit click break place pickup"
                        + " craft inventory wear kill region signal custom");
    public static final List<String> ACTIONS =
            words(
                    "sound message title particle emote animation effect money xp item permission"
                        + " reward pool command tutorial");
    public static final List<String> CHECKS =
            words("permission group level runs choice completed world region item");

    static {
        for (Material m : Material.values()) {
            if (m.name().startsWith("LEGACY_") || m.isAir()) continue;
            if (m.isItem()) ITEMS.add(m.name());
            if (m.isBlock()) BLOCKS.add(m.name());
        }
        for (EntityType type : EntityType.values())
            if (type.isAlive() && type.isSpawnable()) MOBS.add(type.name());
        Set<String> actors = new LinkedHashSet<>(Arrays.asList("PLAYER", "WARDEN", "VILLAGER"));
        actors.addAll(MOBS);
        ENUMS.put("npc.type", Collections.unmodifiableList(new ArrayList<>(actors)));
        ENUMS.put("npc.personality", words("friendly serious funny mysterious military"));
        ENUMS.put("npc.emote", words("none sit sneak wave point offhand sleep"));
        ENUMS.put("view.animation", words("none type fade blink scroll rainbow"));
        ENUMS.put("view.billboard", words("CENTER FIXED VERTICAL HORIZONTAL"));
        ENUMS.put("view.alignment", words("LEFT CENTER RIGHT"));
        ENUMS.put("view.anchor", ir.devwebs.helpgen.core.view.ViewAnchor.NAMES);
        ENUMS.put("display.style", enums(BarStyle.values()));
        ENUMS.put("display.color", enums(BarColor.values()));
        ENUMS.put("reward.period", words("once always daily weekly"));
        ENUMS.put(
                "storage.type",
                words("yaml sqlite h2 hsqldb derby mysql mariadb postgresql sqlserver oracle"));
        ENUMS.put("stage.transition", words("none flash fade-in fade-out darkness"));
        ENUMS.put("stage.motion", enums(Motion.values()));
        ENUMS.put("frame.motion", words("inherit " + String.join(" ", ENUMS.get("stage.motion"))));
        ENUMS.put("mode", words("spect view npc"));
        ENUMS.put("stage.mode", words("inherit spect view npc"));
        for (String key : words("stage.npc-click stage.camera-lock stage.allow-look"))
            ENUMS.put(key, words("auto true false"));
        bounds("0 255", "view.background-opacity view.opacity");
        bounds("-1 15", "view.block-light view.sky-light");
        bounds("1 4096", "view.line-width");
        bounds("0 59", "view.smooth-ticks");
        bounds("0 5", "view.horizontal-offset view.vertical-offset stage.shake");
        bounds("-360 360", "view.yaw view.pitch");
        bounds("0.1 16", "view.scale view.scale-x view.scale-y");
        bounds("0.05 5", "view.spacing");
        bounds(
                "-1000 1000",
                "view.height view.side view.distance view.orbit-speed stage.orbit"
                    + " stage.orbit-height");
        bounds("1 100", "view.follow-ticks settings.refresh-ticks editor.target-distance");
        bounds(
                "0 10000",
                "menu.slot view.fade-distance npc.wait-distance npc.return-distance reward.pick");
        bounds("0.0625 16", "npc.scale");
        bounds("0.1 100", "npc.speed");
        bounds("-50 50", "npc.text-height");
        bounds("0.25 4", "controls.speed");
        bounds("0 100", "reward.chance");
        bounds("0 1000000000", "reward.money");
        bounds("0 1000000", "reward.xp");
        bounds("0 2147483647", "reward.limit");
        bounds("1 2147483647", "stage.amount");
        bounds("0 1000", "stage.amplitude stage.wait-radius");
        bounds("-3600 3600", "stage.orbit-speed");
        bounds("0 10", "stage.zoom");
        bounds("0 54", "stage.correct");
        bounds("0.1 10", "frame.speed");
        bounds("2 6", "menu.rows");
        bounds("1024 65535", "settings.web.port");
        bounds("1 1000", "settings.backups");
        bounds("20 72000", "editor.prompt-ticks");
        bounds("1 500", "editor.undo-limit");
        bounds("2 10000", "editor.recording-max-samples");
        bounds("1 200", "editor.recording-interval");
        bounds("1 1200", "playback.pointer-ticks playback.resume-delay");
        bounds("0 1200", "playback.title-fade-in playback.title-fade-out");
        bounds("0 16", "playback.volume");
        bounds("0.5 2", "playback.pitch");
        HELP.put("view.background-color", "default or #RRGGBB");
        HELP.put("view.icon", "item MATERIAL, block MATERIAL or head USER");
        HELP.put("view.layers", "X Y Z caption");
        HELP.put("view.block-light", "-1 inherits ambient light");
        HELP.put("view.sky-light", "-1 inherits ambient light");
        HELP.put("view.smooth-ticks", "0 disables interpolation");
        HELP.put("view.side", "Negative moves left, positive moves right");
        HELP.put("view.height", "Vertical offset in blocks");
        HELP.put("npc.companions", "Living entity type followed by a name");
        HELP.put("display.sound", "Sound key, e.g. minecraft:block.note_block.pling");
        HELP.put("stage.tasks", "Ordered rules, e.g. open CHEST => Check supplies");
        HELP.put("stage.correct", "Answer number, starting at 1. Zero accepts any answer.");
        HELP.put("stage.branches", "One target per answer, in order");
        HELP.put("stage.track", "npc, destination, player NAME, mob TYPE, entity UUID or loc POSE");
        HELP.put("reward.currency", "vault, playerpoints or a console payout command");
        HELP.put("handbook.commands", "/command — description");
        HELP.put("settings.aliases", "Player command names without slashes");
        HELP.put("commands", "Direct lesson aliases without slashes");
        HELP.put("practice-items", "MATERIAL quantity");
        HELP.put("stage.objective", "Goal and target, e.g. break STONE");
        HELP.put("stage.path", "world x y z yaw pitch");
        HELP.put("order", "Include every stage exactly once");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Static registry.                                                       |
     * >------------------------------------------------------------------------<
     */
    private FieldGuide() {}

    /**
     * <------------------------------------------------------------------------>
     * | Cache constant options as immutable lists.                             |
     * >------------------------------------------------------------------------<
     */
    private static List<String> words(String line) {
        return Collections.unmodifiableList(Arrays.asList(line.split(" ")));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Include names supported by this server version.                        |
     * >------------------------------------------------------------------------<
     */
    private static List<String> enums(Enum<?>[] values) {
        List<String> names = new ArrayList<>();
        for (Enum<?> value : values) names.add(value.name());
        return Collections.unmodifiableList(names);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Share ranges for related numeric controls.                             |
     * >------------------------------------------------------------------------<
     */
    private static void bounds(String range, String keys) {
        for (String key : words(keys)) RANGES.put(key, range);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Convert a fully qualified lesson or preset path to its schema key.     |
     * >------------------------------------------------------------------------<
     */
    private static String key(String path) {
        String key = path;
        if (path.startsWith("tutorials.") || path.startsWith("presets.")) {
            int dot = path.indexOf('.', path.indexOf('.') + 1);
            if (dot < 0) return path;
            key = path.substring(dot + 1);
            if (path.startsWith("presets.stage.")) key = "stage." + key;
            if (key.startsWith("steps.")) {
                int end = key.indexOf('.', 6);
                if (end >= 0) key = "stage." + key.substring(end + 1);
            }
            if (key.startsWith("stage.frames.")) {
                int end = key.indexOf('.', 13);
                if (end >= 0) key = "frame." + key.substring(end + 1);
            }
        }
        return key;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Closed choices use dropdowns. Suggestions allow other valid inputs.    |
     * >------------------------------------------------------------------------<
     */
    public static boolean strict(String path) {
        return ENUMS.containsKey(key(path));
    }

    /**
     * <------------------------------------------------------------------------>
     * | The two numeric limits are inclusive. No limits means an empty array.  |
     * >------------------------------------------------------------------------<
     */
    public static String[] range(String path) {
        String k = key(path);
        if (k.startsWith("menu.controls.") && k.endsWith(".slot")) return new String[] {"0", "8"};
        if (k.startsWith("handbook.") && k.endsWith(".slot")) return new String[] {"0", "26"};
        String bounds = RANGES.get(k);
        return bounds == null ? new String[0] : bounds.split(" ");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Dynamic stage links always refer to the current lesson.                |
     * >------------------------------------------------------------------------<
     */
    private static List<String> stages(ConfigurationSection root, String path) {
        if (!path.startsWith("tutorials.")) return new ArrayList<>();
        return new ArrayList<>(
                root.getStringList(path.substring(0, path.indexOf('.', 10)) + ".order"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return suggestions without echoing private configuration values.       |
     * >------------------------------------------------------------------------<
     */
    public static List<String> options(ConfigurationSection root, String path) {
        String k = key(path);
        if (root.isBoolean(path)) return words("true false");
        if (path.startsWith("language.")) return Collections.emptyList();
        if (strict(path)) return ENUMS.get(k);
        if (k.equals("view.background-color"))
            return words("default #101820 #000000 #FFFFFF #B91C3A");
        if (k.equals("view.icon")) return words("item block head");
        if (k.equals("controls.speed")) return words("0.25 0.5 1 1.5 2 4");
        if (k.equals("reward.currency")) return words("vault playerpoints");
        if (k.equals("npc.skin")) return new ArrayList<>(Schema.keys(root, "skins"));
        if (k.equals("stage.reward-pool") || k.equals("reward.pool"))
            return new ArrayList<>(Schema.keys(root, "pools"));
        if (k.equals("npc.companions")) return Collections.unmodifiableList(MOBS);
        if (k.equals("display.sound"))
            return words(
                    "minecraft:block.note_block.pling minecraft:entity.player.levelup"
                        + " minecraft:block.note_block.bell");
        if (k.equals("settings.language")) return root.getStringList("settings.languages");
        if (k.equals("settings.join")
                || k.equals("settings.assistant")
                || k.equals("requires")
                || k.equals("handbook.player-lesson")
                || k.startsWith("handbook.") && k.endsWith(".lesson")) {
            List<String> ids = new ArrayList<>(Schema.keys(root, "tutorials"));
            ids.removeIf(id -> path.equals("tutorials." + id + ".requires"));
            return ids;
        }
        if (k.equals("stage.next")
                || k.equals("stage.failure")
                || k.equals("stage.branches")
                || k.equals("order")) {
            List<String> links = stages(root, path);
            if (k.equals("stage.failure")) links.addAll(words("retry stop"));
            else if (!k.equals("order")) links.add("end");
            return links;
        }
        if (k.equals("stage.correct")) {
            int count =
                    root.getStringList(path.substring(0, path.lastIndexOf('.') + 1) + "answers")
                            .size();
            List<String> indices = new ArrayList<>();
            for (int i = 0; i <= count; i++) indices.add("" + i);
            return indices;
        }
        if (k.startsWith("interface.") && k.endsWith(".filler")) {
            List<String> items = new ArrayList<>(ITEMS);
            items.add(0, "inherit");
            return items;
        }
        if (k.endsWith(".icon")
                || k.equals("menu.filler")
                || k.startsWith("reward.items.")
                || k.equals("practice-items")
                || k.matches("npc\\.(helmet|chestplate|leggings|boots|hand|offhand)"))
            return Collections.unmodifiableList(ITEMS);
        if (k.equals("stage.track")) return words("destination npc player mob entity loc");
        if (k.equals("stage.tasks")) return TASKS;
        if (k.equals("stage.objective"))
            return words(
                    "break place kill inventory wear pickup click craft region open command"
                        + " custom");
        if (k.equals("conditions") || k.endsWith(".conditions")) return CHECKS;
        if (k.startsWith("actions.") || k.startsWith("stage.actions.") || k.equals("frame.effect"))
            return ACTIONS;
        if (duration(path))
            return k.endsWith(".time")
                    ? words("0.5s 1s 2s 3s 5s 10s")
                    : words("0s 0.5s 1s 2s 5s 10s 30s 60s");
        if (k.endsWith(".loc") || k.equals("npc.spawn")) return Collections.singletonList("here");
        return Collections.emptyList();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Task targets depend on the operation, material class and server API.   |
     * >------------------------------------------------------------------------<
     */
    public static List<String> targets(ConfigurationSection root, String kind) {
        switch (kind) {
            case "menu":
            case "button":
            case "exit":
                return new ArrayList<>(Schema.keys(root, "interface"));
            case "open":
            case "close":
                return enums(InventoryType.values());
            case "break":
            case "place":
            case "block":
                return Collections.unmodifiableList(BLOCKS);
            case "click":
            case "pickup":
            case "craft":
            case "inventory":
            case "wear":
            case "item":
                return Collections.unmodifiableList(ITEMS);
            case "kill":
            case "mob":
                return Collections.unmodifiableList(MOBS);
            case "completed":
            case "tutorial":
                return new ArrayList<>(Schema.keys(root, "tutorials"));
            case "pool":
                return new ArrayList<>(Schema.keys(root, "pools"));
            case "emote":
                return ENUMS.get("npc.emote");
            default:
                return Collections.emptyList();
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Recognize seconds separately from the settings expressed in ticks.     |
     * >------------------------------------------------------------------------<
     */
    public static boolean duration(String path) {
        String k = key(path);
        return k.endsWith(".time")
                || Arrays.asList(
                                "settings.join-delay",
                                "settings.autosave",
                                "cooldown",
                                "controls.timeout",
                                "stage.deadline",
                                "frame.pause")
                        .contains(k);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Concise field syntax for a menu item or an inline form caption.        |
     * >------------------------------------------------------------------------<
     */
    public static String hint(ConfigurationSection root, String path) {
        String k = key(path);
        String[] bounds = range(path);
        String help = HELP.getOrDefault(k, "");
        if (bounds.length > 0)
            return bounds[0] + " … " + bounds[1] + (help.isEmpty() ? "" : " · " + help);
        if (!help.isEmpty()) return help;
        if (path.startsWith("pools.")) return "Percent MATERIAL quantity";
        if (k.startsWith("interface.") && k.endsWith(".buttons"))
            return "slot;material;label;optional lore";
        if (k.endsWith(".loc") || k.equals("npc.spawn")) return "here or world x y z yaw pitch";
        if (duration(path)) return "Seconds up to 86400s, e.g. 0.5s";
        if (root.isList(path)) return "Ordered list";
        if (root.isBoolean(path)) return "true / false";
        if (strict(path)) return String.join(" · ", ENUMS.get(k));
        return "";
    }
}
