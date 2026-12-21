package ir.devwebs.helpgen.spigot.event;

import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.event.HandlerList;

/**
 * <------------------------------------------------------------------------>
 * | Fired at the tutorial start boundary.                                  |
 * >------------------------------------------------------------------------<
 */
public final class TutorialStartEvent extends TutorialEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize TutorialStartEvent with session.                            |
     * >------------------------------------------------------------------------<
     */
    public TutorialStartEvent(Session session) {
        super(session, ir.devwebs.helpgen.api.event.Milestone.START);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handlers for this tutorial start event.                 |
     * >------------------------------------------------------------------------<
     */
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handler list for this tutorial start event.             |
     * >------------------------------------------------------------------------<
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
