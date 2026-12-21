package ir.devwebs.helpgen.spigot.bridge;

import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.api.service.PlaybackService;
import ir.devwebs.helpgen.core.lesson.LessonGraph;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.event.TutorialPauseEvent;
import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | External callers use UUIDs and immutable snapshots. No mutable Session |
 * | escapes.                                                               |
 * >------------------------------------------------------------------------<
 */
public final class BukkitControls implements PlaybackService {
    private final HelpGen plugin;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize BukkitControls with plugin.                                 |
     * >------------------------------------------------------------------------<
     */
    public BukkitControls(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve the session on the player’s owning thread.                     |
     * >------------------------------------------------------------------------<
     */
    private Session get(UUID id) {
        return plugin.playback().sessions.get(id);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve state for bukkit controls from player.                         |
     * >------------------------------------------------------------------------<
     */
    @Override
    public Optional<PlaybackState> state(UUID player) {
        return Optional.ofNullable(get(player)).map(Session::snapshot);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve progress for bukkit controls from player, tutorial.            |
     * >------------------------------------------------------------------------<
     */
    @Override
    public PlayerProgress progress(UUID player, String tutorial) {
        Schema.require(plugin.playback().tutorials().contains(tutorial), "Unknown tutorial");
        ConfigurationSection data = plugin.data(player);
        Session active = get(player);
        String saved =
                tutorial.equals(data.getString("resume.id")) ? data.getString("resume.step") : null;
        String cursor = active != null && active.id.equals(tutorial) ? active.stageId() : saved;
        LessonGraph graph =
                new LessonGraph(
                        plugin.settings().getStringList("tutorials." + tutorial + ".order"));
        int runs = data.getInt("runs." + tutorial);
        return new PlayerProgress(
                runs,
                graph.percent(cursor, runs),
                data.getLong("finished." + tutorial),
                data.getInt("duration." + tutorial),
                data.getBoolean("claimed." + tutorial),
                saved,
                plugin.mail().pending(player));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check resume for bukkit controls using player.                         |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean resume(UUID player) {
        Session session = get(player);
        if (session != null) {
            if (!session.run.paused() || !new TutorialPauseEvent(session).allow()) return false;
            session.run.pause(false);
            return true;
        }
        Player p = Bukkit.getPlayer(player);
        return p != null
                && plugin.playback()
                        .launch(p, plugin.data(player).getString("resume.id", ""), false, true, "");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check pause for bukkit controls using player.                          |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean pause(UUID player) {
        Session session = get(player);
        if (session == null
                || session.run.paused()
                || !session.config.getBoolean("controls.pause")
                || !new TutorialPauseEvent(session).allow()) return false;
        session.run.pause(true);
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check speed for bukkit controls using player, multiplier.              |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean speed(UUID player, double multiplier) {
        Session session = get(player);
        if (session == null) return false;
        session.clock.setSpeed(multiplier);
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check signal for bukkit controls using player, event, target, count.   |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean signal(UUID player, String event, String target, int count) {
        return signal(player, event, target, count, null);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use the caller's observation point rather than the player's current    |
     * | position.                                                              |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean signal(UUID player, String event, String target, int count, Pose at) {
        Session session = get(player);
        if (session == null || count < 1) return false;
        return session.objectives.creditAt(event, target, count, at);
    }

    /**
     * <------------------------------------------------------------------------>
     * | An uninitialized, inactive or completed interaction sequence has no    |
     * | pending task.                                                          |
     * >------------------------------------------------------------------------<
     */
    @Override
    public Optional<TaskStatus> task(UUID player) {
        Session session = get(player);
        if (session == null || session.objectives.tasks == null) return Optional.empty();
        return session.objectives.tasks.status();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check answer for bukkit controls using player, option.                 |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean answer(UUID player, int option) {
        Session session = get(player);
        if (session == null) return false;
        try {
            session.objectives.answer(option);
            return true;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check checkpoint now for bukkit controls using player.                 |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean checkpointNow(UUID player) {
        Session session = get(player);
        if (session == null || session.preview || !session.config.getBoolean("resume"))
            return false;
        plugin.playback().checkpoint(player);
        return true;
    }
}
