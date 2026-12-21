package ir.devwebs.helpgen.spigot.web;

import static ir.devwebs.helpgen.spigot.web.Dashboard.escape;

import ir.devwebs.helpgen.spigot.config.FieldGuide;
import ir.devwebs.helpgen.spigot.config.Schema;

import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Build typed controls directly from the live schema. A form can only    |
 * | modify existing leaves within the selected section.                    |
 * >------------------------------------------------------------------------<
 */
final class StudioFields {
    private final ConfigurationSection root;
    private final Map<List<String>, String> lists = new LinkedHashMap<>();
    private final StringBuilder output = new StringBuilder();
    static final List<String> SECTIONS =
            Arrays.asList(
                    "settings",
                    "menu",
                    "handbook",
                    "interface",
                    "presets",
                    "messages",
                    "storage",
                    "editor",
                    "playback",
                    "accessibility",
                    "pools",
                    "skins",
                    "workflows",
                    "language");

    /**
     * <------------------------------------------------------------------------>
     * | Bind metadata lookups to the same snapshot used for the revision       |
     * | check.                                                                 |
     * >------------------------------------------------------------------------<
     */
    StudioFields(ConfigurationSection root) {
        this.root = root;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restrict edits to one lesson or one global section. Never render       |
     * | credentials or allow an implicit language-pack switch.                 |
     * >------------------------------------------------------------------------<
     */
    static boolean allowed(String base, String key) {
        return key.startsWith(base + ".")
                && !key.equals("settings.language")
                && !key.matches("storage\\.(password|user|url)")
                && !key.endsWith(".lab-owner")
                && !key.endsWith(".revision")
                && !key.equals(base + ".mode");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Render overview fields and the selected stage, keeping large courses   |
     * | usable without thousands of hidden inputs.                             |
     * >------------------------------------------------------------------------<
     */
    String render(String base, String stage) {
        ConfigurationSection section = root.getConfigurationSection(base);
        if (section == null) return "";
        for (String field : section.getKeys(true)) {
            if (field.startsWith("steps.") && !field.startsWith("steps." + stage + ".")) continue;
            String path = base + "." + field;
            if (section.isConfigurationSection(field) || !allowed(base, path)) continue;
            Object value = section.get(field);
            String kind =
                    value instanceof Boolean
                            ? "Switch"
                            : value instanceof List
                                    ? "Ordered list"
                                    : value instanceof Number
                                            ? "Number"
                                            : FieldGuide.strict(path) ? "Choice" : "Text";
            output.append("<div class='field' data-path='")
                    .append(escape(path))
                    .append("'><div class='label'><b>")
                    .append(escape(field))
                    .append("</b><small>")
                    .append(kind)
                    .append("</small></div>");
            List<String> options = FieldGuide.options(root, path);
            String hint = FieldGuide.hint(root, path);
            if (!hint.isEmpty() && !FieldGuide.strict(path))
                output.append("<small>").append(escape(hint)).append("</small>");
            if (value instanceof List) {
                output.append("<div class=rows>");
                for (String line : section.getStringList(field)) row(path, line, options);
                output.append("</div><template>");
                row(path, "", options);
                output.append("</template><button type=button data-add>＋ Add entry</button>");
            } else if (value instanceof String
                    || value instanceof Number
                    || value instanceof Boolean) input(path, value, options);
            else
                output.append(
                        "<small>Serialized item · Edit metadata with the inventory reward editor or"
                            + " advanced YAML.</small>");
            output.append("</div>");
        }
        for (Map.Entry<List<String>, String> list : lists.entrySet()) {
            output.append("<datalist id=").append(list.getValue()).append(">");
            for (String x : list.getKey())
                output.append("<option value='").append(escape(x)).append("'></option>");
            output.append("</datalist>");
        }
        return output.toString();
    }

    /**
     * <------------------------------------------------------------------------>
     * | One row per list entry. Preserve embedded pipes and order without      |
     * | delimiter parsing.                                                     |
     * >------------------------------------------------------------------------<
     */
    private void row(String path, String value, List<String> options) {
        output.append("<div class=row>");
        input(path, value, options);
        output.append(
                "<button type=button aria-label='Move up' data-up>↑</button><button type=button"
                    + " aria-label='Move down' data-down>↓</button><button type=button"
                    + " aria-label='Remove' data-remove>×</button></div>");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use strict selects for enums, suggestions for open vocabularies and    |
     * | native range validation for numbers.                                   |
     * >------------------------------------------------------------------------<
     */
    private void input(String path, Object value, List<String> options) {
        String v = value.toString(), attrs = " data-field aria-label='" + escape(path) + "'";
        if (value instanceof Boolean || FieldGuide.strict(path)) {
            output.append("<select").append(attrs).append(">");
            Set<String> choices = new LinkedHashSet<>(options);
            choices.add(v);
            for (String opt : choices)
                output.append("<option value='")
                        .append(escape(opt))
                        .append("'")
                        .append(opt.equals(v) ? " selected" : "")
                        .append(">")
                        .append(escape(opt))
                        .append("</option>");
            output.append("</select>");
            return;
        }
        if (v.contains("\n") || v.length() > 95) {
            output.append("<textarea rows=3")
                    .append(attrs)
                    .append(">")
                    .append(escape(v))
                    .append("</textarea>");
            return;
        }
        output.append("<input").append(attrs).append(" value='").append(escape(v)).append("'");
        if (value instanceof Number) {
            String[] bounds = FieldGuide.range(path);
            output.append(" type=number required step=")
                    .append(value instanceof Integer ? "1" : "any");
            if (bounds.length == 2)
                output.append(" min=").append(bounds[0]).append(" max=").append(bounds[1]);
        }
        if (!options.isEmpty())
            output.append(" list=")
                    .append(lists.computeIfAbsent(options, ignored -> "opt" + lists.size()));
        output.append(">");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply only explicitly changed leaves. Reject stale, forged or          |
     * | malformed types before the server publishes the new tree.              |
     * >------------------------------------------------------------------------<
     */
    static int apply(ConfigurationSection root, String base, Map<String, String> form) {
        int changed = 0;
        for (Map.Entry<String, String> item : form.entrySet()) {
            if (!item.getKey().startsWith("path")) continue;
            String index = item.getKey().substring(4);
            Schema.require(index.matches("[0-9]+"), "Invalid field index");
            String key = item.getValue();
            Schema.require(allowed(base, key) && root.contains(key), "Invalid field: " + key);
            Object old = root.get(key), next;
            String input = form.get("value" + index + "_0");
            if (old instanceof List) {
                List<String> list = new ArrayList<>();
                for (int i = 0; form.containsKey("value" + index + "_" + i); i++)
                    list.add(form.get("value" + index + "_" + i));
                next = list;
            } else {
                Schema.require(input != null, "Missing value: " + key);
                if (old instanceof Boolean) {
                    Schema.require(
                            input.equals("true") || input.equals("false"),
                            "Expected true or false");
                    next = Boolean.valueOf(input);
                } else if (old instanceof Integer) next = Integer.valueOf(input);
                else if (old instanceof Number) {
                    double number = Double.parseDouble(input);
                    Schema.require(Double.isFinite(number), "Invalid number");
                    next = number;
                } else {
                    Schema.require(old instanceof String, "Use the item editor");
                    next = input;
                }
            }
            if (!Objects.equals(old, next)) {
                root.set(key, next);
                changed++;
            }
        }
        return changed;
    }
}
