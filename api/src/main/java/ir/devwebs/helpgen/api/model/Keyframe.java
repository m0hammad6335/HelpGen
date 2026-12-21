package ir.devwebs.helpgen.api.model;

import java.util.Objects;

/**
 * <------------------------------------------------------------------------>
 * | Departure point, hold time and duration of the outbound camera         |
 * | segment.                                                               |
 * >------------------------------------------------------------------------<
 */
public final class Keyframe {
    private final String location, duration, motion, hold, effect;
    private final double speed;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Keyframe with from, duration.                               |
     * >------------------------------------------------------------------------<
     */
    public Keyframe(Pose from, String duration) {
        this(from.encode(), duration, "inherit", "0s", 1, "");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Keyframe with location, duration, motion, hold, speed,      |
     * | effect.                                                                |
     * >------------------------------------------------------------------------<
     */
    public Keyframe(
            String location,
            String duration,
            String motion,
            String hold,
            double speed,
            String effect) {
        this.location = Objects.requireNonNull(location);
        this.duration = Objects.requireNonNull(duration);
        this.motion = Objects.requireNonNull(motion);
        this.hold = Objects.requireNonNull(hold);
        this.speed = speed;
        this.effect = Objects.requireNonNull(effect);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the location for this keyframe.                                 |
     * >------------------------------------------------------------------------<
     */
    public String location() {
        return location;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the duration for this keyframe.                                 |
     * >------------------------------------------------------------------------<
     */
    public String duration() {
        return duration;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the motion for this keyframe.                                   |
     * >------------------------------------------------------------------------<
     */
    public String motion() {
        return motion;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the hold for this keyframe.                                     |
     * >------------------------------------------------------------------------<
     */
    public String hold() {
        return hold;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the speed for this keyframe.                                    |
     * >------------------------------------------------------------------------<
     */
    public double speed() {
        return speed;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the effect for this keyframe.                                   |
     * >------------------------------------------------------------------------<
     */
    public String effect() {
        return effect;
    }
}
