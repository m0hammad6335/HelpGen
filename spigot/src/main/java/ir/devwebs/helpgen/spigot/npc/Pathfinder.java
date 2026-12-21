package ir.devwebs.helpgen.spigot.npc;

import org.bukkit.Location;
import org.bukkit.block.Block;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Bounded A* search across loaded columns, with one-block ascents and    |
 * | safe descents.                                                         |
 * >------------------------------------------------------------------------<
 */
public final class Pathfinder {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Pathfinder utility class.                 |
     * >------------------------------------------------------------------------<
     */
    private Pathfinder() {}

    private static final class Node {
        final Block block;
        final Node parent;
        final int cost, score;

        /**
         * <------------------------------------------------------------------------>
         * | Initialize Node with block, parent, end.                               |
         * >------------------------------------------------------------------------<
         */
        Node(Block block, Node parent, Block end) {
            this.block = block;
            this.parent = parent;
            cost = parent == null ? 0 : parent.cost + 1;
            score =
                    cost
                            + Math.abs(block.getX() - end.getX())
                            + Math.abs(block.getZ() - end.getZ());
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Refuse cross-chunk pathfinding if either endpoint is not loaded.       |
     * >------------------------------------------------------------------------<
     */
    private static boolean loaded(Location at) {
        return at.getWorld() != null
                && at.getWorld().isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Search loaded walkable columns and reconstruct waypoints in travel     |
     * | order.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public static List<Location> find(Location origin, Location destination) {
        if (origin.getWorld() != destination.getWorld())
            return Collections.singletonList(destination);
        if (!loaded(origin) || !loaded(destination))
            throw new IllegalArgumentException("The guide route must use loaded chunks");
        Block end = destination.getBlock();
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingInt(node -> node.score));
        open.add(new Node(origin.getBlock(), null, end));
        Set<Block> visited = new HashSet<>();
        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!open.isEmpty() && visited.size() < 2048) {
            Node current = open.poll();
            Block here = current.block;
            if (!visited.add(here)) continue;
            if (here.equals(end)) {
                LinkedList<Location> path = new LinkedList<>();
                path.add(destination);
                for (Node node = current.parent;
                        node != null && node.parent != null;
                        node = node.parent) {
                    path.addFirst(node.block.getLocation().add(.5, 0, .5));
                }
                return path;
            }
            for (int[] d : directions) {
                /*
                 * <------------------------------------------------------------------------>
                 * | Check the neighbor column before resolving blocks in an unloaded       |
                 * | chunk.                                                                 |
                 * >------------------------------------------------------------------------<
                 */
                if (!here.getWorld()
                        .isChunkLoaded((here.getX() + d[0]) >> 4, (here.getZ() + d[1]) >> 4))
                    continue;
                for (int y : new int[] {0, 1, -1, -2}) {
                    Block next = here.getRelative(d[0], y, d[1]);
                    if (visited.contains(next)
                            || !next.isPassable()
                            || next.isLiquid()
                            || !next.getRelative(0, 1, 0).isPassable()
                            || !next.getRelative(0, -1, 0).getType().isSolid()) continue;
                    if (y > 0 && !here.getRelative(0, 2, 0).isPassable()) continue;
                    open.add(new Node(next, current, end));
                    break;
                }
            }
        }
        throw new IllegalArgumentException("No walkable route. Add intermediate waypoints.");
    }
}
