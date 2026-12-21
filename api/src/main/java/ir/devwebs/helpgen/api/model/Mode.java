package ir.devwebs.helpgen.api.model;

import java.util.Locale;

/**
 * <------------------------------------------------------------------------>
 * | Supported built-in renderers. Individual stages may override a         |
 * | lesson's mode.                                                         |
 * >------------------------------------------------------------------------<
 */
public enum Mode {
    SPECT,
    VIEW,
    NPC;

    /**
     * <------------------------------------------------------------------------>
     * | Use lowercase names for config keys and command arguments.             |
     * >------------------------------------------------------------------------<
     */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Parse a mode independently of the server locale.                       |
     * >------------------------------------------------------------------------<
     */
    public static Mode parse(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }
}
