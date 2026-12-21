package ir.devwebs.helpgen.spigot.web;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.camera.Locations;
import ir.devwebs.helpgen.spigot.config.ConfigFiles;
import ir.devwebs.helpgen.spigot.config.Schema;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * <------------------------------------------------------------------------>
 * | Server-rendered editor with a top-down preview of the saved camera and |
 * | NPC paths.                                                             |
 * >------------------------------------------------------------------------<
 */
public final class Dashboard {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Dashboard utility class.                  |
     * >------------------------------------------------------------------------<
     */
    private Dashboard() {}

    /**
     * <------------------------------------------------------------------------>
     * | Escape all configuration text before embedding it in HTML.             |
     * >------------------------------------------------------------------------<
     */
    public static String escape(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("'", "&#39;")
                .replace("\"", "&quot;");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Emit the shared editor layout.                                         |
     * >------------------------------------------------------------------------<
     */
    private static String head() {
        return "<!doctype html><html lang=en><meta charset=utf-8><meta name=viewport"
                + " content='width=device-width, initial-scale=1'><title>HelpGen"
                + " Studio</title><link rel=stylesheet href='/style.css'><script"
                + " src='/editor.js' defer></script><header><b><span>◆</span> HelpGen"
                + " Studio</b><small>1.0.0 &nbsp; / &nbsp; Local editor</small></header>";
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep the session key out of URLs, browser storage and referrers.       |
     * >------------------------------------------------------------------------<
     */
    public static String login() {
        return head()
                + "<section class=login><small>ADMINISTRATOR ACCESS</small><h1>Open your"
                + " workspace</h1><p>Run <code>/hg web</code> on this server and enter the private"
                + " session key.</p><form method=post><input type=password name=key"
                + " aria-label='Session key' required autocomplete=off><button class=primary>Open"
                + " Studio →</button></form></section>";
    }

    /**
     * <------------------------------------------------------------------------>
     * | A fresh POST carries the key on each navigation.                       |
     * >------------------------------------------------------------------------<
     */
    private static String form(String key) {
        return "<form method=post><input type=hidden name=key value='" + escape(key) + "'>";
    }

    /**
     * <------------------------------------------------------------------------>
     * | Attach an optimistic revision to every save, including global          |
     * | settings.                                                              |
     * >------------------------------------------------------------------------<
     */
    private static String hidden(String id, String area, String stage, int revision) {
        return "<input type=hidden name=id value='"
                + escape(id)
                + "'><input type=hidden name=area value='"
                + escape(area)
                + "'><input type=hidden name=stage value='"
                + escape(stage)
                + "'><input type=hidden name=revision value='"
                + revision
                + "'>";
    }

    /**
     * <------------------------------------------------------------------------>
     * | Offer a single active stage, searchable fields and a separate advanced |
     * | YAML editor for structural changes.                                    |
     * >------------------------------------------------------------------------<
     */
    public static String page(
            HelpGen plugin, String key, String id, String area, String stage, String feedback) {
        YamlConfiguration root = plugin.settings();
        StringBuilder html =
                new StringBuilder(head()).append("<main><aside><h3>Lessons</h3>").append(form(key));
        for (String lesson : plugin.playback().tutorials())
            html.append("<button name=id value='")
                    .append(escape(lesson))
                    .append("' class='")
                    .append(id.equals(lesson) ? "active" : "")
                    .append("'>")
                    .append(escape(lesson))
                    .append("</button>");
        html.append("</form><h3>Server settings</h3>").append(form(key));
        for (String group : StudioFields.SECTIONS)
            if (root.isConfigurationSection(group))
                html.append("<button name=area value='")
                        .append(group)
                        .append("' class='")
                        .append(area.equals(group) ? "active" : "")
                        .append("'>")
                        .append(group)
                        .append("</button>");
        html.append("</form></aside><section>")
                .append(form(key))
                .append(
                        "<div class=toolbar><input name=id placeholder='New lesson ID'"
                            + " aria-label='New lesson ID' pattern='[a-z0-9_\\-]{1,40}'"
                            + " required><select name=mode"
                            + " aria-label=Mode><option>view</option><option>spect</option><option>npc</option></select><button"
                            + " name=op value=create>Create draft</button></div></form>");
        if (!feedback.isEmpty())
            html.append("<p role=status>").append(escape(feedback)).append("</p>");
        boolean lesson = plugin.playback().tutorials().contains(id);
        String base = lesson ? "tutorials." + id : area;
        if (!lesson
                && (!StudioFields.SECTIONS.contains(area) || !root.isConfigurationSection(area)))
            return html.append(
                            "<h1>Choose a workspace</h1><p>Select a lesson or server section to"
                                    + " edit its settings. Changes are validated before"
                                    + " saving.</p></section></main>")
                    .toString();
        ConfigurationSection data = root.getConfigurationSection(base);
        html.append("<h1>").append(escape(lesson ? id : area)).append("</h1>");
        if (lesson) {
            html.append("<small>")
                    .append(escape(ChatColor.stripColor(plugin.metrics().report(id))))
                    .append("</small>");
            try {
                html.append(preview(data));
            } catch (RuntimeException invalid) {
                html.append("<p>Check world names to restore the route preview.</p>");
            }
            java.util.List<String> order = data.getStringList("order");
            if (!order.contains(stage)) stage = order.isEmpty() ? "" : order.get(0);
            html.append(form(key))
                    .append("<input type=hidden name=id value='")
                    .append(escape(id))
                    .append(
                            "'><div class=toolbar><label for=stage>Stage</label><select id=stage"
                                    + " name=stage>");
            for (String entry : order)
                html.append("<option ")
                        .append(entry.equals(stage) ? "selected" : "")
                        .append(">")
                        .append(escape(entry))
                        .append("</option>");
            html.append("</select><button>Load stage</button></div></form>");
        } else
            html.append(
                    "<p>Connection secrets are file-only. Change the active language with /hg"
                            + " lang.</p>");
        String meta = hidden(id, area, stage, root.saveToString().hashCode());
        html.append(form(key))
                .append(meta)
                .append(
                        "<div class='toolbar sticky'><input id=filter placeholder='Filter by key or"
                            + " value' aria-label=Filter><small id=count>0 changes</small><button"
                            + " class=primary name=op value=fields disabled>Save"
                            + " fields</button></div><div id=fields>")
                .append(new StudioFields(root).render(base, stage))
                .append("</div></form>");
        if (lesson) {
            YamlConfiguration copy = new YamlConfiguration();
            ConfigFiles.copy(copy, "lesson", data);
            html.append("<details><summary>Advanced · Full lesson YAML</summary>")
                    .append(form(key))
                    .append(meta)
                    .append(
                            "<textarea aria-label='Lesson YAML' name=yaml rows=24"
                                    + " spellcheck=false>")
                    .append(escape(copy.saveToString()))
                    .append(
                            "</textarea><button name=op value=save>Validate and save"
                                    + " YAML</button></form></details>");
        }
        return html.append("</section></main></html>").toString();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Project the current route onto horizontal world coordinates.           |
     * >------------------------------------------------------------------------<
     */
    private static String preview(ConfigurationSection t) {
        java.util.List<Location> points = new java.util.ArrayList<>();
        if ("npc".equals(t.getString("mode"))) {
            points.add(Locations.read(t.getString("npc.spawn", "here"), null));
        }
        for (String step : t.getStringList("order")) {
            ConfigurationSection s = t.getConfigurationSection("steps." + step);
            for (String frame : Schema.keys(s, "frames"))
                points.add(Locations.read(s.getString("frames." + frame + ".loc"), null));
            points.add(Locations.read(s.getString("loc"), null));
            for (String node : s.getStringList("path")) points.add(Locations.read(node, null));
        }
        points.removeIf(java.util.Objects::isNull);
        if (points.isEmpty()) return "<p>All poses use the player's starting point.</p>";
        double minX = points.stream().mapToDouble(Location::getX).min().getAsDouble();
        double minZ = points.stream().mapToDouble(Location::getZ).min().getAsDouble();
        double dx =
                Math.max(1, points.stream().mapToDouble(Location::getX).max().getAsDouble() - minX);
        double dz =
                Math.max(1, points.stream().mapToDouble(Location::getZ).max().getAsDouble() - minZ);
        StringBuilder plot = new StringBuilder("<figure aria-label='Route, X and Z'>");
        int number = 0;
        for (Location point : points)
            plot.append("<i style='left:")
                    .append(3 + 90 * (point.getX() - minX) / dx)
                    .append("%;top:")
                    .append(5 + 77 * (point.getZ() - minZ) / dz)
                    .append("%'>")
                    .append(++number)
                    .append("</i>");
        return plot.append("</figure>").toString();
    }
}
