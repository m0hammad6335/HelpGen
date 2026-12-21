package ir.devwebs.helpgen.spigot.event;

import ir.devwebs.helpgen.api.event.*;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.playback.Session;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.event.*;
import org.bukkit.event.player.PlayerEvent;

/**
 * <------------------------------------------------------------------------>
 * | Base event for per-player lesson milestones. Each subtype owns its     |
 * | handler list.                                                          |
 * >------------------------------------------------------------------------<
 */
public abstract class TutorialEvent extends PlayerEvent implements Cancellable {
    private final String tutorial;
    private final String stage;
    private boolean cancelled;
    private final Session session;
    private final Milestone type;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize TutorialEvent with session, type.                           |
     * >------------------------------------------------------------------------<
     */
    protected TutorialEvent(Session session, Milestone type) {
        super(session.player);
        this.session = session;
        this.type = type;
        tutorial = session.id;
        stage = session.stageId();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get tutorial for this tutorial event.                       |
     * >------------------------------------------------------------------------<
     */
    public String getTutorial() {
        return tutorial;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the get stage for this tutorial event.                          |
     * >------------------------------------------------------------------------<
     */
    public String getStage() {
        return stage;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the is cancelled for this tutorial event.                       |
     * >------------------------------------------------------------------------<
     */
    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Set cancelled using value in TutorialEvent.                            |
     * >------------------------------------------------------------------------<
     */
    public void setCancelled(boolean value) {
        cancelled = value;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Dispatch synchronously in the owning player's context.                 |
     * >------------------------------------------------------------------------<
     */
    public boolean allow() {
        org.bukkit.Bukkit.getPluginManager().callEvent(this);
        HelpGen plugin = HelpGen.getPlugin(HelpGen.class);
        try {
            return !cancelled
                    && plugin.playback()
                            .events
                            .dispatch(
                                    new TutorialSignal(
                                            type, player.getUniqueId(), session.snapshot()));
        } catch (RuntimeException error) {
            plugin.getLogger().warning(Lang.log("listener", error));
            return type == Milestone.STOP;
        }
    }
}
