package ir.devwebs.helpgen.spigot.playback;

import ir.devwebs.helpgen.api.HelpGenApi;
import ir.devwebs.helpgen.api.event.*;
import ir.devwebs.helpgen.api.service.*;
import ir.devwebs.helpgen.core.Timeline;
import ir.devwebs.helpgen.core.event.SignalBus;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.bridge.BukkitCatalog;
import ir.devwebs.helpgen.spigot.bridge.BukkitControls;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.engine.Extensions;
import ir.devwebs.helpgen.spigot.event.TutorialCompleteEvent;
import ir.devwebs.helpgen.spigot.event.TutorialPauseEvent;
import ir.devwebs.helpgen.spigot.event.TutorialStopEvent;
import ir.devwebs.helpgen.spigot.menu.PlayerMenus;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;

import java.util.*;
import java.util.logging.Level;

/**
 * <------------------------------------------------------------------------>
 * | Owns session lifetimes and protects the completion boundary from       |
 * | re-entrant commands.                                                   |
 * >------------------------------------------------------------------------<
 */
public final class SessionManager implements HelpGenApi {
    private final HelpGen plugin;
    public final Map<UUID, Session> sessions = new java.util.concurrent.ConcurrentHashMap<>();
    private final List<CompletionListener> listeners =
            new java.util.concurrent.CopyOnWriteArrayList<>();

