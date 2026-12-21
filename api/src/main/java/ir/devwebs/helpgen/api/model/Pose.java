package ir.devwebs.helpgen.api.model;

import java.util.Objects;

/**
 * <------------------------------------------------------------------------>
 * | Absolute, world-qualified camera pose independent of the Bukkit        |
 * | Location class.                                                        |
 * >------------------------------------------------------------------------<
 */
public final class Pose {
    private final String world;
    private final double x, y, z;
    private final float yaw, pitch;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Pose with world, x, y, z, yaw, pitch.                       |
     * >------------------------------------------------------------------------<
     */
    public Pose(String world, double x, double y, double z, float yaw, float pitch) {
        this.world = Objects.requireNonNull(world, "world");
        if (world.trim().isEmpty()
                || !Double.isFinite(x)
                || !Double.isFinite(y)
                || !Double.isFinite(z)
                || !Float.isFinite(yaw)
                || !Float.isFinite(pitch)) throw new IllegalArgumentException("Invalid pose");
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the world for this pose.                                        |
     * >------------------------------------------------------------------------<
     */
    public String world() {
        return world;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the x for this pose.                                            |
     * >------------------------------------------------------------------------<
     */
    public double x() {
        return x;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the y for this pose.                                            |
     * >------------------------------------------------------------------------<
     */
    public double y() {
        return y;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the z for this pose.                                            |
     * >------------------------------------------------------------------------<
     */
    public double z() {
        return z;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the yaw for this pose.                                          |
     * >------------------------------------------------------------------------<
     */
    public float yaw() {
        return yaw;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the pitch for this pose.                                        |
     * >------------------------------------------------------------------------<
     */
    public float pitch() {
        return pitch;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Move between maps while preserving the original viewing angles.        |
     * >------------------------------------------------------------------------<
     */
    public Pose relativeTo(Pose from, Pose to) {
        return new Pose(
                to.world, x - from.x + to.x, y - from.y + to.y, z - from.z + to.z, yaw, pitch);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Canonical format also accepted by the in-game editor.                  |
     * >------------------------------------------------------------------------<
     */
    public String encode() {
        return world + " " + x + " " + y + " " + z + " " + yaw + " " + pitch;
    }
}
