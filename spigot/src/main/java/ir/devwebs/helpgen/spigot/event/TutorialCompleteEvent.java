package ir.devwebs.helpgen.spigot.event;

import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.event.HandlerList;

/**
 * <------------------------------------------------------------------------>
 * | Fired at the tutorial complete boundary.                               |
 * >------------------------------------------------------------------------<
 */
public final class TutorialCompleteEvent extends TutorialEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize TutorialCompleteEvent with session.                         |
     * >------------------------------------------------------------------------<
     */
    public TutorialCompleteEvent(Session session) {
        super(session, ir.devwebs.helpgen.api.event.Milestone.FINISH);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handlers for this tutorial complete event.              |
     * >------------------------------------------------------------------------<
     */
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handler list for this tutorial complete event.          |
     * >------------------------------------------------------------------------<
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
