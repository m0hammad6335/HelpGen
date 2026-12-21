package ir.devwebs.helpgen.core.camera;

import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.core.*;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Ordered camera segments. A hold is applied at the departure pose.      |
 * >------------------------------------------------------------------------<
 */
public final class CameraTrack {
    private final List<Segment> parts = new ArrayList<>();
    private final double amplitude;
    private int index;
    private int tick;

    private static final class Segment {
        final Pose from, to;
        final int duration, hold;
        final Motion motion;
        final String cue;

        /**
         * <------------------------------------------------------------------------>
         * | Initialize Segment with from, to, duration, motion, hold, cue.         |
         * >------------------------------------------------------------------------<
         */
        Segment(Pose from, Pose to, int duration, Motion motion, int hold, String cue) {
            this.from = from;
            this.to = to;
            this.duration = Math.max(1, duration);
            this.motion = motion;
            this.hold = hold;
            this.cue = cue;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize the curve amplitude used for every sampled segment.         |
     * >------------------------------------------------------------------------<
     */
    public CameraTrack(double amplitude) {
        this.amplitude = amplitude;
    }

    /**
     * <------------------------------------------------------------------------>
     * | A linear NPC waypoint specified in blocks per second.                  |
     * >------------------------------------------------------------------------<
     */
    public void waypoint(Pose from, Pose to, double speed) {
        if (!Double.isFinite(speed) || speed <= 0)
            throw new IllegalArgumentException("Invalid waypoint speed");
        double distance =
                from.world().equals(to.world())
                        ? Math.hypot(
                                Math.hypot(to.x() - from.x(), to.z() - from.z()), to.y() - from.y())
                        : 0;
        parts.add(
                new Segment(
                        from, to, (int) Math.ceil(distance * 20 / speed), Motion.LINEAR, 0, ""));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve each frame's outbound motion, ending at the destination of the |
     * | stage.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public void frames(List<Keyframe> frames, Pose origin, Pose destination, Motion defaultCurve) {
        for (int i = 0; i < frames.size(); i++) {
            Keyframe frame = frames.get(i);
            Pose from = Poses.decode(frame.location()).orElse(origin);
            Pose to =
                    i + 1 == frames.size()
                            ? destination
                            : Poses.decode(frames.get(i + 1).location()).orElse(origin);
            Motion curve =
                    frame.motion().equals("inherit")
                            ? defaultCurve
                            : Motion.valueOf(frame.motion());
            int ticks = (int) Math.ceil(Timeline.ticks(frame.duration()) / frame.speed());
            parts.add(
                    new Segment(
                            from, to, ticks, curve, Timeline.ticks(frame.hold()), frame.effect()));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Bound restored indices if the author shortened the route while the     |
     * | player was offline.                                                    |
     * >------------------------------------------------------------------------<
     */
    public void restore(int part, int ticks) {
        index = Math.max(0, Math.min(part, parts.size()));
        tick =
                moving()
                        ? Math.max(
                                0,
                                Math.min(
                                        ticks,
                                        parts.get(index).duration - 1 + parts.get(index).hold))
                        : 0;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the index for this camera track.                                |
     * >------------------------------------------------------------------------<
     */
    public int index() {
        return index;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the tick for this camera track.                                 |
     * >------------------------------------------------------------------------<
     */
    public int tick() {
        return tick;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Platform callback for stage-specific effects.                          |
     * >------------------------------------------------------------------------<
     */
    @FunctionalInterface
    public interface Cue {
        /**
         * <------------------------------------------------------------------------>
         * | Execute using action in Cue.                                           |
         * >------------------------------------------------------------------------<
         */
        void execute(String action) throws Exception;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check if another animation sample is available.                        |
     * >------------------------------------------------------------------------<
     */
    public boolean moving() {
        return index < parts.size();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Step one animation tick and fire the optional entry action exactly     |
     * | once.                                                                  |
     * >------------------------------------------------------------------------<
     */
    public Pose advance(Cue actions) throws Exception {
        Segment part = parts.get(index);
        if (tick++ == 0) actions.execute(part.cue);
        if (tick <= part.hold) return part.from;
        double t = (tick - part.hold) / (double) part.duration;
        if (t >= 1) {
            index++;
            tick = 0;
        }
        return Poses.interpolate(part.from, part.to, t, part.motion, amplitude);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Sample the curve at regular intervals for a non-destructive editor     |
     * | preview.                                                               |
     * >------------------------------------------------------------------------<
     */
    public List<Pose> preview() {
        List<Pose> points = new ArrayList<>();
        for (Segment part : parts)
            for (int n = 0; n < 20; n++) {
                points.add(Poses.interpolate(part.from, part.to, n / 20d, part.motion, amplitude));
            }
        return points;
    }
}
