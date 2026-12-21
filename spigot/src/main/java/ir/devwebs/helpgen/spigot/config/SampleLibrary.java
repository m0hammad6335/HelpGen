package ir.devwebs.helpgen.spigot.config;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Expand the bundled scenarios only during installation or migration.    |
 * | Every resulting file is independent.                                   |
 * >------------------------------------------------------------------------<
 */
public final class SampleLibrary {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the SampleLibrary utility class.              |
     * >------------------------------------------------------------------------<
     */
    private SampleLibrary() {}

    /**
     * <------------------------------------------------------------------------>
     * | Compose compact lessons from local stages and an optional shared       |
     * | course.                                                                |
     * >------------------------------------------------------------------------<
     */
    static void expand(
            YamlConfiguration root,
            String id,
            String mode,
            int position,
            ConfigurationSection spec,
            Location spawn,
            ConfigurationSection course) {
        Defaults.tutorial(root, id, mode, position);
        ConfigurationSection lesson = root.getConfigurationSection("tutorials." + id);
        lesson.set("menu.title", spec.getString("title", id));
        lesson.set("menu.icon", spec.getString("icon", lesson.getString("menu.icon")));
        lesson.set(
                "menu.lore",
                Arrays.asList(
                        "&7" + spec.getString("summary", ""),
                        "&b/tutorial &f" + id,
                        "&6{total} &fstages &8• &a{runs} &fruns"));
        lesson.set("category", id.startsWith("docs_") || id.startsWith("use_") ? "HelpGen" : mode);
        lesson.set("controls.timeout", "900s");
        lesson.createSection("steps");
        copy(spec.getConfigurationSection("options"), lesson, spawn);
        List<String> order = new ArrayList<>();
        append(lesson, order, spec.getConfigurationSection("stages"), spawn);
        if (spec.getBoolean("course")) {
            append(lesson, order, course != null ? course : bundledCourse(), spawn);
        }
        Schema.require(!order.isEmpty(), "Missing stages for " + id);
        lesson.set("order", order);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve shared chapters when a compact lesson is copied directly to a  |
     * | mode directory.                                                        |
     * >------------------------------------------------------------------------<
     */
    private static ConfigurationSection bundledCourse() {
        try {
            YamlConfiguration course = new YamlConfiguration();
            course.loadFromString(ConfigFiles.resource("help/course.yml"));
            return course;
        } catch (Exception problem) {
            throw new IllegalStateException("Cannot read help/course.yml", problem);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep authored timing, display overrides and ordered requirements       |
     * | together on each chapter.                                              |
     * >------------------------------------------------------------------------<
     */
    private static void append(
            ConfigurationSection lesson,
            List<String> order,
            ConfigurationSection stages,
            Location spawn) {
        Schema.require(stages != null, "Expected a stages mapping");
        for (String name : stages.getKeys(false)) {
            Schema.identifier(name);
            Schema.require(!order.contains(name), "Duplicate stage " + name);
            ConfigurationSection item = stages.getConfigurationSection(name);
            Schema.require(item != null && item.isList("lines"), "Missing lines for " + name);
            addStage(
                    lesson,
                    order,
                    name,
                    item.getStringList("lines"),
                    item.getString("duration", "4s"));
            copy(
                    item.getConfigurationSection("options"),
                    lesson.getConfigurationSection("steps." + name),
                    spawn);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Number captions consecutively so command edits and the timeline agree. |
     * >------------------------------------------------------------------------<
     */
    private static void addStage(
            ConfigurationSection lesson,
            List<String> order,
            String name,
            List<String> lines,
            String time) {
        order.add(name);
        Defaults.step(lesson, name);
        ConfigurationSection stage = lesson.getConfigurationSection("steps." + name);
        stage.createSection("texts");
        for (int i = 0; i < lines.size(); i++) {
            String path = "texts." + (i + 1) + ".";
            stage.set(path + "message", lines.get(i));
            stage.set(path + "time", time);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Expand world-specific example coordinates without modifying any world  |
     * | blocks.                                                                |
     * >------------------------------------------------------------------------<
     */
    private static String resolve(String line, Location spawn) {
        if (spawn == null || !line.contains("{")) return line;
        return line.replace("{spawn}", point(spawn, 0, 0, 0))
                .replace("{chest}", point(spawn, 2, 0, 0))
                .replace("{anvil}", point(spawn, 3, 0, 0))
                .replace("{above}", point(spawn, 0, 9, 0))
                .replace("{east}", point(spawn, 8, 5, 0))
                .replace("{west}", point(spawn, -8, 5, 0));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve point for sample library from spawn, x, y, z.                  |
     * >------------------------------------------------------------------------<
     */
    private static String point(Location spawn, int x, int y, int z) {
        return spawn.getWorld().getName()
                + " "
                + (spawn.getBlockX() + x)
                + " "
                + (spawn.getBlockY() + y)
                + " "
                + (spawn.getBlockZ() + z);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Merge only authored leaves so each exported lesson remains fully       |
     * | editable.                                                              |
     * >------------------------------------------------------------------------<
     */
    private static void copy(ConfigurationSection source, ConfigurationSection to, Location spawn) {
        if (source == null) return;
        for (String path : source.getKeys(true)) {
            if (source.isConfigurationSection(path)) continue;
            Object value = source.get(path);
            if (value instanceof String) value = resolve((String) value, spawn);
            if (value instanceof List) {
                List<String> copy = new ArrayList<>();
                for (String line : source.getStringList(path)) copy.add(resolve(line, spawn));
                value = copy;
            }
            to.set(path, value);
        }
    }
}
