package ir.devwebs.helpgen.api.service;

import ir.devwebs.helpgen.api.model.*;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Invoke on the player's owning server thread. Each operation targets    |
 * | one UUID.                                                              |
 * >------------------------------------------------------------------------<
 */
public interface PlaybackService {
    /**
     * <------------------------------------------------------------------------>
     * | Read a snapshot of a running session, if present.                      |
     * >------------------------------------------------------------------------<
     */
    Optional<PlaybackState> state(UUID player);

    /**
     * <------------------------------------------------------------------------>
     * | Read persisted progress for one player and lesson.                     |
     * >------------------------------------------------------------------------<
     */
    PlayerProgress progress(UUID player, String tutorial);

    /**
     * <------------------------------------------------------------------------>
     * | Continue a paused run or recover a stored checkpoint.                  |
     * >------------------------------------------------------------------------<
     */
    boolean resume(UUID player);

    /**
     * <------------------------------------------------------------------------>
     * | Pause when the lesson allows it and no listener vetoes the change.     |
     * >------------------------------------------------------------------------<
     */
    boolean pause(UUID player);

    /**
     * <------------------------------------------------------------------------>
     * | Change the running clock multiplier within 0.25 to 4.                  |
     * >------------------------------------------------------------------------<
     */
    boolean speed(UUID player, double multiplier);

    /**
     * <------------------------------------------------------------------------>
     * | Award objective credit only when the running stage expects this event. |
     * >------------------------------------------------------------------------<
     */
    boolean signal(UUID player, String event, String target, int count);

    /**
     * <------------------------------------------------------------------------>
     * | Report an observation with world coordinates. Older adapters decline   |
     * | located events.                                                        |
     * >------------------------------------------------------------------------<
     */
    default boolean signal(UUID player, String event, String target, int count, Pose at) {
        return at == null && signal(player, event, target, count);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the pending ordered action, or empty when no action remains for |
     * | this viewer.                                                           |
     * >------------------------------------------------------------------------<
     */
    default Optional<TaskStatus> task(UUID player) {
        return Optional.empty();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Submit a one-based option for a pending question.                      |
     * >------------------------------------------------------------------------<
     */
    boolean answer(UUID player, int option);

    /**
     * <------------------------------------------------------------------------>
     * | Save the active cursor without stopping playback.                      |
     * >------------------------------------------------------------------------<
     */
    boolean checkpointNow(UUID player);
}
