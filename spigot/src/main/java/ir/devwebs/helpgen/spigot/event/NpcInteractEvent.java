package ir.devwebs.helpgen.spigot.event;

import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.event.HandlerList;

/**
 * <------------------------------------------------------------------------>
 * | Fired at the npc interact boundary.                                    |
 * >------------------------------------------------------------------------<
 */
public final class NpcInteractEvent extends TutorialEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize NpcInteractEvent with session.                              |
     * >------------------------------------------------------------------------<
     */
    public NpcInteractEvent(Session session) {
        super(session, ir.devwebs.helpgen.api.event.Milestone.NPC_INTERACT);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handlers for this npc interact event.                   |
     * >------------------------------------------------------------------------<
     */
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get handler list for this npc interact event.               |
     * >------------------------------------------------------------------------<
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
