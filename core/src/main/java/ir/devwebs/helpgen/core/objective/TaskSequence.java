package ir.devwebs.helpgen.core.objective;

import ir.devwebs.helpgen.api.model.Pose;
import ir.devwebs.helpgen.api.model.TaskStatus;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Per-viewer cursor. A single event can satisfy at most one task, even   |
 * | with excess credit.                                                    |
 * >------------------------------------------------------------------------<
 */
public final class TaskSequence {
    private final List<TaskRule> rules = new ArrayList<>();
    private final List<String> script;
    private int index, count;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize TaskSequence with lines.                                    |
     * >------------------------------------------------------------------------<
     */
    public TaskSequence(List<String> lines) {
        script = Collections.unmodifiableList(new ArrayList<>(lines));
        for (String line : lines) rules.add(new TaskRule(line));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Ignore events for future steps and count only matching observations.   |
     * >------------------------------------------------------------------------<
     */
    public boolean observe(String kind, String target, Pose at, int units) {
        if (done() || units <= 0 || !current().matches(kind, target, at)) return false;
        if ((long) count + units >= current().amount()) {
            index++;
            count = 0;
        } else count += units;
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restart the sequence if its definition changed during a disconnect.    |
     * >------------------------------------------------------------------------<
     */
    public void restore(List<String> saved, int index, int count) {
        this.index = this.count = 0;
        if (!script.equals(saved) || index < 0 || index > rules.size() || count < 0) return;
        this.index = index;
        if (!done() && count < current().amount()) this.count = count;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the script for this task sequence.                              |
     * >------------------------------------------------------------------------<
     */
    public List<String> script() {
        return script;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the index for this task sequence.                               |
     * >------------------------------------------------------------------------<
     */
    public int index() {
        return index;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the count for this task sequence.                               |
     * >------------------------------------------------------------------------<
     */
    public int count() {
        return count;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return true only when every ordered requirement has been consumed.     |
     * >------------------------------------------------------------------------<
     */
    public boolean done() {
        return index == rules.size();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the active rule. Call done first to detect a completed script.  |
     * >------------------------------------------------------------------------<
     */
    public TaskRule current() {
        return rules.get(index);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Capture only the current requirement. Completed or empty sequences     |
     * | have no next action.                                                   |
     * >------------------------------------------------------------------------<
     */
    public Optional<TaskStatus> status() {
        if (done()) return Optional.empty();
        TaskRule rule = current();
        return Optional.of(
                new TaskStatus(
                        index + 1,
                        rules.size(),
                        count,
                        rule.amount(),
                        rule.kind(),
                        rule.target(),
                        rule.hint(),
                        rule.location().orElse(null),
                        rule.radius()));
    }
}
