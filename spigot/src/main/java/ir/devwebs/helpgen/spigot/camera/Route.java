package ir.devwebs.helpgen.spigot.camera;

import ir.devwebs.helpgen.api.model.Stage;
import ir.devwebs.helpgen.core.*;
import ir.devwebs.helpgen.core.camera.CameraTrack;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.engine.ActionManager;
import ir.devwebs.helpgen.spigot.npc.Pathfinder;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Ordered camera segments. A hold is applied at the departure pose.      |
 * >------------------------------------------------------------------------<
 */
public final class Route {
    public final Location start;
    public final CameraTrack track;

    /**
     * <------------------------------------------------------------------------>
     * | Join the previous guide's waypoints to the first camera pose.          |
     * >------------------------------------------------------------------------<
     */
    public Route(
            ConfigurationSection config,
            ConfigurationSection step,
            Location origin,
            Location goal,
            Location npc,
            ConfigurationSection previous,
            Stage stage) {
        track = new CameraTrack(step.getDouble("amplitude"));
        int count = Schema.keys(step, "frames").size();
        Location first = count == 0 ? goal : Locations.read(step.getString("frames.1.loc"), origin);
        start = npc == null ? first : npc;
        if (npc != null && previous != null) {
            Location from = npc;
            List<Location> nodes = new ArrayList<>();
            for (String point : previous.getStringList("path"))
                nodes.add(Locations.read(point, origin));
            nodes.add(first);
            for (Location node : nodes) {
                List<Location> path =
                        config.getBoolean("npc.pathfind")
                                ? Pathfinder.find(from, node)
                                : Collections.singletonList(node);
                for (Location to : path) {
                    track.waypoint(
                            Locations.pose(from),
                            Locations.pose(to),
                            config.getDouble("npc.speed"));
                    from = to;
                }
            }
        }
        track.frames(
                stage.frames(),
                Locations.pose(origin),
                Locations.pose(goal),
                Motion.valueOf(step.getString("motion", "SMOOTH")));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Report whether there is an unconsumed segment.                         |
     * >------------------------------------------------------------------------<
     */
    public boolean moving() {
        return track.moving();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Deliver the effect cue and translate the next sample to a loaded       |
     * | world.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public Location advance(ActionManager actions) throws Exception {
        return Locations.location(track.advance(actions::execute));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve sampled poses for the particle preview.                        |
     * >------------------------------------------------------------------------<
     */
    public List<Location> preview() {
        List<Location> points = new ArrayList<>();
        track.preview().forEach(pose -> points.add(Locations.location(pose)));
        return points;
    }
}
