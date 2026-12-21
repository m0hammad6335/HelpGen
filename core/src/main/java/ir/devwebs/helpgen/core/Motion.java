package ir.devwebs.helpgen.core;

/**
 * <------------------------------------------------------------------------>
 * | Time curves and optional spatial offsets for a camera segment.         |
 * >------------------------------------------------------------------------<
 */
public enum Motion {
    LINEAR,
    HOLD,
    SMOOTH,
    SMOOTHER,
    QUAD_IN,
    QUAD_OUT,
    CUBIC_IN,
    CUBIC_OUT,
    SINE_IN,
    SINE_OUT,
    SINE_IN_OUT,
    EXPO_IN,
    EXPO_OUT,
    CIRC_IN,
    CIRC_OUT,
    ARC_UP,
    ARC_DOWN,
    SWEEP_LEFT,
    SWEEP_RIGHT,
    WAVE,
    SPIRAL,
    STEP;

    /**
     * <------------------------------------------------------------------------>
     * | Normalized distance along the segment.                                 |
     * >------------------------------------------------------------------------<
     */
    public double progress(double t) {
        if (t <= 0 || t >= 1) return Math.max(0, Math.min(1, t));
        double u = 1 - t;
        switch (this) {
            case HOLD:
                return 0;
            case SMOOTH:
                return t * t * (3 - 2 * t);
            case SMOOTHER:
                return t * t * t * (t * (6 * t - 15) + 10);
            case QUAD_IN:
                return t * t;
            case QUAD_OUT:
                return 1 - u * u;
            case CUBIC_IN:
                return t * t * t;
            case CUBIC_OUT:
                return 1 - u * u * u;
            case SINE_IN:
                return 1 - Math.cos(t * Math.PI / 2);
            case SINE_OUT:
                return Math.sin(t * Math.PI / 2);
            case SINE_IN_OUT:
                return (1 - Math.cos(t * Math.PI)) / 2;
            case EXPO_IN:
                return (Math.pow(1024, t) - 1) / 1023;
            case EXPO_OUT:
                return 1 - (Math.pow(1024, u) - 1) / 1023;
            case CIRC_IN:
                return 1 - Math.sqrt(1 - t * t);
            case CIRC_OUT:
                return Math.sqrt(1 - u * u);
            case STEP:
                return Math.floor(t * 8) / 8;
            default:
                return t;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Vertical displacement in units of the configured amplitude.            |
     * >------------------------------------------------------------------------<
     */
    public double lift(double t) {
        switch (this) {
            case ARC_UP:
                return Math.sin(Math.PI * t);
            case ARC_DOWN:
                return -Math.sin(Math.PI * t);
            case WAVE:
                return Math.sin(2 * Math.PI * t);
            case SPIRAL:
                return Math.sin(Math.PI * t) * Math.sin(4 * Math.PI * t);
            default:
                return 0;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Horizontal displacement perpendicular to the segment.                  |
     * >------------------------------------------------------------------------<
     */
    public double side(double t) {
        switch (this) {
            case SWEEP_LEFT:
                return -Math.sin(Math.PI * t);
            case SWEEP_RIGHT:
                return Math.sin(Math.PI * t);
            case SPIRAL:
                return Math.sin(Math.PI * t) * Math.cos(4 * Math.PI * t);
            default:
                return 0;
        }
    }
}
