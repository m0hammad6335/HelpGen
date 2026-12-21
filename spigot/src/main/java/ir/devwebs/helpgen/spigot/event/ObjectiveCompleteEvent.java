package ir.devwebs.helpgen.spigot.event;

import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.event.HandlerList;

/**
 * <------------------------------------------------------------------------>
 * | Fired at the objective complete boundary.                              |
 * >------------------------------------------------------------------------<
 */
public final class ObjectiveCompleteEvent extends TutorialEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize ObjectiveCompleteEvent with session.                        |
     * >------------------------------------------------------------------------<
     */
    public ObjectiveCompleteEvent(Session session) {
        super(session, ir.devwebs.helpgen.api.event.Milestone.OBJECTIVE);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handlers for this objective complete event.             |
     * >------------------------------------------------------------------------<
     */
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handler list for this objective complete event.         |
     * >------------------------------------------------------------------------<
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
