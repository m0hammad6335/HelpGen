package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.api.model.Mode;
import ir.devwebs.helpgen.core.lesson.LessonDefaults;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * <------------------------------------------------------------------------>
 * | One schema for generated files, command creation and the inventory     |
 * | editor.                                                                |
 * >------------------------------------------------------------------------<
 */
public final class Defaults {
    public static final List<String> MODES = Arrays.asList("spect", "view", "npc");
    public static final List<String> RESERVED =
            Arrays.asList(
                    "use",
                    "stop",
                    "pause",
                    "resume",
                    "toggle",
                    "menu",
                    "list",
                    "next",
                    "back",
                    "restart",
                    "history",
                    "progress",
                    "language",
                    "speed",
                    "rewards",
                    "assistant",
                    "access",
                    "answer",
                    "choose",
                    "confirm",
                    "party",
                    "intro",
                    "categories",
                    "category",
                    "search",
                    "previous");

    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Defaults utility class.                   |
     * >------------------------------------------------------------------------<
     */
    private Defaults() {}

    /**
     * <------------------------------------------------------------------------>
     * | Install the documentation catalog with no hard-coded world poses.      |
     * | Check the version marker so repeated calls keep existing changes.      |
     * >------------------------------------------------------------------------<
     */
    public static void seed(org.bukkit.configuration.file.YamlConfiguration root) {
        try {
            CourseUpgrade.install(root, null);
        } catch (Exception invalid) {
            throw new IllegalStateException("Cannot install the HelpGen documentation", invalid);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Create a complete lesson with conservative defaults for the selected   |
     * | renderer.                                                              |
     * >------------------------------------------------------------------------<
     */
    public static void tutorial(ConfigurationSection root, String id, String mode, int slot) {
        if (!MODES.contains(mode))
            throw new IllegalArgumentException("Expected spect, view or npc");
        ConfigurationSection t = root.createSection("tutorials." + id);
        LessonDefaults.lesson(id, Mode.parse(mode), slot).forEach(t::set);
        LibrarySettings.apply(t, mode);
        t.createSection("reward.items");
        t.set("order", Collections.singletonList("intro"));
        step(t, "intro");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Append the initial caption and empty route containers for one stage.   |
     * >------------------------------------------------------------------------<
     */
    public static void step(ConfigurationSection tutorial, String name) {
        ConfigurationSection step = tutorial.createSection("steps." + name);
        LessonDefaults.stage().forEach(step::set);
        LibrarySettings.apply(step, "stage");
        step.createSection("frames");
    }
}
