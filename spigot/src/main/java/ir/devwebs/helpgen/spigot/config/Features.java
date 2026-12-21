package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.core.lesson.LessonDefaults;

import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Fill missing settings on upgrade without replacing operator overrides. |
 * >------------------------------------------------------------------------<
 */
public final class Features {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Features utility class.                   |
     * >------------------------------------------------------------------------<
     */
    private Features() {}

    /**
     * <------------------------------------------------------------------------>
     * | Backfill global and nested settings while preserving existing operator |
     * | choices.                                                               |
     * >------------------------------------------------------------------------<
     */
    public static void upgrade(ConfigurationSection root) {
        defaults(root, LessonDefaults.globalOptions());
        ir.devwebs.helpgen.spigot.config.LibrarySettings.upgrade(root);
        for (String id : Schema.keys(root, "tutorials")) {
            ConfigurationSection lesson = root.getConfigurationSection("tutorials." + id);
            lesson(lesson);
            for (String name : Schema.keys(lesson, "steps"))
                stage(lesson.getConfigurationSection("steps." + name));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Define lesson-level defaults shared by all three modes.                |
     * >------------------------------------------------------------------------<
     */
    public static void lesson(ConfigurationSection t) {
        defaults(t, LessonDefaults.lessonOptions());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Supply neutral defaults that preserve the behavior of older timed      |
     * | stages.                                                                |
     * >------------------------------------------------------------------------<
     */
    public static void stage(ConfigurationSection s) {
        defaults(s, LessonDefaults.stageOptions());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Inherit the stage curve unless an individual frame overrides it.       |
     * >------------------------------------------------------------------------<
     */
    public static void frame(ConfigurationSection frame) {
        defaults(frame, LessonDefaults.frameOptions());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Set absent keys and populate legacy frame fields recursively.          |
     * >------------------------------------------------------------------------<
     */
    private static void defaults(ConfigurationSection section, Map<String, Object> values) {
        if (section == null) return;
        values.forEach(
                (key, value) -> {
                    if (!section.contains(key)) section.set(key, value);
                });
        for (String key : Schema.keys(section, "frames"))
            frame(section.getConfigurationSection("frames." + key));
    }
}
