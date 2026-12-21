package ir.devwebs.helpgen.core.playback;

/**
 * <------------------------------------------------------------------------>
 * | Convert wall ticks to animation ticks without accumulating rounding    |
 * | error on slow playback.                                                |
 * >------------------------------------------------------------------------<
 */
public final class PlaybackClock {
    private double fraction;
    private double speed;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize PlaybackClock with speed.                                   |
     * >------------------------------------------------------------------------<
     */
    public PlaybackClock(double speed) {
        setSpeed(speed);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Read the current logical tick multiplier.                              |
     * >------------------------------------------------------------------------<
     */
    public double speed() {
        return speed;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reject non-finite speeds and keep work bounded per tick.               |
     * >------------------------------------------------------------------------<
     */
    public void setSpeed(double value) {
        if (!Double.isFinite(value) || value < .25 || value > 4)
            throw new IllegalArgumentException("Speed must be 0.25–4");
        speed = value;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Preserve fractional ticks until enough time has accrued.               |
     * >------------------------------------------------------------------------<
     */
    public int advance(boolean paused) {
        if (paused) return 0;
        fraction += speed;
        int ticks = (int) (fraction + 1.0e-9);
        fraction = Math.max(0, fraction - ticks);
        return ticks;
    }
}
