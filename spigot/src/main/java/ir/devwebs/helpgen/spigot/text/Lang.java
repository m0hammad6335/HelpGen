package ir.devwebs.helpgen.spigot.text;

import ir.devwebs.helpgen.core.text.Typography;
import ir.devwebs.helpgen.spigot.config.LanguageFiles;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;
import java.util.regex.*;

/**
 * <------------------------------------------------------------------------>
 * | Publish one immutable dictionary per successful reload, also safe for  |
 * | asynchronous logging.                                                  |
 * >------------------------------------------------------------------------<
 */
public final class Lang {
    private static volatile Lang active = new Lang(Collections.emptyMap(), false);
    private static final Pattern ARGUMENT = Pattern.compile("\\{(\\d+)\\}");
    private final Map<String, String> words;
    private final boolean caps;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Lang with words, caps.                                      |
     * >------------------------------------------------------------------------<
     */
    private Lang(Map<String, String> words, boolean caps) {
        this.words = words;
        this.caps = caps;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Replace the active dictionary only after configuration validation      |
     * | succeeds.                                                              |
     * >------------------------------------------------------------------------<
     */
    public static void activate(ConfigurationSection config) {
        ConfigurationSection pack = config.getConfigurationSection("language");
        Map<String, String> values = new HashMap<>();
        if (pack != null)
            for (String key : pack.getKeys(true))
                if (pack.isString(key)) values.put(key, pack.getString(key));
        active =
                new Lang(
                        Collections.unmodifiableMap(values),
                        config.getBoolean("settings.small-caps", true));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve line breaks and apply the configured typography to interface   |
     * | prose.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public static String style(String text) {
        String lines = MessageManager.breaks(text);
        return active.caps ? Typography.smallCaps(lines) : lines;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Substitute data after styling so names, commands, URLs and numbers     |
     * | remain copyable.                                                       |
     * >------------------------------------------------------------------------<
     */
    private static String fill(String template, Object... args) {
        Matcher matcher = ARGUMENT.matcher(template);
        StringBuffer output = new StringBuffer();
        while (matcher.find()) {
            if (matcher.group(1).length() > 3) continue;
            int index = Integer.parseInt(matcher.group(1));
            if (index < args.length)
                matcher.appendReplacement(
                        output, Matcher.quoteReplacement(String.valueOf(args[index])));
        }
        matcher.appendTail(output);
        return output.toString();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return a translated template without applying color codes.             |
     * >------------------------------------------------------------------------<
     */
    public static String raw(String key, Object... values) {
        return fill(active.words.getOrDefault(key, key), values);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Style the template before substituting case-sensitive values.          |
     * >------------------------------------------------------------------------<
     */
    public static String text(String key, Object... values) {
        return MessageManager.color(fill(style(active.words.getOrDefault(key, key)), values));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Honor explicit configuration overrides and translate factory defaults. |
     * >------------------------------------------------------------------------<
     */
    public static String config(ConfigurationSection config, String path, String key) {
        String original = LanguageFiles.original(path);
        String current = config.getString(path, original);
        boolean previousDefault =
                ("handbook.title".equals(path) && "&3HelpGen • راهنمای کامل".equals(current))
                        || ("handbook.description".equals(path)
                                && "&7آموزش بازیکن و مدیریت سرور".equals(current))
                        || ("messages.tasks.done".equals(path)
                                && "&aهمه کارهای این مرحله انجام شد.".equals(current));
        return previousDefault || Objects.equals(original, current)
                ? text(key)
                : MessageManager.color(current);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use the language pack's bracketed placeholder for a command argument.  |
     * >------------------------------------------------------------------------<
     */
    public static String hint(String name) {
        return active.words.getOrDefault("hints." + name, "[" + name + "]");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Translate built-in tips while keeping custom commands and descriptions |
     * | intact.                                                                |
     * >------------------------------------------------------------------------<
     */
    public static String handbook(int index, String command, String description) {
        String[] courses = {"/tutorial docs", "/hg lab view", "/hg lab spect", "/hg lab npc"};
        for (int i = 0; i < courses.length; i++)
            if (command.equals(courses[i]))
                return active.words.getOrDefault("handbook.lab-" + i, description);
        String[] labels = ir.devwebs.helpgen.spigot.menu.MenuManager.LESSONS;
        for (int i = 0; i < labels.length; i++) {
            if ((command + " — " + description).equals(labels[i])) {
                String key = i == 30 ? "lang" : i == 31 ? "list" : "tip-" + (i + 3);
                return active.words.getOrDefault("handbook." + key, description);
            }
        }
        return description;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Prefix and deliver a localized message to the original command sender. |
     * >------------------------------------------------------------------------<
     */
    public static void send(CommandSender sender, String key, Object... values) {
        sender.sendMessage(text("chat.prefix") + text(key, values));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Translate the longest recognized error prefix and retain dynamic       |
     * | details.                                                               |
     * >------------------------------------------------------------------------<
     */
    public static void error(CommandSender sender, Throwable problem) {
        String detail = problem.getMessage();
        if (detail == null || detail.isEmpty()) detail = problem.getClass().getSimpleName();
        String best = "";
        String key = null;
        for (String path : active.words.keySet()) {
            if (!path.startsWith("errors.")) continue;
            String source = LanguageFiles.original(path);
            if (source != null && source.length() > best.length() && detail.startsWith(source)) {
                best = source;
                key = path;
            }
        }
        if (problem instanceof NumberFormatException) detail = text("errors.invalid-number");
        else if (key != null) detail = text(key) + detail.substring(best.length());
        send(sender, "chat.error", detail);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Format console messages even when startup fails before loading the     |
     * | pack.                                                                  |
     * >------------------------------------------------------------------------<
     */
    public static String log(String key, Object... values) {
        String template = active.words.get("logs." + key);
        return template == null
                ? "HelpGen • " + key + " " + Arrays.toString(values)
                : fill(style(template), values);
    }
}
