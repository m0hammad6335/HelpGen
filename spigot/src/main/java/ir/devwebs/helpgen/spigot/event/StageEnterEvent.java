package ir.devwebs.helpgen.spigot.event;

import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.event.HandlerList;

/**
 * <------------------------------------------------------------------------>
 * | Fired at the stage enter boundary.                                     |
 * >------------------------------------------------------------------------<
 */
public final class StageEnterEvent extends TutorialEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize StageEnterEvent with session.                               |
     * >------------------------------------------------------------------------<
     */
    public StageEnterEvent(Session session) {
        super(session, ir.devwebs.helpgen.api.event.Milestone.ENTER);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handlers for this stage enter event.                    |
     * >------------------------------------------------------------------------<
     */
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handler list for this stage enter event.                |
     * >------------------------------------------------------------------------<
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
