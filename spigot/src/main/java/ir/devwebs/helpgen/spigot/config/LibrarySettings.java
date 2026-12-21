package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.api.model.Mode;
import ir.devwebs.helpgen.core.lesson.LessonDefaults;
import ir.devwebs.helpgen.spigot.menu.MenuManager;

import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Editable defaults for the handbook, ordered tasks and new lessons.     |
 * >------------------------------------------------------------------------<
 */
public final class LibrarySettings {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the LibrarySettings utility class.            |
     * >------------------------------------------------------------------------<
     */
    private LibrarySettings() {}

    /**
     * <------------------------------------------------------------------------>
     * | Supply missing values once, retaining the operator's custom text and   |
     * | commands.                                                              |
     * >------------------------------------------------------------------------<
     */
    public static void upgrade(ConfigurationSection root) {
        ir.devwebs.helpgen.spigot.menu.MenuDesign.defaults(root);
        if (!root.contains("menu.controls.handbook")) {
            Set<Integer> occupied = new HashSet<>();
            for (String key : Schema.keys(root, "menu.controls"))
                occupied.add(root.getInt("menu.controls." + key + ".slot"));
            for (int index : new int[] {5, 7, 1, 0, 2, 3, 4, 6, 8})
                if (!occupied.contains(index)) {
                    root.set("menu.controls.handbook.slot", index);
                    root.set("menu.controls.handbook.icon", "WRITABLE_BOOK");
                    break;
                }
        }
        put(root, "menu.handbook-visible", root.contains("menu.controls.handbook"));
        put(root, "menu.handbook-label", "&bHelpGen • /tutorial use");
        put(root, "handbook.title", "&3HelpGen • Guide");
        put(root, "handbook.help-title", "&3HelpGen • Handbook");
        put(root, "handbook.commands", Arrays.asList(MenuManager.LESSONS));
        put(root, "handbook.description", "&7Player and administrator walkthrough");
        put(root, "messages.tasks.prompt", "&6[{index}/{size}] &f{task} &7({count}/{required})");
        put(root, "messages.tasks.done", "&aAll tasks completed.");
        put(root, "messages.tasks.failed", "&cChallenge failed • {failure}");
        put(root, "messages.tasks.timer", "&e⏱ {seconds}s");
        put(root, "messages.tasks.progress", "&b{kind} {count}/{required}");
        put(root, "handbook.player-lesson", "docs_player");
        for (String mode : Defaults.MODES) {
            String key = "handbook." + mode + ".";
            put(root, key + "lesson", "docs_" + mode);
            put(
                    root,
                    key + "icon",
                    mode.equals("npc")
                            ? "VILLAGER_SPAWN_EGG"
                            : mode.equals("spect") ? "ENDER_EYE" : "NAME_TAG");
            put(root, key + "name", "&bHelpGen • " + mode.toUpperCase(Locale.ROOT));
            put(root, key + "slot", mode.equals("npc") ? 11 : mode.equals("spect") ? 13 : 15);
            String base = "presets." + mode + ".";
            LessonDefaults.lesson("example", Mode.parse(mode), 0)
                    .forEach(
                            (path, value) -> {
                                if (!Arrays.asList("menu.slot", "menu.title", "mode")
                                        .contains(path)) put(root, base + path, value);
                            });
        }
        LessonDefaults.stage().forEach((path, value) -> put(root, "presets.stage." + path, value));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Validate all menu entries before allowing the new configuration to go  |
     * | live.                                                                  |
     * >------------------------------------------------------------------------<
     */
    public static void validate(ConfigurationSection root) {
        ir.devwebs.helpgen.spigot.menu.MenuDesign.validate(root);
        Set<Integer> slots = new HashSet<>();
        for (String mode : Defaults.MODES) {
            String key = "handbook." + mode + ".";
            int slot = root.getInt(key + "slot", -1);
            Schema.require(slot >= 0 && slot < 27 && slots.add(slot), "Invalid handbook slot");
            org.bukkit.Material icon =
                    org.bukkit.Material.matchMaterial(root.getString(key + "icon", ""));
            Schema.require(icon != null && icon.isItem() && !icon.isAir(), "Invalid handbook icon");
            Schema.identifier(root.getString(key + "lesson", ""));
        }
        Schema.identifier(root.getString("handbook.player-lesson", "docs_player"));
        List<String> commands = root.getStringList("handbook.commands");
        Schema.require(
                commands.size() <= 54
                        && commands.stream()
                                .allMatch(line -> line.contains(" — ") && !line.endsWith(" — ")),
                "Handbook expects up to 54 command — description lines");
        for (String id : Schema.keys(root, "workflows")) {
            Schema.identifier(id);
            List<String> steps = root.getStringList("workflows." + id);
            Schema.require(
                    steps.size() <= 100
                            && steps.stream()
                                    .allMatch(
                                            line ->
                                                    !line.trim().isEmpty()
                                                            && !line.trim()
                                                                    .split(" +")[0]
                                                                    .equalsIgnoreCase("workflow")),
                    "Invalid or recursive workflow " + id);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Put using root, path, value in LibrarySettings.                        |
     * >------------------------------------------------------------------------<
     */
    private static void put(ConfigurationSection root, String path, Object value) {
        if (!root.contains(path)) root.set(path, value);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply mode or stage presets only to new entries.                       |
     * >------------------------------------------------------------------------<
     */
    public static void apply(ConfigurationSection target, String mode) {
        ConfigurationSection values = target.getRoot().getConfigurationSection("presets." + mode);
        if (values != null)
            for (String key : values.getKeys(true)) {
                if (!values.isConfigurationSection(key) && target.contains(key))
                    target.set(key, values.get(key));
            }
    }
}
