package ir.devwebs.helpgen.spigot.integration;

import org.bukkit.Location;

/**
 * <------------------------------------------------------------------------>
 * | Optional packet provider boundary. Never link its implementation on a  |
 * | plain Spigot server.                                                   |
 * >------------------------------------------------------------------------<
 */
public interface VirtualEntity {
    /**
     * <------------------------------------------------------------------------>
     * | Move using at in VirtualEntity.                                        |
     * >------------------------------------------------------------------------<
     */
    public void move(Location at);

    /**
     * <------------------------------------------------------------------------>
     * | Text using label in VirtualEntity.                                     |
     * >------------------------------------------------------------------------<
     */
    public void text(String label);

    /**
     * <------------------------------------------------------------------------>
     * | Remove in VirtualEntity.                                               |
     * >------------------------------------------------------------------------<
     */
    public void remove();
}
