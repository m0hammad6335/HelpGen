package ir.devwebs.helpgen.api.model;

/**
 * <------------------------------------------------------------------------>
 * | Read-only playback snapshot safe to retain after the session closes.   |
 * >------------------------------------------------------------------------<
 */
public final class PlaybackState {
    private final String tutorial, stage;
    private final Mode mode;
    private final int ticks, progress;
    private final double speed;
    private final boolean paused, preview;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize PlaybackState with tutorial, stage, mode, ticks, progress,  |
     * | speed, paused, preview.                                                |
     * >------------------------------------------------------------------------<
     */
    public PlaybackState(
            String tutorial,
            String stage,
            Mode mode,
            int ticks,
            int progress,
            double speed,
            boolean paused,
            boolean preview) {
        this.tutorial = tutorial;
        this.stage = stage;
        this.mode = mode;
        this.ticks = ticks;
        this.progress = progress;
        this.speed = speed;
        this.paused = paused;
        this.preview = preview;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the tutorial for this playback state.                           |
     * >------------------------------------------------------------------------<
     */
    public String tutorial() {
        return tutorial;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the stage for this playback state.                              |
     * >------------------------------------------------------------------------<
     */
    public String stage() {
        return stage;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the mode for this playback state.                               |
     * >------------------------------------------------------------------------<
     */
    public Mode mode() {
        return mode;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the elapsed ticks for this playback state.                      |
     * >------------------------------------------------------------------------<
     */
    public int elapsedTicks() {
        return ticks;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the objective progress for this playback state.                 |
     * >------------------------------------------------------------------------<
     */
    public int objectiveProgress() {
        return progress;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the speed for this playback state.                              |
     * >------------------------------------------------------------------------<
     */
    public double speed() {
        return speed;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the paused for this playback state.                             |
     * >------------------------------------------------------------------------<
     */
    public boolean paused() {
        return paused;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the preview for this playback state.                            |
     * >------------------------------------------------------------------------<
     */
    public boolean preview() {
        return preview;
    }
}
