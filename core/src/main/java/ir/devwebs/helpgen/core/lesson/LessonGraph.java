package ir.devwebs.helpgen.core.lesson;

import ir.devwebs.helpgen.api.model.*;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Resolves authored order, explicit links and one-based dialogue         |
 * | choices.                                                               |
 * >------------------------------------------------------------------------<
 */
public final class LessonGraph {
    private final Map<String, Integer> positions = new LinkedHashMap<>();
    private final List<String> order;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize LessonGraph with ids.                                       |
     * >------------------------------------------------------------------------<
     */
    public LessonGraph(List<String> ids) {
        order = new ArrayList<>(ids);
        for (int i = 0; i < order.size(); i++) {
            String id = order.get(i);
            if (positions.put(id, i) != null)
                throw new IllegalArgumentException("Repeated stage " + id);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return an empty destination only at a terminal edge.                   |
     * >------------------------------------------------------------------------<
     */
    public Optional<String> next(
            String current, String explicit, List<String> branches, int answer) {
        Integer position = positions.get(current);
        if (position == null) throw new IllegalArgumentException("Unknown stage " + current);
        String target =
                answer > 0 && answer <= branches.size() ? branches.get(answer - 1) : explicit;
        if (target.isEmpty())
            return position + 1 < order.size()
                    ? Optional.of(order.get(position + 1))
                    : Optional.empty();
        if (target.equals("end") && !positions.containsKey(target)) return Optional.empty();
        if (!positions.containsKey(target))
            throw new IllegalArgumentException("Unknown branch " + target);
        return Optional.of(target);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Completed stages before the cursor, independent of the number of       |
     * | replay attempts.                                                       |
     * >------------------------------------------------------------------------<
     */
    public int percent(String current, int completed) {
        if (completed > 0) return 100;
        return positions.getOrDefault(current, 0) * 100 / Math.max(1, order.size());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Rename-free swap used by both command and inventory editors.           |
     * >------------------------------------------------------------------------<
     */
    public List<String> swapped(int first, int second) {
        List<String> result = new ArrayList<>(order);
        ir.devwebs.helpgen.core.Timeline.swap(result, first, second);
        return result;
    }
}
