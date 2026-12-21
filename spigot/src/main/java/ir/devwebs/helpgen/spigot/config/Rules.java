package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.core.*;

import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

public final class Rules {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Rules utility class.                      |
     * >------------------------------------------------------------------------<
     */
    private Rules() {}

    /**
     * <------------------------------------------------------------------------>
     * | Check nested stage options and cross-references before publication.    |
     * >------------------------------------------------------------------------<
     */
    public static void validate(ConfigurationSection t, List<String> order) {
        range(t, "npc.wait-distance", 0, 10000);
        range(t, "npc.return-distance", 0, 10000);
        range(t, "view.fade-distance", 0, 10000);
        Schema.require(
                Arrays.asList("FIXED", "VERTICAL", "HORIZONTAL", "CENTER")
                        .contains(t.getString("view.billboard")),
                "Invalid billboard");
        Schema.require(
                Arrays.asList("none", "type", "fade", "blink", "scroll", "rainbow")
                        .contains(t.getString("view.animation")),
                "Invalid text animation");
        for (String layer : t.getStringList("view.layers")) {
            String[] fields = layer.split(" ", 4);
            Schema.require(fields.length == 4, "Expected layer x y z message");
            for (int i = 0; i < 3; i++)
                Schema.require(
                        Math.abs(Double.parseDouble(fields[i])) <= 1000, "Invalid layer offset");
        }
        for (String actor : t.getStringList("npc.companions")) {
            org.bukkit.entity.EntityType type =
                    org.bukkit.entity.EntityType.valueOf(actor.split(" ", 2)[0]);
            Schema.require(type.isAlive() && type.isSpawnable(), "Invalid companion");
        }
        range(t, "controls.speed", 0.25, 4);
        range(t, "reward.chance", 0, 100);
        range(t, "reward.pick", 0, 10000);
        range(t, "reward.limit", 0, Integer.MAX_VALUE);
        range(t, "view.opacity", 0, 255);
        range(t, "view.scale", 0.1, 16);
        Schema.require(
                Arrays.asList("daily", "weekly", "once", "always")
                        .contains(t.getString("reward.period")),
                "Invalid period");
        for (String id : order) {
            ConfigurationSection s = t.getConfigurationSection("steps." + id);
            String mode = s.getString("mode");
            Schema.require(
                    "inherit".equals(mode) || Defaults.MODES.contains(mode), "Unknown stage mode");
            for (String target : s.getStringList("branches")) checkTarget(order, target);
            checkTarget(order, s.getString("next", ""));
            Timeline.ticks(s.getString("deadline", "0s"));
            range(s, "amount", 1, Integer.MAX_VALUE);
            range(s, "zoom", 0, 10);
            range(s, "shake", 0, 5);
            range(s, "orbit", -1000, 1000);
            range(s, "orbit-height", -1000, 1000);
            range(s, "orbit-speed", -3600, 3600);
            for (String field : Arrays.asList("camera-lock", "allow-look")) {
                Schema.require(
                        Arrays.asList("auto", "true", "false").contains(s.getString(field)),
                        "Use auto, true or false");
            }
            String failure = s.getString("failure");
            if (!failure.equals("stop") && !failure.equals("retry")) checkTarget(order, failure);
            Schema.require(s.getStringList("answers").size() <= 54, "Maximum 54 answers");
            Schema.require(
                    s.getStringList("branches").size() <= s.getStringList("answers").size(),
                    "Missing answer for a branch");
            new ir.devwebs.helpgen.core.objective.ObjectiveRule(
                    s.getString("objective", ""), s.getInt("amount"));
            Schema.require(
                    s.isList("tasks")
                            && s.getList("tasks").stream().allMatch(String.class::isInstance),
                    "Expected a list of task strings");
            new ir.devwebs.helpgen.core.objective.TaskSequence(s.getStringList("tasks"));
            range(s, "correct", 0, s.getStringList("answers").size());
            for (String key : Schema.keys(s, "frames")) {
                ConfigurationSection frame = s.getConfigurationSection("frames." + key);
                if (!frame.getString("motion").equals("inherit"))
                    Motion.valueOf(frame.getString("motion"));
                Timeline.ticks(frame.getString("pause"));
                range(frame, "speed", 0.1, 10);
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reject missing, non-finite or out-of-range numeric fields.             |
     * >------------------------------------------------------------------------<
     */
    private static void range(ConfigurationSection section, String key, double min, double max) {
        double value = section.getDouble(key, Double.NaN);
        Schema.require(
                value >= min && value <= max,
                section.getCurrentPath() + "." + key + " outside range");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Allow only an existing stage, a sequential edge or an explicit end.    |
     * >------------------------------------------------------------------------<
     */
    private static void checkTarget(List<String> order, String id) {
        Schema.require(
                id.isEmpty() || id.equals("end") || order.contains(id), "Missing branch " + id);
    }
}
