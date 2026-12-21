package ir.devwebs.helpgen.api.model;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | One timed caption. Missing translations fall back to the authored      |
 * | default.                                                               |
 * >------------------------------------------------------------------------<
 */
public final class Caption {
    private final String text;
    private final String duration;
    private final Map<String, String> translations;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Caption with text, duration.                                |
     * >------------------------------------------------------------------------<
     */
    public Caption(String text, String duration) {
        this(text, duration, Collections.emptyMap());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Caption with text, duration, translations.                  |
     * >------------------------------------------------------------------------<
     */
    public Caption(String text, String duration, Map<String, String> translations) {
        this.text = Objects.requireNonNull(text);
        this.duration = Objects.requireNonNull(duration);
        this.translations = Collections.unmodifiableMap(new LinkedHashMap<>(translations));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the text for this caption.                                      |
     * >------------------------------------------------------------------------<
     */
    public String text() {
        return text;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the duration for this caption.                                  |
     * >------------------------------------------------------------------------<
     */
    public String duration() {
        return duration;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the translations for this caption.                              |
     * >------------------------------------------------------------------------<
     */
    public Map<String, String> translations() {
        return translations;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Accept both language tags and Minecraft client locale strings.         |
     * >------------------------------------------------------------------------<
     */
    public String localize(String locale) {
        String tag = locale.toLowerCase(Locale.ROOT).replace('-', '_');
        return translations.getOrDefault(tag, translations.getOrDefault(tag.split("_")[0], text));
    }
}
