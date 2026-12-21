package ir.devwebs.helpgen.spigot.event;

import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.event.HandlerList;

/**
 * <------------------------------------------------------------------------>
 * | Fired at the stage complete boundary.                                  |
 * >------------------------------------------------------------------------<
 */
public final class StageCompleteEvent extends TutorialEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize StageCompleteEvent with session.                            |
     * >------------------------------------------------------------------------<
     */
    public StageCompleteEvent(Session session) {
        super(session, ir.devwebs.helpgen.api.event.Milestone.STAGE_COMPLETE);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handlers for this stage complete event.                 |
     * >------------------------------------------------------------------------<
     */
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handler list for this stage complete event.             |
     * >------------------------------------------------------------------------<
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
