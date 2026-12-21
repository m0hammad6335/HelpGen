package ir.devwebs.helpgen.spigot.text;

import net.md_5.bungee.api.ChatColor;

import java.util.regex.*;

/**
 * <------------------------------------------------------------------------>
 * | Stateless formatting, with optional MiniMessage on Adventure-enabled   |
 * | servers.                                                               |
 * >------------------------------------------------------------------------<
 */
public final class TextEffects {
    private static final Pattern HEX = Pattern.compile("&#([0-9a-fA-F]{6})");

    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the TextEffects utility class.                |
     * >------------------------------------------------------------------------<
     */
    private TextEffects() {}

    /**
     * <------------------------------------------------------------------------>
     * | Translate RGB markers and optionally deserialize MiniMessage using     |
     * | Adventure.                                                             |
     * >------------------------------------------------------------------------<
     */
    public static String rich(String message) {
        Matcher match = HEX.matcher(message);
        StringBuffer result = new StringBuffer();
        while (match.find())
            match.appendReplacement(result, ChatColor.of("#" + match.group(1)).toString());
        match.appendTail(result);
        if (!message.contains("<")) return result.toString();
        try {
            Class<?> mini = Class.forName("net.kyori.adventure.text.minimessage.MiniMessage");
            Object parser = mini.getMethod("miniMessage").invoke(null);
            Object component =
                    mini.getMethod("deserialize", String.class).invoke(parser, result.toString());
            Class<?> legacy =
                    Class.forName(
                            "net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer");
            Object builder = legacy.getMethod("builder").invoke(null);
            Class<?> type =
                    Class.forName(
                            "net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer$Builder");
            type.getMethod("hexColors").invoke(builder);
            type.getMethod("useUnusualXRepeatedCharacterHexFormat").invoke(builder);
            Object converter = type.getMethod("build").invoke(builder);
            return (String)
                    legacy.getMethod(
                                    "serialize",
                                    Class.forName("net.kyori.adventure.text.Component"))
                            .invoke(converter, component);
        } catch (ReflectiveOperationException | LinkageError missing) {
            return result.toString();
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Animate complete Unicode code points so supplementary characters stay  |
     * | intact.                                                                |
     * >------------------------------------------------------------------------<
     */
    public static String animate(String text, String effect, int tick) {
        if (effect.equals("blink")) return (tick / 10) % 2 == 0 ? text : " ";
        String plain = org.bukkit.ChatColor.stripColor(text);
        int[] points = plain.codePoints().toArray();
        if (points.length == 0) return text;
        switch (effect) {
            case "type":
                return new String(points, 0, Math.min(points.length, tick / 2 + 1));
            case "scroll":
                int offset = tick / 4 % points.length;
                return new String(points, offset, points.length - offset)
                        + new String(points, 0, offset);
            case "fade":
                int level = Math.min(255, tick * 9 + 10);
                return ChatColor.of(new java.awt.Color(level, level, level)) + plain;
            case "rainbow":
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < points.length; i++) {
                    line.append(ChatColor.of(java.awt.Color.getHSBColor((tick + i) / 40f, .8f, 1)))
                            .appendCodePoint(points[i]);
                }
                return line.toString();
            default:
                return text;
        }
    }
}
