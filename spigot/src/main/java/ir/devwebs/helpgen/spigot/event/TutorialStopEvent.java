package ir.devwebs.helpgen.spigot.event;

import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.event.HandlerList;

/**
 * <------------------------------------------------------------------------>
 * | Fired at the tutorial stop boundary.                                   |
 * >------------------------------------------------------------------------<
 */
public final class TutorialStopEvent extends TutorialEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize TutorialStopEvent with session.                             |
     * >------------------------------------------------------------------------<
     */
    public TutorialStopEvent(Session session) {
        super(session, ir.devwebs.helpgen.api.event.Milestone.STOP);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handlers for this tutorial stop event.                  |
     * >------------------------------------------------------------------------<
     */
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handler list for this tutorial stop event.              |
     * >------------------------------------------------------------------------<
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
