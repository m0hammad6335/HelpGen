package ir.devwebs.helpgen.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;

/**
 * <------------------------------------------------------------------------>
 * | Shared validation for ordered stages, animation frames and captions.   |
 * >------------------------------------------------------------------------<
 */
public final class Timeline {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Timeline utility class.                   |
     * >------------------------------------------------------------------------<
     */
    private Timeline() {}

    /**
     * <------------------------------------------------------------------------>
     * | Converts seconds to server ticks, rounding upward so a cue never ends  |
     * | early.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public static int ticks(String duration) {
        if (!duration.matches("[0-9]{1,6}(\\.[0-9]{1,6})?s")) {
            throw new IllegalArgumentException("Expected seconds, e.g. 0.5s or 10s");
        }
        BigDecimal seconds = new BigDecimal(duration.substring(0, duration.length() - 1));
        if (seconds.compareTo(BigDecimal.valueOf(86400)) > 0) {
            throw new IllegalArgumentException("Maximum duration is 86400s");
        }
        return seconds.multiply(BigDecimal.valueOf(20))
                .setScale(0, RoundingMode.CEILING)
                .intValue();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolves a one-based index. Only the next consecutive number can be    |
     * | appended.                                                              |
     * >------------------------------------------------------------------------<
     */
    public static int index(int number, int size, boolean append) {
        int max = size + (append ? 1 : 0);
        if (number < 1 || number > max) {
            throw new IllegalArgumentException("Expected 1.." + max + " without gaps");
        }
        return number - 1;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Removing an entry closes the gap. A zero duration cannot create a new  |
     * | entry.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public static <T> void set(List<T> entries, int number, T value) {
        int position = index(number, entries.size(), value != null);
        if (value == null) entries.remove(position);
        else if (position == entries.size()) entries.add(value);
        else entries.set(position, value);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Swaps stages without changing other indices.                           |
     * >------------------------------------------------------------------------<
     */
    public static <T> void swap(List<T> entries, int first, int second) {
        Collections.swap(
                entries, index(first, entries.size(), false), index(second, entries.size(), false));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Interpolates across the shortest yaw arc, including the +/-180         |
     * | boundary.                                                              |
     * >------------------------------------------------------------------------<
     */
    public static float yaw(float start, float end, double progress) {
        double arc = ((end - start) % 360 + 540) % 360 - 180;
        return (float) (start + arc * progress);
    }
}
