package ir.devwebs.helpgen.spigot.text;

import ir.devwebs.helpgen.core.text.AuthorToken;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

/**
 * <------------------------------------------------------------------------>
 * | Expands local variables first, then optional PlaceholderAPI            |
 * | placeholders.                                                          |
 * >------------------------------------------------------------------------<
 */
public final class MessageManager {
    private final Method placeholders;

    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the MessageManager utility class.             |
     * >------------------------------------------------------------------------<
     */
    public MessageManager() {
        Method method = null;
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            try {
                method =
                        Class.forName("me.clip.placeholderapi.PlaceholderAPI")
                                .getMethod("setPlaceholders", OfflinePlayer.class, String.class);
            } catch (ReflectiveOperationException ignored) {
                Bukkit.getLogger().warning(Lang.log("papi"));
            }
        }
        placeholders = method;
    }

    private static final java.util.regex.Pattern NEWLINE =
            java.util.regex.Pattern.compile("/n(?!pc(?:/|\\b)|ext\\b|ame\\b)");

    /**
     * <------------------------------------------------------------------------>
     * | Resolve breaks for message manager from value.                         |
     * >------------------------------------------------------------------------<
     */
    public static String breaks(String value) {
        return NEWLINE.matcher(value).replaceAll("\n");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Translate legacy color codes and repeated line-break markers.          |
     * >------------------------------------------------------------------------<
     */
    public static String color(String value) {
        return ChatColor.translateAlternateColorCodes('&', breaks(value));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Expand player and lesson variables before formatting rich text.        |
     * >------------------------------------------------------------------------<
     */
    public String format(
            Player p, String message, String id, String mode, int step, int total, int runs) {
        String result =
                AuthorToken.expand(Lang.style(message), p.getName())
                        .replace("{player}", p.getName())
                        .replace("{uuid}", p.getUniqueId().toString())
                        .replace("{world}", p.getWorld().getName())
                        .replace("{name}", id)
                        .replace("{mode}", mode)
                        .replace("{step}", String.valueOf(step))
                        .replace("{total}", String.valueOf(total))
                        .replace("{runs}", String.valueOf(runs));
        if (placeholders != null && result.contains("%")) {
            try {
                result = (String) placeholders.invoke(null, p, result);
            } catch (ReflectiveOperationException ignored) {
                /*
                 * <------------------------------------------------------------------------>
                 * | A failed third-party expansion must not interrupt camera restoration.  |
                 * >------------------------------------------------------------------------<
                 */
            }
        }
        return color(TextEffects.rich(result));
    }
}
