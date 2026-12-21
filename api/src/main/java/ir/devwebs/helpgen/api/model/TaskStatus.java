package ir.devwebs.helpgen.api.model;

import java.util.Objects;
import java.util.Optional;

/**
 * <------------------------------------------------------------------------>
 * | Immutable snapshot of the next ordered action a viewer must perform.   |
 * >------------------------------------------------------------------------<
 */
public final class TaskStatus {
    private final int position, total, completed, required;
    private final String kind, target, hint;
    private final Pose location;
    private final double radius;

    /**
     * <------------------------------------------------------------------------>
     * | Positions start at one. Completed and required refer to repetitions of |
     * | this action only.                                                      |
     * >------------------------------------------------------------------------<
     */
    public TaskStatus(
            int position,
            int total,
            int completed,
            int required,
            String kind,
            String target,
            String hint,
            Pose location,
            double radius) {
        if (position < 1 || position > total || completed < 0 || completed >= required)
            throw new IllegalArgumentException("Invalid task progress");
        if (!Double.isFinite(radius) || radius < 0 || (radius > 0 && location == null))
            throw new IllegalArgumentException("Invalid task radius");
        this.position = position;
        this.total = total;
        this.completed = completed;
        this.required = required;
        this.kind = Objects.requireNonNull(kind);
        this.target = Objects.requireNonNull(target);
        this.hint = Objects.requireNonNull(hint);
        this.location = location;
        this.radius = radius;
    }

    /**
     * <------------------------------------------------------------------------>
     * | One-based index of this action in the stage.                           |
     * >------------------------------------------------------------------------<
     */
    public int position() {
        return position;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Number of ordered actions in this stage.                               |
     * >------------------------------------------------------------------------<
     */
    public int total() {
        return total;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Number of repetitions accepted for this action.                        |
     * >------------------------------------------------------------------------<
     */
    public int completed() {
        return completed;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Number of repetitions specified by the author.                         |
     * >------------------------------------------------------------------------<
     */
    public int required() {
        return required;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Number of matching observations still needed.                          |
     * >------------------------------------------------------------------------<
     */
    public int remaining() {
        return required - completed;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Event or predicate name expected by the objective engine.              |
     * >------------------------------------------------------------------------<
     */
    public String kind() {
        return kind;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Normalized command, menu key, material or other target of the action.  |
     * >------------------------------------------------------------------------<
     */
    public String target() {
        return target;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Authored instruction before server-specific placeholder expansion.     |
     * >------------------------------------------------------------------------<
     */
    public String hint() {
        return hint;
    }

    /**
     * <------------------------------------------------------------------------>
     * | World position of a targeted block or visit, if specified.             |
     * >------------------------------------------------------------------------<
     */
    public Optional<Pose> location() {
        return Optional.ofNullable(location);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Visit radius in blocks. A located task with radius zero targets an     |
     * | exact block.                                                           |
     * >------------------------------------------------------------------------<
     */
    public double radius() {
        return radius;
    }
}
