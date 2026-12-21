package ir.devwebs.helpgen.spigot.bridge;

import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.spigot.config.Defaults;
import ir.devwebs.helpgen.spigot.config.Schema;

import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Bidirectional boundary between portable Java definitions and the       |
 * | plugin's YAML schema.                                                  |
 * >------------------------------------------------------------------------<
 */
public final class TutorialMapper {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the TutorialMapper utility class.             |
     * >------------------------------------------------------------------------<
     */
    private TutorialMapper() {}

    /**
     * <------------------------------------------------------------------------>
     * | Export scalar and string list options, excluding platform-specific     |
     * | ItemStack data.                                                        |
     * >------------------------------------------------------------------------<
     */
    public static Tutorial read(ConfigurationSection root) {
        List<Stage> stages = new ArrayList<>();
        for (String id : root.getStringList("order")) {
            ConfigurationSection step = root.getConfigurationSection("steps." + id);
            Stage.Builder builder =
                    Stage.builder(id)
                            .location(step.getString("loc", "here"))
                            .objective(step.getString("objective", ""), step.getInt("amount", 1))
                            .next(step.getString("next", ""));
            step.getStringList("tasks").forEach(builder::task);
            if (!"inherit".equals(step.getString("mode", "inherit")))
                builder.mode(Mode.parse(step.getString("mode")));
            for (String branch : step.getStringList("branches")) builder.branch(branch);
            for (int i = 1; i <= Schema.keys(step, "texts").size(); i++)
                builder.caption(caption(step.getConfigurationSection("texts." + i)));
            for (int i = 1; i <= Schema.keys(step, "frames").size(); i++) {
                ConfigurationSection frame = step.getConfigurationSection("frames." + i);
                builder.frame(
                        new Keyframe(
                                frame.getString("loc"),
                                frame.getString("time"),
                                frame.getString("motion", "inherit"),
                                frame.getString("pause", "0s"),
                                frame.getDouble("speed", 1),
                                frame.getString("effect", "")));
            }
            stages.add(builder.build());
        }
        Map<String, Object> options = new LinkedHashMap<>();
        for (String key : root.getKeys(true)) {
            if (key.startsWith("steps.") && key.endsWith(".tasks")) continue;
            if (key.equals("mode") || key.equals("order") || key.startsWith("reward.items."))
                continue;
            if (key.matches("steps\\.[^.]+\\.(frames|texts)\\..*")) continue;
            Object value = root.get(key);
            if (value instanceof String
                    || value instanceof Number
                    || value instanceof Boolean
                    || value instanceof List) options.put(key, value);
        }
        return new Tutorial(root.getName(), Mode.parse(root.getString("mode")), stages, options);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Gather only languages explicitly set on this caption.                  |
     * >------------------------------------------------------------------------<
     */
    public static Caption caption(ConfigurationSection source) {
        Map<String, String> translations = new LinkedHashMap<>();
        for (String key : Schema.keys(source, "lang"))
            translations.put(key, source.getString("lang." + key));
        return new Caption(
                source.getString("message", ""), source.getString("time", "1s"), translations);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Create fresh defaults, then write typed fields and apply optional      |
     * | overrides.                                                             |
     * >------------------------------------------------------------------------<
     */
    public static void create(ConfigurationSection root, Tutorial definition) {
        String path = "tutorials." + definition.id();
        Schema.require(!root.contains(path), "Duplicate tutorial ID");
        Defaults.tutorial(
                root,
                definition.id(),
                definition.mode().key(),
                Schema.keys(root, "tutorials").size());
        ConfigurationSection lesson = root.getConfigurationSection(path);
        lesson.createSection("steps");
        List<String> order = new ArrayList<>();
        for (Stage stage : definition.stages()) {
            order.add(stage.id());
            Defaults.step(lesson, stage.id());
            ConfigurationSection section = lesson.getConfigurationSection("steps." + stage.id());
            section.set("mode", stage.mode().map(Mode::key).orElse("inherit"));
            section.set("loc", stage.location());
            section.set("objective", stage.objective());
            section.set("tasks", stage.tasks());
            section.set("amount", stage.amount());
            section.set("next", stage.next());
            section.set("branches", stage.branches());
            section.createSection("texts");
            int index = 0;
            for (Caption line : stage.captions()) {
                ConfigurationSection text = section.createSection("texts." + ++index);
                text.set("message", line.text());
                text.set("time", line.duration());
                text.createSection("lang", line.translations());
            }
            index = 0;
            for (Keyframe frame : stage.frames()) {
                ConfigurationSection node = section.createSection("frames." + ++index);
                node.set("loc", frame.location());
                node.set("time", frame.duration());
                node.set("motion", frame.motion());
                node.set("pause", frame.hold());
                node.set("effect", frame.effect());
                node.set("speed", frame.speed());
            }
        }
        lesson.set("order", order);
        apply(lesson, definition.settings());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restrict mutation to real settings on the selected lesson.             |
     * >------------------------------------------------------------------------<
     */
    public static void apply(ConfigurationSection lesson, Map<String, ?> fields) {
        fields.forEach(
                (path, value) -> {
                    Schema.require(
                            lesson.contains(path) && !lesson.isConfigurationSection(path),
                            "Unknown field " + path);
                    Object before = lesson.get(path);
                    Schema.require(
                            before instanceof Number && value instanceof Number
                                    || before instanceof List && value instanceof List
                                    || before.getClass().isInstance(value),
                            "Incorrect type for " + path);
                    lesson.set(path, value);
                });
    }
}
