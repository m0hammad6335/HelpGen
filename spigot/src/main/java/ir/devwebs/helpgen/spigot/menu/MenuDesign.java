package ir.devwebs.helpgen.spigot.menu;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Per-screen styling. Item overrides change presentation only and never  |
 * | grant administrative actions.                                          |
 * >------------------------------------------------------------------------<
 */
public final class MenuDesign {
    private static final List<String> SCREENS =
            Arrays.asList(
                    "home",
                    "languages",
                    "list",
                    "help",
                    "handbook",
                    "workflows",
                    "modes",
                    "editor",
                    "catalog",
                    "access",
                    "quiz",
                    "resume",
                    "skip",
                    "controls",
                    "suggestion",
                    "categories",
                    "progress",
                    "rewards",
                    "studio",
                    "search",
                    "timeline",
                    "mailbox");
    private final String template;
    private final Material filler;
    final Material background;
    final boolean glint;
    final boolean centered;

    /**
     * <------------------------------------------------------------------------>
     * | Return the filler for this menu design.                                |
     * >------------------------------------------------------------------------<
     */
    public Material filler() {
        return filler;
    }

    private final Map<Integer, String[]> buttons = new HashMap<>();

    /**
     * <------------------------------------------------------------------------>
     * | Resolve once per open inventory so a reload cannot alter the meaning   |
     * | of an existing click.                                                  |
     * >------------------------------------------------------------------------<
     */
    public MenuDesign(String key) {
        ConfigurationSection section =
                HelpGen.getPlugin(HelpGen.class)
                        .settings()
                        .getConfigurationSection("interface." + key);
        template = section.getString("title", "{title}");
        String fill = section.getString("filler", "inherit");
        filler =
                Material.matchMaterial(
                        fill.equals("inherit")
                                ? section.getRoot()
                                        .getString("menu.filler", "RED_STAINED_GLASS_PANE")
                                : fill);
        String pane = section.getString("background", "BLACK_STAINED_GLASS_PANE");
        background = pane.equals("inherit") ? filler : Material.matchMaterial(pane);
        glint = section.getBoolean("glint", true);
        centered = section.getBoolean("centered", true);
        for (String line : section.getStringList("buttons")) {
            String[] fields = parse(line);
            buttons.put(Integer.parseInt(fields[0]), fields);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Insert existing labels for dynamic screens such as quizzes and search. |
     * >------------------------------------------------------------------------<
     */
    public String title(String original) {
        return template.replace("{title}", original);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve button for menu design from slot.                              |
     * >------------------------------------------------------------------------<
     */
    public String[] button(int slot) {
        return buttons.get(slot);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Expose every screen even if no overrides have been configured yet.     |
     * >------------------------------------------------------------------------<
     */
    public static void defaults(ConfigurationSection root) {
        for (String screen : SCREENS) {
            String path = "interface." + screen + ".";
            if (!root.contains(path + "filler")) root.set(path + "filler", "inherit");
            if (!root.contains(path + "background"))
                root.set(path + "background", "BLACK_STAINED_GLASS_PANE");
            if (!root.contains(path + "glint")) root.set(path + "glint", true);
            if (!root.contains(path + "centered")) root.set(path + "centered", true);
            if (!root.contains(path + "title")) root.set(path + "title", "{title}");
            if (!root.contains(path + "buttons"))
                root.set(path + "buttons", new ArrayList<String>());
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reject malformed labels and unusable materials before the menu opens.  |
     * >------------------------------------------------------------------------<
     */
    public static void validate(ConfigurationSection root) {
        for (String screen : SCREENS) {
            String path = "interface." + screen + ".";
            Schema.require(
                    root.isString(path + "title") && root.isList(path + "buttons"),
                    "Invalid layout " + screen);
            Schema.require(
                    root.isBoolean(path + "glint") && root.isBoolean(path + "centered"),
                    "Invalid menu options for " + screen);
            for (String field : Arrays.asList("background", "filler")) {
                String fill = root.getString(path + field, "inherit");
                if (!fill.equals("inherit")) {
                    Material item = Material.matchMaterial(fill);
                    Schema.require(
                            item != null && item.isItem() && !item.isAir(),
                            "Invalid filler for " + screen);
                }
            }
            Set<Integer> used = new HashSet<>();
            for (String line : root.getStringList(path + "buttons")) {
                String[] fields = parse(line);
                int slot = Integer.parseInt(fields[0]);
                Schema.require(slot >= 0 && slot < 54 && used.add(slot), "Invalid button " + line);
                if (!fields[1].equals("-")) {
                    Material item = Material.matchMaterial(fields[1]);
                    Schema.require(
                            item != null && item.isItem() && !item.isAir(),
                            "Unknown menu material " + fields[1]);
                }
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Split a slot override while preserving separators inside the final     |
     * | lore field.                                                            |
     * >------------------------------------------------------------------------<
     */
    private static String[] parse(String line) {
        String[] parts = line.split(";", 4);
        Schema.require(parts.length >= 3, "Expected slot;material;label;optional lore");
        return parts;
    }
}
