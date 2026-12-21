package ir.devwebs.helpgen.core.progress;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | A single write set for completion, bounded history and the reward      |
 * | reservation.                                                           |
 * >------------------------------------------------------------------------<
 */
public final class Completion {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Completion utility class.                 |
     * >------------------------------------------------------------------------<
     */
    private Completion() {}

    /**
     * <------------------------------------------------------------------------>
     * | Null removes the saved cursor. Store all keys before attempting        |
     * | delivery.                                                              |
     * >------------------------------------------------------------------------<
     */
    public static Map<String, Object> changes(
            String key, int runs, int age, long now, boolean reward, List<String> history) {
        List<String> log =
                new ArrayList<>(history.subList(Math.max(0, history.size() - 49), history.size()));
        log.add(now + " " + age + " " + reward);
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("resume", null);
        values.put("runs." + key, runs);
        values.put("duration." + key, age);
        values.put("history." + key, log);
        values.put("finished." + key, now);
        if (reward) {
            values.put("claimed." + key, true);
            values.put("paid." + key, now);
            values.put("pending." + key, true);
        }
        return values;
    }
}
