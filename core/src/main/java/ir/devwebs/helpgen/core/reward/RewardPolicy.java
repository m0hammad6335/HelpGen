package ir.devwebs.helpgen.core.reward;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Deterministic cooldown checks and sampling without replacement.        |
 * >------------------------------------------------------------------------<
 */
public final class RewardPolicy {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the RewardPolicy utility class.               |
     * >------------------------------------------------------------------------<
     */
    private RewardPolicy() {}

    /**
     * <------------------------------------------------------------------------>
     * | Check the reward period and claim limits before rolling for a prize.   |
     * >------------------------------------------------------------------------<
     */
    public static boolean available(
            String period, boolean once, boolean claimed, long last, long now) {
        if (!claimed) return true;
        switch (period) {
            case "daily":
                return now - last >= 86400000L;
            case "weekly":
                return now - last >= 604800000L;
            case "always":
                return true;
            case "once":
                return !once;
            default:
                throw new IllegalArgumentException("Invalid period " + period);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Test one independently weighted pool entry using a caller-supplied     |
     * | random source.                                                         |
     * >------------------------------------------------------------------------<
     */
    public static boolean roll(double percentage, Random random) {
        if (!(percentage >= 0 && percentage <= 100))
            throw new IllegalArgumentException("Chance must be 0–100");
        return random.nextDouble() * 100 < percentage;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve select for reward policy from entries, picks, limit, random.   |
     * >------------------------------------------------------------------------<
     */
    public static <T> List<T> select(List<T> entries, int picks, int limit, Random random) {
        if (picks < 0 || limit < 0) throw new IllegalArgumentException("Negative reward count");
        List<T> result = new ArrayList<>(entries);
        int size = result.size();
        if (picks > 0) {
            Collections.shuffle(result, random);
            size = Math.min(size, picks);
        }
        if (limit > 0) size = Math.min(size, limit);
        return new ArrayList<>(result.subList(0, size));
    }
}
