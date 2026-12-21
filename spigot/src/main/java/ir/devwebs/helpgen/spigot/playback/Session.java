package ir.devwebs.helpgen.spigot.playback;

import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.api.platform.PlaybackPort;
import ir.devwebs.helpgen.core.Timeline;
import ir.devwebs.helpgen.core.playback.LessonRun;
import ir.devwebs.helpgen.core.playback.PlaybackClock;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.bridge.TutorialMapper;
import ir.devwebs.helpgen.spigot.camera.CameraManager;
import ir.devwebs.helpgen.spigot.camera.Locations;
import ir.devwebs.helpgen.spigot.camera.Route;
import ir.devwebs.helpgen.spigot.camera.SpectatorAnchor;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.engine.ActionManager;
import ir.devwebs.helpgen.spigot.event.StageCompleteEvent;
import ir.devwebs.helpgen.spigot.event.StageEnterEvent;
import ir.devwebs.helpgen.spigot.event.TutorialStartEvent;
import ir.devwebs.helpgen.spigot.npc.NpcManager;
import ir.devwebs.helpgen.spigot.objective.ObjectiveManager;
import ir.devwebs.helpgen.spigot.platform.TaskScheduler;
import ir.devwebs.helpgen.spigot.text.TextEffects;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;

import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Bind one portable lesson run to a Bukkit viewer, renderer and event    |
 * | stream.                                                                |
 * >------------------------------------------------------------------------<
 */
public final class Session implements PlaybackPort {
    public final Player player;
    public final String id;
    public final ConfigurationSection config;
    public final NpcManager visuals;
    public String mode;
    public final ActionManager actions;
    public final ObjectiveManager objectives;
    public final CameraManager camera;
    public Practice practice;
    public Route route;
    public Runnable cancelTimer;
    public final Set<String> paidStages = new HashSet<>();
    public boolean awaitingSkip;
    public boolean restoring;
    public final PlaybackClock clock;
    public final LessonRun run;
    private boolean captured;
    private boolean usedCamera;
    public final boolean preview;
    private final HelpGen plugin;
    private final Location origin;
    private final GameMode oldMode;
    private final boolean originalFlight, originalFlying;
    private final List<String> order;
    private final List<BossBar> hidden = new ArrayList<>();
    private final int runs;

    private Scoreboard board;
    private BossBar bar;
    public ConfigurationSection step;
    public Location destination;
    private Location locked;
    private final SpectatorAnchor anchor;
    private boolean npcConfirmed;
    private String displayed = "";
    private int followAge;
    private Location lastNpc;
    private Location guideFocus;

    /**
     * <------------------------------------------------------------------------>
     * | Keep the last guide position available for a following camera shot.    |
     * >------------------------------------------------------------------------<
     */
    public Location guideFocus() {
        Location current = visuals.position();
        return current != null ? current : guideFocus == null ? null : guideFocus.clone();
    }

