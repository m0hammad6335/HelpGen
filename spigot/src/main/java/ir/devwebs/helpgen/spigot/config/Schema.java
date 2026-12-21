package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.core.Motion;
import ir.devwebs.helpgen.core.Timeline;
import ir.devwebs.helpgen.core.camera.Poses;
import ir.devwebs.helpgen.spigot.reward.RewardManager;

import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Validate a candidate in isolation before changing the running          |
 * | configuration.                                                         |
 * >------------------------------------------------------------------------<
 */
public final class Schema {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Schema utility class.                     |
     * >------------------------------------------------------------------------<
     */
    private Schema() {}

    /**
     * <------------------------------------------------------------------------>
     * | Validate global controls, uniqueness, prerequisite chains and nested   |
     * | lesson settings.                                                       |
     * >------------------------------------------------------------------------<
     */
    public static void validate(YamlConfiguration config) {
        LibrarySettings.validate(config);
        for (String mode : Defaults.MODES)
            validateView(config.getConfigurationSection("presets." + mode));
        checkTools(config);
        require(
                config.isBoolean("settings.small-caps"),
                "Expected boolean for settings.small-caps");
        LanguageFiles.check(config.getString("settings.language"));
        require(config.getInt("schema") == 3, "Expected schema 3");
        require(
                !config.contains("layout") && !config.contains("lesson-folder"),
                "Reserved layout keys");
        for (String key : Schema.keys(config, "language.hints")) {
            String hint = config.getString("language.hints." + key, "");
            require(
                    hint.matches("\\[[^\\s\\[\\]]{1,40}\\]"),
                    "Expected a single bracketed hint at " + key);
        }
        require(config.isConfigurationSection("storage"), "Missing storage");
        range(config, "menu.rows", 2, 6);
        range(config, "settings.refresh-ticks", 1, 100);
        Timeline.ticks(config.getString("settings.join-delay", "2s"));
        icon(config.getString("menu.filler"));
        Set<Integer> slots = new HashSet<>();
        for (String action : keys(config, "menu.controls")) {
            String prefix = "menu.controls." + action;
            range(config, prefix + ".slot", 0, 8);
            require(slots.add(config.getInt(prefix + ".slot")), "Two controls use the same slot");
            icon(config.getString(prefix + ".icon"));
        }
        for (String pool : keys(config, "pools")) {
            identifier(pool);
            for (String entry : config.getStringList("pools." + pool)) {
                String[] parts = entry.split(" ", 2);
                require(parts.length == 2, "Pool entry: 50 DIAMOND 1");
                double chance = Double.parseDouble(parts[0]);
                require(chance >= 0 && chance <= 100, "Invalid pool chance");
                if (!parts[1].startsWith("ia:") && !parts[1].startsWith("oraxen:"))
                    RewardManager.parse(parts[1]);
            }
        }
        Set<String> aliases = new HashSet<>(Arrays.asList("helpgen", "hg", "tutorial"));
        aliases(config, "settings.aliases", aliases);
        ConfigurationSection tutorials = config.getConfigurationSection("tutorials");
        require(tutorials != null, "Missing tutorials");
        for (String id : tutorials.getKeys(false)) {
            identifier(id);
            require(!Defaults.RESERVED.contains(id), "Reserved name: " + id);
            ConfigurationSection t = tutorials.getConfigurationSection(id);
            require(
                    t != null && Defaults.MODES.contains(t.getString("mode")),
                    "Invalid mode for " + id);
            aliases(t, "commands", aliases);
            icon(t.getString("menu.icon"));
            range(t, "menu.slot", 0, 10000);
            range(t, "npc.scale", 0.0625, 16);
            integer(t, "view.follow-ticks", 1, 100);
            Poses.decode(t.getString("npc.spawn", "here"));
            for (String flag :
                    Arrays.asList("npc.require-click", "npc.recorded-speed", "camera.strict-lock"))
                require(t.isBoolean(flag), "Expected a boolean for " + flag);
            range(t, "npc.speed", 0.1, 100);
            range(t, "npc.text-height", -50, 50);
            range(t, "view.spacing", 0.05, 5);
            for (String field : Arrays.asList("distance", "height", "side", "orbit-speed")) {
                range(t, "view." + field, -1000, 1000);
            }
            range(t, "reward.money", 0, 1_000_000_000);
            range(t, "reward.xp", 0, 1_000_000);
            for (String key : keys(t, "reward.items")) {
                require(Integer.parseInt(key) >= 1, "Slots start at 1");
                Object item = t.get("reward.items." + key);
                if (!(item instanceof ItemStack)) RewardManager.parse(String.valueOf(item));
            }
            Timeline.ticks(t.getString("cooldown", "0s"));
            Timeline.ticks(t.getString("controls.timeout", "600s"));
            BarColor.valueOf(t.getString("display.color", "BLUE"));
            BarStyle.valueOf(t.getString("display.style", "SOLID"));
            String type = t.getString("npc.type", "WARDEN");
            if (!type.equals("PLAYER") && !type.equals("WARDEN")) {
                EntityType entity = EntityType.valueOf(type);
                require(entity.isAlive() && entity.isSpawnable(), "Expected living NPC");
            }
            validateView(t);
            List<String> order = t.getStringList("order");
            require(order.size() == new HashSet<>(order).size(), "Duplicate steps");
            require(
                    new HashSet<>(order).equals(keys(t, "steps")),
                    "order must list all steps of " + id);
            for (String stage : order) validateStep(t, stage);
            for (String stage : order)
                validatePool(config, t.getString("steps." + stage + ".reward-pool", ""));
            validatePool(config, t.getString("reward.pool", ""));
            Rules.validate(t, order);
            Set<String> chain = new HashSet<>();
            String parent = id;
            while (!parent.isEmpty()) {
                require(
                        tutorials.isConfigurationSection(parent) && chain.add(parent),
                        "Invalid prerequisite: " + parent);
                parent = tutorials.getString(parent + ".requires", "");
            }
        }
        Timeline.ticks(config.getString("settings.autosave", "15s"));
        range(config, "settings.backups", 1, 1000);
        range(config, "settings.web.port", 1024, 65535);
        String join = config.getString("settings.join", "");
        require(join.isEmpty() || tutorials.isConfigurationSection(join), "Invalid join tutorial");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reject references to pools that were renamed or removed.               |
     * >------------------------------------------------------------------------<
     */
    private static void validatePool(YamlConfiguration config, String id) {
        require(id.isEmpty() || config.isList("pools." + id), "Unknown reward pool " + id);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Require contiguous frame and caption indices and valid world poses.    |
     * >------------------------------------------------------------------------<
     */
    private static void validateStep(ConfigurationSection tutorial, String stage) {
        identifier(stage);
        ConfigurationSection step = tutorial.getConfigurationSection("steps." + stage);
        require(step != null, "Missing stage " + stage);
        Poses.decode(step.getString("loc", "here"));
        Motion.valueOf(step.getString("motion", "SMOOTH"));
        range(step, "amplitude", 0, 1000);
        range(step, "wait-radius", 0, 1000);
        require(
                Arrays.asList("auto", "true", "false")
                        .contains(step.getString("npc-click", "auto")),
                "Invalid npc-click");
        require(step.isList("tasks"), "Expected a list of tasks");
        for (String point : step.getStringList("path")) Poses.decode(point);
        for (String kind : Arrays.asList("frames", "texts")) {
            int size = keys(step, kind).size();
            for (int i = 1; i <= size; i++) {
                String prefix = kind + "." + i + ".";
                require(
                        Timeline.ticks(step.getString(prefix + "time", "0s")) > 0,
                        "Invalid " + prefix + "time");
                if (kind.equals("frames")) Poses.decode(step.getString(prefix + "loc", ""));
                else require(step.isString(prefix + "message"), "Missing " + prefix + "message");
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the immediate child keys or an empty set for an absent optional |
     * | section.                                                               |
     * >------------------------------------------------------------------------<
     */
    public static Set<String> keys(ConfigurationSection section, String path) {
        ConfigurationSection child = section.getConfigurationSection(path);
        return child == null ? Collections.emptySet() : child.getKeys(false);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply the same ID restrictions as portable API definitions.            |
     * >------------------------------------------------------------------------<
     */
    public static void identifier(String value) {
        require(
                ir.devwebs.helpgen.core.lesson.LessonValidator.validId(value),
                "Use 1-40 lowercase letters, digits, _ or -");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Signal a rejected edit before any live state is replaced.              |
     * >------------------------------------------------------------------------<
     */
    public static void require(boolean valid, String message) {
        if (!valid) throw new IllegalArgumentException(message);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Prevent collisions among built-in commands and configured aliases.     |
     * >------------------------------------------------------------------------<
     */
    private static void aliases(ConfigurationSection section, String key, Set<String> used) {
        for (String alias : section.getStringList(key)) {
            identifier(alias);
            require(used.add(alias), "Duplicate alias: " + alias);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Accept only materials that can be put in an inventory.                 |
     * >------------------------------------------------------------------------<
     */
    private static void icon(String name) {
        Material material = name == null ? null : Material.matchMaterial(name);
        require(
                material != null && material.isItem() && !material.isAir(),
                "Invalid menu icon: " + name);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Timers require whole ticks. Reject invalid values before scheduling    |
     * | work.                                                                  |
     * >------------------------------------------------------------------------<
     */
    private static void checkTools(ConfigurationSection root) {
        integer(root, "editor.prompt-ticks", 20, 72000);
        integer(root, "editor.undo-limit", 1, 500);
        integer(root, "editor.recording-max-samples", 2, 10000);
        integer(root, "editor.recording-interval", 1, 200);
        integer(root, "editor.target-distance", 1, 100);
        String cancel = root.getString("editor.cancel-word", "");
        require(
                root.isString("editor.cancel-word") && cancel.matches("[^\\s/]{1,32}"),
                "Invalid editor.cancel-word");
        integer(root, "playback.pointer-ticks", 1, 1200);
        integer(root, "playback.resume-delay", 1, 1200);
        integer(root, "playback.title-fade-in", 0, 1200);
        integer(root, "playback.title-fade-out", 0, 1200);
        range(root, "playback.volume", 0, 16);
        range(root, "playback.pitch", 0.5, 2);
        for (String key : Arrays.asList("sound", "motion", "shake", "effects"))
            require(
                    root.isBoolean("accessibility." + key),
                    "Expected boolean: accessibility." + key);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reject invalid view presets before they can seed broken lessons or     |
     * | reach the display renderer.                                            |
     * >------------------------------------------------------------------------<
     */
    private static void validateView(ConfigurationSection t) {
        require(t != null, "Missing view defaults");
        require(
                ir.devwebs.helpgen.core.view.ViewAnchor.NAMES.contains(t.getString("view.anchor")),
                "Invalid view anchor");
        require(
                Arrays.asList("LEFT", "RIGHT", "CENTER").contains(t.getString("view.alignment")),
                "Invalid view alignment");
        require(
                t.getString("view.background-color", "").matches("default|#[a-fA-F0-9]{6}"),
                "Expected default or #RRGGBB for view.background-color");
        for (String key :
                Arrays.asList(
                        "shadow", "see-through", "background", "modern", "smart", "interactive"))
            require(t.isBoolean("view." + key), "Expected a boolean for view." + key);
        integer(t, "view.background-opacity", 0, 255);
        integer(t, "view.opacity", 0, 255);
        integer(t, "view.line-width", 1, 4096);
        integer(t, "view.smooth-ticks", 0, 59);
        integer(t, "view.block-light", -1, 15);
        integer(t, "view.sky-light", -1, 15);
        for (String axis : Arrays.asList("scale-x", "scale-y", "scale"))
            range(t, "view." + axis, 0.1, 16);
        for (String axis : Arrays.asList("yaw", "pitch")) range(t, "view." + axis, -360, 360);
        for (String axis : Arrays.asList("horizontal-offset", "vertical-offset"))
            range(t, "view." + axis, 0, 5);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reject fractional settings and check the permitted inclusive range.    |
     * >------------------------------------------------------------------------<
     */
    private static void integer(ConfigurationSection root, String key, int min, int max) {
        require(root.isInt(key), key + " must be an integer");
        range(root, key, min, max);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Validate finite numeric settings against inclusive bounds.             |
     * >------------------------------------------------------------------------<
     */
    private static void range(ConfigurationSection section, String key, double min, double max) {
        double value = section.getDouble(key, Double.NaN);
        require(value >= min && value <= max, key + " must be " + min + ".." + max);
    }
}
