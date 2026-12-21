package ir.devwebs.helpgen.spigot.config;

import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * <------------------------------------------------------------------------>
 * | Upgrade the stock handbook while keeping every existing ID, including  |
 * | locally edited courses.                                                |
 * >------------------------------------------------------------------------<
 */
final class CourseUpgrade {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the CourseUpgrade utility class.              |
     * >------------------------------------------------------------------------<
     */
    private CourseUpgrade() {}

    /**
     * <------------------------------------------------------------------------>
     * | Install the four documentation lessons once per server. Retain every   |
     * | existing file and redirect only stock handbook references.             |
     * >------------------------------------------------------------------------<
     */
    static void install(YamlConfiguration tree, Location spawn) throws Exception {
        if (tree.getInt("docs-version") >= 1) return;
        YamlConfiguration course = read("help/course.yml");
        YamlConfiguration library = read("library.yml");
        int slot = Schema.keys(tree, "tutorials").size();
        boolean fresh = slot == 0;
        int first = tree.getInt("menu.rows", 3) >= 3 ? 10 : 1;
        for (String mode : Defaults.MODES) {
            for (String id : library.getStringList(mode)) {
                boolean player = id.equals("docs_player");
                String path = player ? "handbook.player-lesson" : "handbook." + mode + ".lesson";
                String old = player ? "use_player" : "use_" + mode;
                String selected = tree.getString(path, id);
                String target = id;
                for (int n = 2; tree.contains("tutorials." + target); n++) target = id + "_" + n;
                YamlConfiguration spec = read("help/" + mode + "/" + id + ".yml");
                int position = fresh && slot < 4 ? first + slot * 2 : slot;
                SampleLibrary.expand(tree, target, mode, position, spec, spawn, course);
                slot++;
                if (selected.equals(id)
                        || selected.equals(old)
                        || selected.equals(old + "_interactive")) tree.set(path, target);
            }
        }
        tree.set("docs-version", 1);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve read for course upgrade from path.                             |
     * >------------------------------------------------------------------------<
     */
    private static YamlConfiguration read(String path) throws Exception {
        YamlConfiguration content = new YamlConfiguration();
        content.loadFromString(ConfigFiles.resource(path));
        return content;
    }
}
