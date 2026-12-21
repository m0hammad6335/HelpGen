package ir.devwebs.helpgen.core.text;

import java.util.Locale;

/**
 * <------------------------------------------------------------------------>
 * | Expand a player name into the same file-safe lesson identifier in      |
 * | hints and instructions.                                                |
 * >------------------------------------------------------------------------<
 */
public final class AuthorToken {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the AuthorToken utility class.                |
     * >------------------------------------------------------------------------<
     */
    private AuthorToken() {}

    /**
     * <------------------------------------------------------------------------>
     * | Block spaces, path separators and command syntax in identifiers        |
     * | supplied by platforms.                                                 |
     * >------------------------------------------------------------------------<
     */
    public static String expand(String text, String player) {
        if (!text.contains("{author}")) return text;
        String author = player.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        if (author.isEmpty()) throw new IllegalArgumentException("Empty author name");
        return text.replace("{author}", author);
    }
}
