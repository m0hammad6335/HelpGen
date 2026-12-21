package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.spigot.HelpGen;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Converts the 0.1 tutorial/guide layout. The original file is always    |
 * | archived first.                                                        |
 * >------------------------------------------------------------------------<
 */
public final class Legacy {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Legacy utility class.                     |
     * >------------------------------------------------------------------------<
     */
    private Legacy() {}

    /**
     * <------------------------------------------------------------------------>
     * | Preserve old IDs and suffix colliding guide names during the first     |
     * | import.                                                                |
     * >------------------------------------------------------------------------<
     */
    public static YamlConfiguration convert(HelpGen plugin, YamlConfiguration old)
            throws Exception {
        YamlConfiguration next = new YamlConfiguration();
        try (InputStreamReader input =
                new InputStreamReader(plugin.getResource("config.yml"), StandardCharsets.UTF_8)) {
            next.load(input);
            ConfigFiles.seed(next);
        }
        int slot = 0;
        for (String root : Arrays.asList("tutorials", "guides")) {
            for (String key : Schema.keys(old, root)) {
                ConfigurationSection source = old.getConfigurationSection(root + "." + key);
                String id = key.toLowerCase(Locale.ROOT);
                if (next.contains("tutorials." + id)) id += "-guide";
                Defaults.tutorial(
                        next,
                        id,
                        source.getString("mode", root.equals("guides") ? "npc" : "spect"),
                        slot++);
                ConfigurationSection t = next.getConfigurationSection("tutorials." + id);
                t.set("steps", null);
                List<String> order = source.getStringList("order");
                t.set("order", order);
                t.set("enabled", !order.isEmpty());
                for (String path :
                        Arrays.asList(
                                "npc.type",
                                "npc.name",
                                "npc.scale",
                                "npc.silent",
                                "view.distance",
                                "view.height",
                                "view.side",
                                "reward.money")) {
                    if (source.contains(path)) t.set(path, source.get(path));
                }
                if (source.contains("reward")) {
                    t.set("reward.enabled", true);
                    t.set("reward.message", source.getString("reward.text", ""));
                    for (String item : Schema.keys(source, "reward.items")) {
                        t.set("reward.items." + item, source.get("reward.items." + item));
                    }
                }
                for (String stage : order) {
                    Defaults.step(t, stage);
                    ConfigurationSection from = source.getConfigurationSection("stages." + stage);
                    if (from == null) continue;
                    ConfigurationSection to = t.getConfigurationSection("steps." + stage);
                    to.set("loc", from.getString("loc", "here"));
                    to.set("path", from.getStringList("points"));
                    to.set("texts.1.message", from.getString("message", stage));
                    for (String group : Arrays.asList("frames", "texts")) {
                        for (String index : Schema.keys(from, group)) {
                            String prefix = group + "." + index + ".";
                            to.set(prefix + "time", from.getString(prefix + "seconds", "3s"));
                            String field = group.equals("frames") ? "loc" : "message";
                            to.set(prefix + field, from.getString(prefix + field));
                        }
                    }
                }
            }
        }
        return next;
    }
}
