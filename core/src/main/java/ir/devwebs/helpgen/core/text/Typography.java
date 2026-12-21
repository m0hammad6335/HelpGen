package ir.devwebs.helpgen.core.text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <------------------------------------------------------------------------>
 * | Style prose without rewriting commands, tokens, links, formatting      |
 * | codes or non-Latin text.                                               |
 * >------------------------------------------------------------------------<
 */
public final class Typography {
    private static final String GLYPHS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
    private static final Pattern PROTECTED =
            Pattern.compile(
                    "(?:https?://|www\\.)\\S+|(?:^|(?<=\\s)|(?<=[&§][0-9a-fA-F]))/[a-zA-Z][^\\n"
                        + "•—]*|[&§](?:#[A-Fa-f0-9]{6}|[A-Fa-fK-Ok-oRrXx0-9])|\\{[^{}]+}|%[^%\\s]+%|<[^<>]+>|[a-zA-Z0-9_-]+(?:\\.[a-zA-Z0-9_-]+)+");

    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Typography utility class.                 |
     * >------------------------------------------------------------------------<
     */
    private Typography() {}

    /**
     * <------------------------------------------------------------------------>
     * | Apply small capitals while preserving command syntax and formatting    |
     * | tokens.                                                                |
     * >------------------------------------------------------------------------<
     */
    public static String smallCaps(String text) {
        Matcher tokens = PROTECTED.matcher(text);
        StringBuilder result = new StringBuilder(text);
        int start = 0;
        while (tokens.find()) {
            convert(result, start, tokens.start());
            start = tokens.end();
        }
        convert(result, start, text.length());
        return result.toString();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Convert Latin letters only between protected ranges.                   |
     * >------------------------------------------------------------------------<
     */
    private static void convert(StringBuilder text, int start, int end) {
        for (int i = start; i < end; i++) {
            char c = text.charAt(i);
            if (c >= 'A' && c <= 'Z') c = (char) (c + 32);
            if (c >= 'a' && c <= 'z') text.setCharAt(i, GLYPHS.charAt(c - 'a'));
        }
    }
}
