package ir.devwebs.helpgen.spigot.camera;

import ir.devwebs.helpgen.api.model.Pose;
import ir.devwebs.helpgen.core.Motion;
import ir.devwebs.helpgen.core.camera.Poses;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Locale;

/**
 * <------------------------------------------------------------------------>
 * | Human-readable coordinates include orientation and support world names |
 * | with spaces.                                                           |
 * >------------------------------------------------------------------------<
 */
public final class Locations {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Locations utility class.                  |
     * >------------------------------------------------------------------------<
     */
    private Locations() {}

    /**
     * <------------------------------------------------------------------------>
     * | Encode feet coordinates and camera orientation at stable precision.    |
     * >------------------------------------------------------------------------<
     */
    public static String pack(Location at) {
        return String.format(
                Locale.ROOT,
                "%s %.5f %.5f %.5f %.3f %.3f",
                at.getWorld().getName(),
                at.getX(),
                at.getY(),
                at.getZ(),
                at.getYaw(),
                at.getPitch());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Bind a portable pose to a loaded world, or resolve here against the    |
     * | origin.                                                                |
     * >------------------------------------------------------------------------<
     */
    public static Location read(String text, Location origin) {
        if ("here".equals(text)) return origin == null ? null : origin.clone();
        Pose pose = Poses.decode(text).get();
        World world = Bukkit.getWorld(pose.world());
        if (world == null && origin != null)
            throw new IllegalArgumentException("World unavailable: " + pose.world());
        return new Location(world, pose.x(), pose.y(), pose.z(), pose.yaw(), pose.pitch());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Bind a portable pose to an available world.                            |
     * >------------------------------------------------------------------------<
     */
    public static Location location(Pose pose) {
        World world = Bukkit.getWorld(pose.world());
        if (world == null) throw new IllegalArgumentException("World unavailable: " + pose.world());
        return new Location(world, pose.x(), pose.y(), pose.z(), pose.yaw(), pose.pitch());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Strip the runtime world reference before invoking the portable math    |
     * | engine.                                                                |
     * >------------------------------------------------------------------------<
     */
    public static Pose pose(Location at) {
        return new Pose(
                at.getWorld().getName(),
                at.getX(),
                at.getY(),
                at.getZ(),
                at.getYaw(),
                at.getPitch());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply core trajectory interpolation only within one Bukkit world.      |
     * >------------------------------------------------------------------------<
     */
    public static Location between(
            Location from, Location to, double t, Motion motion, double amplitude) {
        if (from.getWorld() != to.getWorld()) return to.clone();
        Pose result = Poses.interpolate(pose(from), pose(to), t, motion, amplitude);
        return new Location(
                to.getWorld(), result.x(), result.y(), result.z(), result.yaw(), result.pitch());
    }
}
