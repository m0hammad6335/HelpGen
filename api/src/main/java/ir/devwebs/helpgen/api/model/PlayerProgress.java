package ir.devwebs.helpgen.api.model;

import java.util.Optional;

/**
 * <------------------------------------------------------------------------>
 * | Point-in-time progress, measured in server ticks and epoch             |
 * | milliseconds.                                                          |
 * >------------------------------------------------------------------------<
 */
public final class PlayerProgress {
    private final int runs, percent, duration, pending;
    private final long finished;
    private final boolean rewarded;
    private final String checkpoint;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize PlayerProgress with runs, percent, finished, duration,      |
     * | rewarded, checkpoint, pending.                                         |
     * >------------------------------------------------------------------------<
     */
    public PlayerProgress(
            int runs,
            int percent,
            long finished,
            int duration,
            boolean rewarded,
            String checkpoint,
            int pending) {
        this.runs = runs;
        this.percent = percent;
        this.finished = finished;
        this.duration = duration;
        this.rewarded = rewarded;
        this.checkpoint = checkpoint;
        this.pending = pending;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the completions for this player progress.                       |
     * >------------------------------------------------------------------------<
     */
    public int completions() {
        return runs;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the percent for this player progress.                           |
     * >------------------------------------------------------------------------<
     */
    public int percent() {
        return percent;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the last finished millis for this player progress.              |
     * >------------------------------------------------------------------------<
     */
    public long lastFinishedMillis() {
        return finished;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the last duration ticks for this player progress.               |
     * >------------------------------------------------------------------------<
     */
    public int lastDurationTicks() {
        return duration;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the rewarded for this player progress.                          |
     * >------------------------------------------------------------------------<
     */
    public boolean rewarded() {
        return rewarded;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve checkpoint for player progress.                                |
     * >------------------------------------------------------------------------<
     */
    public Optional<String> checkpoint() {
        return Optional.ofNullable(checkpoint);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the pending rewards for this player progress.                   |
     * >------------------------------------------------------------------------<
     */
    public int pendingRewards() {
        return pending;
    }
}