    private String message = "";
    public boolean clicked;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Session with plugin, player, id, config, runs, preview.     |
     * >------------------------------------------------------------------------<
     */
    public Session(
            HelpGen plugin,
            Player player,
            String id,
            ConfigurationSection config,
            int runs,
            boolean preview) {
        this.plugin = plugin;
        this.player = player;
        this.id = id;
        this.config = config;
        this.preview = preview;
        this.runs = runs;
        mode = config.getString("mode");
        order = config.getStringList("order");
        anchor = new SpectatorAnchor(player);
        visuals = new NpcManager(plugin, player, config);
        origin = player.getLocation();
        locked = origin.clone();
        oldMode = player.getGameMode();
        originalFlight = player.getAllowFlight();
        originalFlying = player.isFlying();
        actions = new ActionManager(plugin, this);
        objectives = new ObjectiveManager(plugin, this);
        camera = new CameraManager(plugin, this);
        double speed =
                plugin.data(player.getUniqueId())
                        .getDouble("speed", config.getDouble("controls.speed", 1));
        int interval = Timeline.ticks(plugin.settings().getString("settings.autosave", "15s"));
        run = new LessonRun(TutorialMapper.read(config), this, speed, interval, preview);
        clock = run.clock();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Copy public playback values without exposing mutable player or world   |
     * | objects.                                                               |
     * >------------------------------------------------------------------------<
     */
    public PlaybackState snapshot() {
        return new PlaybackState(
                id,
                stageId(),
                Mode.parse(mode),
                run.age(),
                objectives.progress(),
                clock.speed(),
                run.paused(),
                preview);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Clamp the cursor for terminal event snapshots.                         |
     * >------------------------------------------------------------------------<
     */
    public String stageId() {
        return run.current().id();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Expose a one-based stage index for UI placeholders.                    |
     * >------------------------------------------------------------------------<
     */
    public int number() {
        return run.number();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Select movement constraints for the active hybrid stage.               |
     * >------------------------------------------------------------------------<
     */
    public boolean cameraLock() {
        return cameraOption("camera-lock", "camera.lock", mode.equals("spect"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve whether the current camera accepts manual rotation.            |
     * >------------------------------------------------------------------------<
     */
    private boolean allowLook() {
        return cameraOption("allow-look", "camera.allow-look", !mode.equals("spect"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Stage overrides win, then the native mode defaults when crossing into  |
     * | a different mode.                                                      |
     * >------------------------------------------------------------------------<
     */
    private boolean cameraOption(String field, String fallback, boolean standard) {
        String option = step == null ? "auto" : step.getString(field, "auto");
        if (!option.equals("auto")) return Boolean.parseBoolean(option);
        return mode.equals(config.getString("mode")) ? config.getBoolean(fallback) : standard;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Read the viewer's accessibility preference for this effect.            |
     * >------------------------------------------------------------------------<
     */
    public boolean reduced(String option) {
        return plugin.data(player.getUniqueId())
                .getBoolean(
                        "access." + option,
                        plugin.settings().getBoolean("accessibility." + option));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Journal player state before changing any visible game setting.         |
     * >------------------------------------------------------------------------<
     */
    public void begin() throws Exception {
        Schema.require(
                preview || actions.matches(config.getStringList("conditions")),
                "Requirements unmet");
        Schema.require(new TutorialStartEvent(this).allow(), "Start cancelled");
        if (!active()) return;
        if (config.getBoolean("practice")) player.closeInventory();
        plugin.recovery().capture(player, config.getBoolean("practice"));
        captured = true;
        if (config.getBoolean("practice")) {
            practice = new Practice();
            practice.begin(player, config.getStringList("practice-items"));
        }
        if (config.getBoolean("pack")
                && !plugin.settings().getString("settings.resource-pack", "").isEmpty()) {
            player.setResourcePack(plugin.settings().getString("settings.resource-pack"));
        }
        if (config.getBoolean("camera.hide-scoreboard")) {
            board = player.getScoreboard();
            player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
        }
        if (config.getBoolean("camera.hide-bossbars")) {
            Bukkit.getBossBars()
                    .forEachRemaining(
                            other -> {
                                if (other.getPlayers().contains(player)) {
                                    hidden.add(other);
                                    other.removePlayer(player);
                                }
                            });
        }
        if (config.getBoolean("display.bossbar")) {
            bar =
                    Bukkit.createBossBar(
                            "",
                            BarColor.valueOf(config.getString("display.color")),
                            BarStyle.valueOf(config.getString("display.style")));
        }
        if (!restoring) actions.run(config.getStringList("actions.start"));
        if (!active()) return;
        if (!restoring || !restoreCheckpoint()) {
            restoring = false;
            run.start();
        }
        plugin.metrics().mark(this, "start");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Move to a selected branch or complete the final stage exactly once.    |
     * >------------------------------------------------------------------------<
     */
    public void advance() throws Exception {
        run.advance(objectives.answer());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve a new stage, switch renderers, then prepare its route and      |
     * | objectives.                                                            |
     * >------------------------------------------------------------------------<
     */
    public void jump(String name) throws Exception {
        run.jump(name);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Switch world renderers after the engine has resolved the next stage.   |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void enter(Stage stage, Mode renderer) throws Exception {
        String name = stage.id();
        anchor.release();
        ConfigurationSection previous = step;
        step = config.getConfigurationSection("steps." + name);
        Schema.require(
                preview || actions.matches(step.getStringList("conditions")),
                "Stage requirements unmet");
        String next = renderer.key();
        if (!next.equals(mode)) {
            if (mode.equals("npc")) guideFocus = visuals.position();
            visuals.clear();
            lastNpc = null;
            if (mode.equals("spect") && usedCamera) {
                restoreMode();
                TaskScheduler.teleport(player, origin);
                locked = origin.clone();
            }
        }
        mode = next;
        if (mode.equals("spect")) {
            usedCamera = true;
            player.setGameMode(GameMode.SPECTATOR);
            Schema.require(player.getGameMode() == GameMode.SPECTATOR, "Spectator mode was denied");
        }
        String location = step.getString("loc", "here");
        if (mode.equals("npc") && location.equals("here"))
            location = config.getString("npc.spawn", "here");
        destination = Locations.read(location, origin);
        if (mode.equals("npc")
                && "here".equals(location)
                && Schema.keys(step, "frames").isEmpty()) {
            Location flat = origin.clone();
            flat.setPitch(0);
            destination =
                    flat.add(flat.getDirection().multiply(config.getDouble("view.distance", 2)));
        }
        route = new Route(config, step, origin, destination, lastNpc, previous, stage);
        clicked = awaitingSkip = npcConfirmed = false;
        displayed = "";
        followAge = 0;
        message = "";
        if (bar != null) bar.removeAll();
        visuals.show("", destination, run.age());
        camera.enter(step, destination);
        objectives.begin(step);
        if (!restoring) objectives.tasks.hint();
        if (!new StageEnterEvent(this).allow()) throw new IllegalStateException("Stage cancelled");
        if (!active()) return;
        move(route.start);
        if (mode.equals("npc"))
            visuals.show(format(config.getString("npc.label", "")), destination, run.age());
        if (!restoring) actions.run(step.getStringList("actions.enter"));
        if (!active()) return;
        if (!step.getString("extension", "").isEmpty())
            plugin.playback().extensions.run(this, "mode", step.getString("extension"));
        if (active() && !preview && !restoring && !step.getString("server", "").isEmpty())
            plugin.network().transfer(this, step.getString("server"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Event callbacks may stop or replace a run synchronously.               |
     * >------------------------------------------------------------------------<
     */
    private boolean active() {
        return plugin.playback().sessions.get(player.getUniqueId()) == this;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restore flight independently of the defaults imposed by a game mode    |
     * | switch.                                                                |
     * >------------------------------------------------------------------------<
     */
    private void restoreMode() {
        player.setGameMode(oldMode);
        player.setAllowFlight(originalFlight);
        if (originalFlight) player.setFlying(originalFlying);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply physical movement for guide and camera modes only.               |
     * >------------------------------------------------------------------------<
     */
    private void move(Location target) throws Exception {
        if (mode.equals("spect")) {
            anchor.release();
            locked = camera.pose(target, route.moving());
            if (allowLook()) {
                locked.setYaw(player.getLocation().getYaw());
                locked.setPitch(player.getLocation().getPitch());
            }
            if (!TaskScheduler.teleport(player, locked))
                throw new IllegalStateException("Camera teleport was denied");
            if (cameraLock()
                    && !allowLook()
                    && config.getBoolean("camera.strict-lock", true)
                    && !route.moving()
                    && !camera.dynamic()) anchor.attach(locked);
        } else if (mode.equals("npc")) {
            visuals.move(target);
            lastNpc = target;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Prevent manual movement without cancelling the plugin's own teleports. |
     * >------------------------------------------------------------------------<
     */
    public Location constrain(Location requested) {
        Location result = cameraLock() ? locked.clone() : requested.clone();
        Location look = allowLook() ? requested : locked;
        result.setYaw(look.getYaw());
        result.setPitch(look.getPitch());
        return result;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Persist the exact playback cursor and objective progress for a         |
     * | reconnect.                                                             |
     * >------------------------------------------------------------------------<
     */
    public void checkpoint(ConfigurationSection data) {
        data.set("resume.id", id);
        data.set("resume.step", stageId());
        data.set("resume.segment", route.track.index());
        data.set("resume.tick", route.track.tick());
        data.set("resume.caption", run.caption());
        data.set("resume.elapsed", run.elapsed());
        objectives.tasks.save(data);
        data.set("resume.progress", objectives.progress());
        data.set("resume.clock", objectives.clock());
        data.set("resume.answer", objectives.answer());
        data.set("resume.age", run.age());
        data.set("resume.paid-stages", new ArrayList<>(paidStages));
        if (lastNpc != null) data.set("resume.npc", Locations.pack(lastNpc));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Rebuild the previous route and resume from a saved segment and         |
     * | caption.                                                               |
     * >------------------------------------------------------------------------<
     */
    private boolean restoreCheckpoint() throws Exception {
        ConfigurationSection data =
                plugin.data(player.getUniqueId()).getConfigurationSection("resume");
        if (data == null
                || !id.equals(data.getString("id"))
                || !order.contains(data.getString("step"))) return false;
        run.restore(
                data.getString("step"),
                data.getInt("age"),
                data.getInt("caption"),
                data.getInt("elapsed"));
        paidStages.addAll(data.getStringList("paid-stages"));
        if (mode.equals("npc") && data.contains("npc") && number() > 1) {
            ConfigurationSection previous =
                    config.getConfigurationSection("steps." + order.get(number() - 2));
            String previousPose = previous.getString("loc", "here");
            Location from =
                    Locations.read(
                            previousPose.equals("here")
                                    ? config.getString("npc.spawn", "here")
                                    : previousPose,
                            origin);
            route = new Route(config, step, origin, destination, from, previous, run.current());
        }
        if (mode.equals("npc") && data.contains("npc")) {
            move(Locations.read(data.getString("npc"), origin));
        }
        route.track.restore(data.getInt("segment"), data.getInt("tick"));
        objectives.restore(data);
        objectives.tasks.hint();
        if (!route.moving() && !(mode.equals("npc") && data.contains("npc"))) move(destination);
        restoring = false;
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Drive the shared engine from the viewer's scheduler.                   |
     * >------------------------------------------------------------------------<
     */
    public void tick() throws Exception {
        anchor.maintain();
        run.tick();
        if (active()
                && !run.complete()
                && mode.equals("view")
                && !displayed.isEmpty()
                && ++followAge >= config.getInt("view.follow-ticks", 1)) {
            followAge = 0;
            visuals.show(displayed, destination, run.age());
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Scrub the current preview on the same timeline as live playback.       |
     * >------------------------------------------------------------------------<
     */
    public void seek(int ticks) throws Exception {
        run.seek(ticks);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Persist the engine cursor with the player’s route and objective state. |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void save() {
        plugin.playback().checkpoint(player.getUniqueId());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Update the pointer every ten logical ticks when effects are enabled.   |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void pulse(int age) {
        if (age % plugin.settings().getInt("playback.pointer-ticks", 10) == 0
                && !reduced("effects")) visuals.pointer(step, destination);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply one motion sample or wait for the viewer to catch up.            |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean travel() throws Exception {
        if (mode.equals("npc") && visuals.waitForPlayer(lastNpc)) return true;
        if (route.moving()) {
            move(route.advance(actions));
            if (mode.equals("npc"))
                visuals.show(format(config.getString("npc.label", "")), destination, run.age());
            return true;
        }
        if (mode.equals("spect") && camera.dynamic()) move(destination);
        return false;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve the stage override before the default NPC dialogue gate.       |
     * >------------------------------------------------------------------------<
     */
    private boolean requireNpc() {
        if (!"npc".equals(mode)) return false;
        String override = step.getString("npc-click", "auto");
        return override.equals("auto")
                ? config.getBoolean("npc.require-click")
                : Boolean.parseBoolean(override);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Accept owner interaction only after movement ends and playback         |
     * | resumes.                                                               |
     * >------------------------------------------------------------------------<
     */
    public boolean confirmGuide() {
        if (!"npc".equals(mode) || route.moving() || run.paused()) return false;
        clicked = true;
        npcConfirmed = true;
        return requireNpc() || step.getBoolean("wait-click");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep an NPC caption visible until the owner acknowledges it.           |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean captionConfirmed() {
        return !requireNpc() || npcConfirmed;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use one sample tick per server tick during recorded guide motion.      |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean recordedMotion() {
        return "npc".equals(mode)
                && step.getBoolean("recorded")
                && config.getBoolean("npc.recorded-speed", true)
                && route.moving();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Explicit skip must not bypass mandatory tasks, quizzes or guide        |
     * | interactions.                                                          |
     * >------------------------------------------------------------------------<
     */
    public boolean canSkip() {
        return preview
                || (step.getStringList("tasks").isEmpty()
                        && step.getString("objective", "").isEmpty()
                        && step.getString("question", "").isEmpty()
                        && !step.getBoolean("wait-click")
                        && !requireNpc()
                        && step.getDouble("wait-radius") == 0);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Gate stage completion on distance, interaction and the current         |
     * | objective.                                                             |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean ready() throws Exception {
        double radius = step.getDouble("wait-radius");
        boolean near =
                radius <= 0
                        || (player.getWorld() == destination.getWorld()
                                && player.getLocation().distanceSquared(destination)
                                        <= radius * radius);
        return near
                && captionConfirmed()
                && (!step.getBoolean("wait-click") || clicked)
                && objectives.ready();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Publish completion and apply stage actions before resolving a branch.  |
     * >------------------------------------------------------------------------<
     */
    @Override
    public int leave() throws Exception {
        if (!new StageCompleteEvent(this).allow()) {
            plugin.playback().stop(player.getUniqueId());
            return 0;
        }
        if (!active()) return 0;
        actions.run(step.getStringList("actions.finish"));
        if (!preview
                && plugin.playback().sessions.get(player.getUniqueId()) == this
                && !step.getString("reward-pool", "").isEmpty()) plugin.mail().stage(this);
        return objectives.answer();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Expand session variables with the current stage and run count.         |
     * >------------------------------------------------------------------------<
     */
    public String format(String value) {
        return plugin.words()
                .format(
                        player,
                        value,
                        id,
                        mode,
                        number(),
                        order.size(),
                        run.complete() ? runs + 1 : runs);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Refresh animated labels while emitting titles, chat and sound just     |
     * | once.                                                                  |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void render(Caption line, boolean first, int elapsed, int duration) throws Exception {
        int age = run.age();
        if (first) npcConfirmed = false;
        if (first)
            message =
                    line.localize(
                            plugin.data(player.getUniqueId())
                                    .getString("language", player.getLocale()));
        if (bar != null) bar.setProgress(Math.max(0, 1 - elapsed / (double) Math.max(duration, 1)));
        if (!first
                && !displayed.isEmpty()
                && age % plugin.settings().getInt("settings.refresh-ticks", 5) != 0) return;
        visuals.facePlayer();
        String text = format(message);
        String speaker = step.getString("npc-speaker", "");
        if (mode.equals("npc")) {
            switch (config.getString("npc.personality", "friendly")) {
                case "mysterious":
                    text = "§5… " + text + " …";
                    break;
                case "serious":
                    text = "§7» " + text;
                    break;
                case "funny":
                    text = "§e☺ " + text;
                    break;
                case "military":
                    text = "§6⚔ " + text.toUpperCase(Locale.ROOT);
                    break;
                default:
                    break;
            }
        }
        if (!speaker.isEmpty()) text = speaker + " » " + text;
        if (!reduced("effects"))
            text = TextEffects.animate(text, config.getString("view.animation"), elapsed);
        String flat = text.replace('\n', ' ');
        displayed = text;
        if (mode.equals("npc") && !config.getString("npc.label", "").isEmpty())
            displayed = format(config.getString("npc.label")) + "\n" + text;
        if (!mode.equals("view") || first) {
            visuals.show(displayed, destination, age);
            followAge = -1;
        }
        if (bar != null) {
            bar.setTitle(flat);
            if (first) bar.addPlayer(player);
        }
        if (config.getBoolean("display.actionbar")) {
            player.spigot()
                    .sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(flat));
        }
        if (first) {
            if (config.getBoolean("display.title")) {
                player.sendTitle(
                        flat,
                        format(config.getString("display.subtitle", "")),
                        plugin.settings().getInt("playback.title-fade-in"),
                        duration,
                        plugin.settings().getInt("playback.title-fade-out"));
            }
            if (config.getBoolean("display.chat")) player.sendMessage(text);
            String sound = config.getString("display.sound", "");
            if (!sound.isEmpty() && !reduced("sound"))
                player.playSound(
                        player.getLocation(),
                        sound,
                        (float) plugin.settings().getDouble("playback.volume", 1),
                        (float) plugin.settings().getDouble("playback.pitch", 1));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Run cleanup on every exit path including disconnect, timeout and       |
     * | plugin disable.                                                        |
     * >------------------------------------------------------------------------<
     */
    public void close() throws Exception {
        run.stop();
        if (cancelTimer != null) cancelTimer.run();
        if (!captured) return;
        anchor.release();
        camera.reset();
        if (bar != null) bar.removeAll();
        visuals.clear();
        if (config.getBoolean("display.title")) player.resetTitle();
        if (board != null) player.setScoreboard(board);
        for (BossBar previous : hidden) previous.addPlayer(player);
        if (mode.equals("spect")) {
            if (player.getGameMode() == GameMode.SPECTATOR && player.getSpectatorTarget() != null) {
                player.setSpectatorTarget(null);
            }
            restoreMode();
        }
        if (practice != null) {
            player.setItemOnCursor(null);
            player.closeInventory();
            practice.reset();
            plugin.recovery().restore(player);
        } else {
            if (config.getBoolean("camera.return") && !player.isDead())
                Schema.require(
                        TaskScheduler.teleport(player, origin), "Return teleport was denied");
            plugin.recovery().clear(player);
        }
    }
}
