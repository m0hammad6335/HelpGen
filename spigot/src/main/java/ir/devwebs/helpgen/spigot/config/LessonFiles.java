package ir.devwebs.helpgen.spigot.config;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;

/**
 * <------------------------------------------------------------------------>
 * | Expand short YAML definitions into the same editable tree created by   |
 * | the in-game editor.                                                    |
 * >------------------------------------------------------------------------<
 */
final class LessonFiles {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the LessonFiles utility class.                |
     * >------------------------------------------------------------------------<
     */
    private LessonFiles() {}

    /**
     * <------------------------------------------------------------------------>
     * | Expand a compact or native lesson using its file name and parent mode. |
     * >------------------------------------------------------------------------<
     */
    static void add(
            YamlConfiguration root,
            String mode,
            String id,
            YamlConfiguration source,
            Location spawn) {
        Schema.identifier(id);
        Schema.require(!root.contains("tutorials." + id), "Duplicate lesson " + id);
        Schema.require(mode.equals(source.getString("mode", mode)), "Wrong mode for " + id);
        int slot = Schema.keys(root, "tutorials").size();
        if (source.contains("stages")) {
            Schema.require(
                    !source.contains("steps") && !source.contains("order"),
                    "Cannot mix stages and steps");
            SampleLibrary.expand(root, id, mode, slot, source, spawn, null);
            return;
        }
        Schema.require(!source.contains("options"), "Use options only with compact stages");
        Defaults.tutorial(root, id, mode, slot);
        ConfigurationSection lesson = root.getConfigurationSection("tutorials." + id);
        for (String key : source.getKeys(false)) {
            if (!key.equals("steps")) merge(source, lesson, key);
        }
        if (!source.contains("steps")) return;
        ConfigurationSection stages = source.getConfigurationSection("steps");
        Schema.require(stages != null, "Expected a steps mapping");
        lesson.createSection("steps");
        for (String name : stages.getKeys(false)) {
            Schema.identifier(name);
            ConfigurationSection stage = stages.getConfigurationSection(name);
            Schema.require(stage != null, "Expected a mapping for " + name);
            Defaults.step(lesson, name);
            ConfigurationSection step = lesson.getConfigurationSection("steps." + name);
            if (stage.contains("texts")) step.createSection("texts");
            for (String key : stage.getKeys(false)) merge(stage, step, key);
        }
        if (!source.contains("order")) lesson.set("order", new ArrayList<>(stages.getKeys(false)));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Copy child sections with the new root so subsequent preset lookup uses |
     * | the live settings.                                                     |
     * >------------------------------------------------------------------------<
     */
    private static void merge(ConfigurationSection from, ConfigurationSection to, String key) {
        if (!from.isConfigurationSection(key)) {
            Schema.require(
                    !to.isConfigurationSection(key),
                    "Expected a mapping at " + from.getCurrentPath() + "." + key);
            to.set(key, from.get(key));
            return;
        }
        ConfigurationSection child = from.getConfigurationSection(key);
        ConfigurationSection target = to.getConfigurationSection(key);
        if (target == null) target = to.createSection(key);
        for (String name : child.getKeys(false)) merge(child, target, name);
    }
}
