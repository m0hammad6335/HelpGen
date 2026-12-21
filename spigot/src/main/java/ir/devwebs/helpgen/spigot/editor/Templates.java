package ir.devwebs.helpgen.spigot.editor;

import ir.devwebs.helpgen.spigot.bridge.TutorialMapper;

import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Ten editable starter lessons. Replace server-dependent destinations    |
 * | before publishing.                                                     |
 * >------------------------------------------------------------------------<
 */
public final class Templates {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Templates utility class.                  |
     * >------------------------------------------------------------------------<
     */
    private Templates() {}

    /**
     * <------------------------------------------------------------------------>
     * | Expose shared template names to command completion and menus.          |
     * >------------------------------------------------------------------------<
     */
    public static Set<String> names() {
        return ir.devwebs.helpgen.core.lesson.TutorialTemplates.names();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Persist the portable draft through the standard catalog mapper.        |
     * >------------------------------------------------------------------------<
     */
    public static void create(ConfigurationSection root, String type, String id) {
        TutorialMapper.create(
                root, ir.devwebs.helpgen.core.lesson.TutorialTemplates.create(type, id));
    }
}
