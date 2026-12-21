package ir.devwebs.helpgen.spigot.event;

import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.event.HandlerList;

/**
 * <------------------------------------------------------------------------>
 * | Fired at the tutorial pause boundary.                                  |
 * >------------------------------------------------------------------------<
 */
public final class TutorialPauseEvent extends TutorialEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize TutorialPauseEvent with session.                            |
     * >------------------------------------------------------------------------<
     */
    public TutorialPauseEvent(Session session) {
        super(session, ir.devwebs.helpgen.api.event.Milestone.PAUSE);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handlers for this tutorial pause event.                 |
     * >------------------------------------------------------------------------<
     */
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handler list for this tutorial pause event.             |
     * >------------------------------------------------------------------------<
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
