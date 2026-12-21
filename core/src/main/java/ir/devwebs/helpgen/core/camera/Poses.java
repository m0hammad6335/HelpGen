package ir.devwebs.helpgen.core.camera;

import ir.devwebs.helpgen.api.model.Pose;
import ir.devwebs.helpgen.core.*;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Parse portable poses and sample the same trajectories used in playback |
 * | and preview.                                                           |
 * >------------------------------------------------------------------------<
 */
public final class Poses {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Poses utility class.                      |
     * >------------------------------------------------------------------------<
     */
    private Poses() {}

    /**
     * <------------------------------------------------------------------------>
     * | Decode a named world and five coordinates, leaving here relative to    |
     * | the viewer.                                                            |
     * >------------------------------------------------------------------------<
     */
    public static Optional<Pose> decode(String input) {
        if ("here".equals(input)) return Optional.empty();
        String[] parts = input.trim().split("\\s+");
        int begin = parts.length - 5;
        if (begin < 1) throw new IllegalArgumentException("Expected world x y z yaw pitch");
        double[] values = new double[5];
        for (int i = 0; i < 5; i++) {
            values[i] = Double.parseDouble(parts[begin + i]);
            if (Math.abs(values[i]) > 30000000)
                throw new IllegalArgumentException("Pose outside world bounds");
        }
        String world = String.join(" ", Arrays.copyOf(parts, begin));
        return Optional.of(
                new Pose(
                        world,
                        values[0],
                        values[1],
                        values[2],
                        (float) values[3],
                        (float) values[4]));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Cross-world cuts are instantaneous. Vertical segments use a stable     |
     * | horizontal axis.                                                       |
     * >------------------------------------------------------------------------<
     */
    public static Pose interpolate(Pose a, Pose b, double t, Motion motion, double amplitude) {
        if (!a.world().equals(b.world()) || t >= 1) return b;
        if (t <= 0) return a;
        double fraction = motion.progress(t);
        double dx = b.x() - a.x(), dz = b.z() - a.z();
        double distance = Math.hypot(dx, dz);
        double offset = motion.side(t) * amplitude;
        double x = a.x() + dx * fraction + (distance == 0 ? 1 : -dz / distance) * offset;
        double z = a.z() + dz * fraction + (distance == 0 ? 0 : dx / distance) * offset;
        double y = a.y() + (b.y() - a.y()) * fraction + motion.lift(t) * amplitude;
        return new Pose(
                a.world(),
                x,
                y,
                z,
                Timeline.yaw(a.yaw(), b.yaw(), fraction),
                (float) (a.pitch() + (b.pitch() - a.pitch()) * fraction));
    }
}
