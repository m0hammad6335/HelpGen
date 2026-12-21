package ir.devwebs.helpgen.api.platform;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Opaque per-player records. Implementations must preserve the supplied  |
 * | payload verbatim.                                                      |
 * >------------------------------------------------------------------------<
 */
public interface RecordStore extends AutoCloseable {
    /**
     * <------------------------------------------------------------------------>
     * | Return an empty string when the player has no record.                  |
     * >------------------------------------------------------------------------<
     */
    String read(UUID id) throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Replace one record atomically.                                         |
     * >------------------------------------------------------------------------<
     */
    void write(UUID id, String payload) throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Enumerate known players for migration.                                 |
     * >------------------------------------------------------------------------<
     */
    Set<UUID> ids() throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Release open files and connections.                                    |
     * >------------------------------------------------------------------------<
     */
    default void close() throws Exception {}
}