    private final Set<UUID> closing = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final TutorialService catalog;
    private final PlaybackService controls;
    public final SignalBus events = new SignalBus();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize SessionManager with plugin.                                 |
     * >------------------------------------------------------------------------<
     */
    public SessionManager(HelpGen plugin) {
        this.plugin = plugin;
        catalog = new BukkitCatalog(plugin);
        controls = new BukkitControls(plugin);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the catalog for this session manager.                           |
     * >------------------------------------------------------------------------<
     */
    @Override
    public TutorialService catalog() {
        return catalog;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the playback for this session manager.                          |
     * >------------------------------------------------------------------------<
     */
    @Override
    public PlaybackService playback() {
        return controls;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve listen for session manager from type, listener.                |
     * >------------------------------------------------------------------------<
     */
    @Override
    public AutoCloseable listen(
            Milestone type, java.util.function.Predicate<TutorialSignal> listener) {
        return events.listen(type, listener);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve tutorials for session manager.                                 |
     * >------------------------------------------------------------------------<
     */
    @Override
    public Set<String> tutorials() {
        return Collections.unmodifiableSet(
                new LinkedHashSet<>(Schema.keys(plugin.settings(), "tutorials")));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve active for session manager from id.                            |
     * >------------------------------------------------------------------------<
     */
    @Override
    public Optional<String> active(UUID id) {
        return Optional.ofNullable(sessions.get(id)).map(session -> session.id);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve completions for session manager from id, tutorial.             |
     * >------------------------------------------------------------------------<
     */
    @Override
    public int completions(UUID id, String tutorial) {
        return plugin.data(id).getInt("runs." + tutorial);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve on complete for session manager from listener.                 |
     * >------------------------------------------------------------------------<
     */
    @Override
    public AutoCloseable onComplete(CompletionListener listener) {
        listeners.add(Objects.requireNonNull(listener));
        return () -> listeners.remove(listener);
    }

    public final Extensions extensions = new Extensions();

    /**
     * <------------------------------------------------------------------------>
     * | Resolve register for session manager from kind, key, extension.        |
     * >------------------------------------------------------------------------<
     */
    @Override
    public AutoCloseable register(String kind, String key, Extension extension) {
        return extensions.register(kind, key, extension);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Persist only a live player's cursor. Previews never change learning    |
     * | history.                                                               |
     * >------------------------------------------------------------------------<
     */
    public void checkpoint(UUID id) {
        Session session = sessions.get(id);
        if (session == null
                || session.preview
                || session.route == null
                || !session.config.getBoolean("resume")) return;
        try {
            plugin.save(id, session::checkpoint);
        } catch (Exception failure) {
            error(session.player, failure);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Offer a stored checkpoint if its lesson still supports resuming.       |
     * >------------------------------------------------------------------------<
     */
    public boolean offerResume(Player player) {
        String id = plugin.data(player.getUniqueId()).getString("resume.id", "");
        ConfigurationSection lesson = plugin.settings().getConfigurationSection("tutorials." + id);
        if (!tutorials().contains(id)
                || lesson == null
                || !lesson.getBoolean("resume")
                || !lesson.getBoolean("enabled")
                || lesson.getBoolean("draft")
                || !plugin.settings().getBoolean("settings.enabled")
                || !allowed(player, lesson)) return false;
        plugin.tasks()
                .later(
                        player,
                        () -> {
                            if (player.isOnline() && !sessions.containsKey(player.getUniqueId()))
                                PlayerMenus.resume(plugin, player, id);
                        },
                        plugin.settings().getInt("playback.resume-delay", 12));
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Evaluate permission, prerequisite and cooldown before changing player  |
     * | state.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public boolean allowed(Player player, ConfigurationSection t) {
        String permission = t.getString("permission", "");
        String requires = t.getString("requires", "");
        long last = plugin.data(player.getUniqueId()).getLong("finished." + t.getName());
        return player.hasPermission("helpgen.use")
                && (permission.isEmpty() || player.hasPermission(permission))
                && (requires.isEmpty() || completions(player.getUniqueId(), requires) > 0)
                && System.currentTimeMillis() - last
                        >= Timeline.ticks(t.getString("cooldown", "0s")) * 50L;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check start for session manager using id, tutorial.                    |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean start(UUID id, String tutorial) {
        Player player = Bukkit.getPlayer(id);
        return player != null && begin(player, tutorial, false);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Start a fresh run or a reward-free operator preview.                   |
     * >------------------------------------------------------------------------<
     */
    public boolean begin(Player p, String name, boolean preview) {
        return launch(p, name, preview, false, "");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reserve the player's session before invoking callbacks and roll it     |
     * | back on failure.                                                       |
     * >------------------------------------------------------------------------<
     */
    public boolean launch(Player p, String name, boolean preview, boolean resume, String stage) {
        UUID id = p.getUniqueId();
        if (sessions.containsKey(id) || closing.contains(id)) {
            plugin.tell(p, "busy");
            return false;
        }
        ConfigurationSection t = plugin.settings().getConfigurationSection("tutorials." + name);
        if (!tutorials().contains(name)
                || t == null
                || t.getStringList("order").isEmpty()
                || (!preview
                        && (!plugin.settings().getBoolean("settings.enabled")
                                || !t.getBoolean("enabled")
                                || t.getBoolean("draft")))) {
            plugin.tell(p, "unavailable");
            return false;
        }
        Session session = null;
        try {
            if (!preview && !allowed(p, t)) {
                plugin.tell(p, "locked");
                return false;
            }
            session = new Session(plugin, p, name, t, completions(id, name), preview);
            if (sessions.putIfAbsent(id, session) != null) return false;
            session.restoring =
                    resume
                            && (t.getBoolean("resume")
                                    || plugin.settings().getBoolean("settings.network"));
            session.begin();
            if (!stage.isEmpty() && !stage.equals(session.stageId())) session.jump(stage);
            if (sessions.get(id) != session) return false;
            Session owner = session;
            session.cancelTimer = plugin.tasks().timer(p, () -> tick(owner), 1);
            return true;
        } catch (Exception failure) {
            if (session != null && sessions.get(id) == session) stop(id);
            error(p, failure);
            return false;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check stop for session manager using id.                               |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean stop(UUID id) {
        Session previous = sessions.remove(id);
        if (previous == null) return false;
        closing.add(id);
        try {
            previous.run.stop();
            if (!previous.run.complete() && previous.route != null) {
                new TutorialStopEvent(previous).allow();
                plugin.metrics().mark(previous, "exit." + previous.stageId());
                previous.actions.run(previous.config.getStringList("actions.stop"));
            }
        } catch (Exception failure) {
            error(previous.player, failure);
        } finally {
            try {
                previous.close();
            } catch (Exception failure) {
                plugin.getLogger().log(Level.SEVERE, Lang.log("restore", id), failure);
            } finally {
                closing.remove(id);
            }
        }
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Save active cursors and restore players before changing the underlying |
     * | store.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public void stopAll() {
        for (UUID id : new ArrayList<>(sessions.keySet())) {
            checkpoint(id);
            stop(id);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restart a preview at the same stage after an editor mutation.          |
     * >------------------------------------------------------------------------<
     */
    public void refresh(Session session) {
        if (!session.preview || sessions.get(session.player.getUniqueId()) != session) return;
        String stage = session.stageId();
        stop(session.player.getUniqueId());
        if (tutorials().contains(session.id)) {
            List<String> stages =
                    plugin.settings().getStringList("tutorials." + session.id + ".order");
            launch(session.player, session.id, true, false, stages.contains(stage) ? stage : "");
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply publication changes immediately and refresh live previews.       |
     * >------------------------------------------------------------------------<
     */
    public void stopDisabled() {
        for (Session session : new ArrayList<>(sessions.values())) {
            if (session.preview) {
                plugin.tasks().later(session.player, () -> refresh(session), 1);
                continue;
            }
            if (!plugin.settings().getBoolean("settings.enabled")
                    || !plugin.settings().getBoolean("tutorials." + session.id + ".enabled")) {
                stop(session.player.getUniqueId());
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Dispatch session controls with skip confirmation and optional          |
     * | automatic playback.                                                    |
     * >------------------------------------------------------------------------<
     */
    public void control(Player p, String action) throws Exception {
        UUID id = p.getUniqueId();
        Session session = sessions.get(id);
        if (action.equals("toggle")) {
            boolean off = !plugin.data(id).getBoolean("opt-out");
            plugin.save(id, record -> record.set("opt-out", off));
            Lang.send(p, "chat.auto", !off);
            return;
        }
        if (action.equals("resume") && session == null) {
            launch(p, plugin.data(id).getString("resume.id", ""), false, true, "");
            return;
        }
        Schema.require(session != null, "No active tutorial");
        switch (action) {
            case "stop":
                stop(id);
                if (!session.preview) plugin.save(id, data -> data.set("resume", null));
                plugin.tell(p, "stopped");
                break;
            case "pause":
            case "resume":
                Schema.require(session.config.getBoolean("controls.pause"), "Pause disabled");
                if (new TutorialPauseEvent(session).allow())
                    session.run.pause(action.equals("pause"));
                break;
            case "confirm":
            case "next":
                Schema.require(session.canSkip(), "Complete the stage requirements first");
                if (action.equals("confirm"))
                    Schema.require(session.awaitingSkip, "No skip pending");
                Schema.require(
                        session.config.getBoolean("controls.skip") || session.preview,
                        "Skipping disabled");
                if (action.equals("next")
                        && session.config.getBoolean("controls.confirm-skip")
                        && !session.preview) {
                    session.awaitingSkip = true;
                    PlayerMenus.skip(plugin, session);
                    return;
                }
                plugin.metrics().mark(session, "skip");
                try {
                    session.advance();
                } catch (Exception failure) {
                    stop(id);
                    throw failure;
                }
                break;
            case "back":
            case "previous":
            case "intro":
                List<String> stages = session.config.getStringList("order");
                int index = action.equals("intro") ? 0 : Math.max(0, session.number() - 2);
                session.jump(stages.get(index));
                break;
            case "restart":
                stop(id);
                begin(p, session.id, session.preview);
                break;
            default:
                throw new IllegalArgumentException("Unknown action");
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Treat players without a running session as unpaused.                   |
     * >------------------------------------------------------------------------<
     */
    public boolean paused(Player p) {
        Session session = sessions.get(p.getUniqueId());
        return session != null && session.run.paused();
    }

    /**
     * <------------------------------------------------------------------------>
     * | One timer per active session. Idle servers have no playback loop.      |
     * >------------------------------------------------------------------------<
     */
    private void tick(Session session) {
        UUID id = session.player.getUniqueId();
        if (sessions.get(id) != session) return;
        long start = System.nanoTime();
        try {
            session.tick();
            if (session.run.complete()
                    && sessions.get(id) == session
                    && stop(id)
                    && !session.preview
                    && new TutorialCompleteEvent(session).allow()) {
                finish(session);
            }
        } catch (Exception failure) {
            if (sessions.get(id) == session) stop(id);
            error(session.player, failure);
        } finally {
            plugin.metrics().tick(System.nanoTime() - start);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Store the reward reservation and completion together, then deliver     |
     * | after commit.                                                          |
     * >------------------------------------------------------------------------<
     */
    private void finish(Session session) throws Exception {
        Player p = session.player;
        UUID id = p.getUniqueId();
        String key = session.id;
        int runs = completions(id, key) + 1;
        boolean reward = plugin.mail().eligible(session);
        plugin.records()
                .update(
                        id,
                        record -> {
                            ir.devwebs.helpgen.core.progress.Completion.changes(
                                            key,
                                            runs,
                                            session.run.age(),
                                            System.currentTimeMillis(),
                                            reward,
                                            record.getStringList("history." + key))
                                    .forEach(record::set);
                        },
                        () -> {
                            plugin.metrics().mark(session, "complete");
                            if (p.isOnline()) {
                                p.sendMessage(
                                        session.format(
                                                Lang.config(
                                                        plugin.settings(),
                                                        "settings.finish",
                                                        "gameplay.finish")));
                                try {
                                    if (reward) plugin.mail().deliver(session);
                                    session.actions.run(
                                            session.config.getStringList("actions.complete"));
                                } catch (Exception failure) {
                                    error(p, failure);
                                }
                            }
                            for (CompletionListener listener : new ArrayList<>(listeners)) {
                                try {
                                    listener.completed(id, key, runs);
                                } catch (RuntimeException error) {
                                    plugin.getLogger()
                                            .log(Level.WARNING, Lang.log("complete"), error);
                                }
                            }
                        });
    }

    /**
     * <------------------------------------------------------------------------>
     * | Record the exception with player context for server operators.         |
     * >------------------------------------------------------------------------<
     */
    private void error(Player p, Exception failure) {
        Lang.error(p, failure);
        plugin.getLogger().log(Level.WARNING, Lang.log("tutorial", p.getName()), failure);
    }
}
