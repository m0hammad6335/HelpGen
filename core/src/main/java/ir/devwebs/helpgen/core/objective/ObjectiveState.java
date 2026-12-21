package ir.devwebs.helpgen.core.objective;

import ir.devwebs.helpgen.core.Timeline;

/**
 * <------------------------------------------------------------------------>
 * | Tracks one attempt, independent of the inventory, world and UI used    |
 * | for the question.                                                      |
 * >------------------------------------------------------------------------<
 */
public final class ObjectiveState {
    private final ObjectiveRule rule;
    private final int options, correct, deadline;
    private int progress, answer, elapsed;
    private boolean asked;

    /**
     * <------------------------------------------------------------------------>
     * | A correct answer of zero means that any choice can select a branch.    |
     * >------------------------------------------------------------------------<
     */
    public ObjectiveState(ObjectiveRule rule, int options, int correct, int deadline) {
        this.rule = rule;
        if (correct < 0 || correct > options || deadline < 0)
            throw new IllegalArgumentException("Invalid quiz");
        this.options = options;
        this.correct = correct;
        this.deadline = deadline;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reapply only counters valid for the current version of this stage.     |
     * >------------------------------------------------------------------------<
     */
    public void restore(int count, int elapsed, int choice) {
        progress = Math.max(0, Math.min(rule.required(), count));
        this.elapsed = Math.max(0, Math.min(elapsed, deadline));
        answer = choice > 0 && choice <= options ? choice : 0;
        asked = answer > 0;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Count a matching world event once, stopping at the required amount.    |
     * >------------------------------------------------------------------------<
     */
    public boolean observe(String kind, String value, int amount) {
        if (!rule.accepts(kind, value) || satisfied()) return false;
        credit(amount);
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Credit a validated party event.                                        |
     * >------------------------------------------------------------------------<
     */
    public void credit(int amount) {
        progress = rule.credit(progress, amount);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the progress for this objective state.                          |
     * >------------------------------------------------------------------------<
     */
    public int progress() {
        return progress;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the elapsed for this objective state.                           |
     * >------------------------------------------------------------------------<
     */
    public int elapsed() {
        return elapsed;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the answer for this objective state.                            |
     * >------------------------------------------------------------------------<
     */
    public int answer() {
        return answer;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check whether the requested event count has been reached.              |
     * >------------------------------------------------------------------------<
     */
    public boolean satisfied() {
        return progress >= rule.required();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Report an unanswered quiz even before its first display.               |
     * >------------------------------------------------------------------------<
     */
    public boolean waiting() {
        return options > 0 && answer == 0;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Show the question exactly once unless the stage restarts.              |
     * >------------------------------------------------------------------------<
     */
    public boolean prompt() {
        if (!waiting() || asked) return false;
        asked = true;
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reject unsolicited or duplicate answers.                               |
     * >------------------------------------------------------------------------<
     */
    public void answer(int number) {
        Timeline.index(number, options, false);
        if (!asked || answer != 0) throw new IllegalArgumentException("No question pending");
        answer = number;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Give a valid answer priority over expiry on the last tick.             |
     * >------------------------------------------------------------------------<
     */
    public boolean failed() {
        if (answer > 0 && correct > 0 && answer != correct) return true;
        return deadline > 0 && ++elapsed > deadline;
    }
}
