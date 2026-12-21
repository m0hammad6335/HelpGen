package ir.devwebs.helpgen.spigot.objective;

import ir.devwebs.helpgen.api.model.Pose;
import ir.devwebs.helpgen.core.Timeline;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.camera.Locations;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.event.ObjectiveCompleteEvent;
import ir.devwebs.helpgen.spigot.menu.PlayerMenus;
import ir.devwebs.helpgen.spigot.playback.Session;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Per-stage counters, quiz responses, deadlines and branching decisions. |
 * >------------------------------------------------------------------------<
 */
public final class ObjectiveManager {
    private final HelpGen plugin;
    private final Session session;
    private final Player player;
    private ConfigurationSection step;
    private ir.devwebs.helpgen.core.objective.ObjectiveRule rule;
    private String kind = "";
    private String target = "";
    private int deadline;
    private ir.devwebs.helpgen.core.objective.ObjectiveState state;
    private boolean passed;
    public TaskManager tasks;

    /**
     * <------------------------------------------------------------------------>
     * | Resolve progress for objective manager.                                |
     * >------------------------------------------------------------------------<
     */
    public int progress() {
        return state == null ? 0 : state.progress();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Accept one numbered response for the active question.                  |
     * >------------------------------------------------------------------------<
     */
    public int answer() {
        return state == null ? 0 : state.answer();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve clock for objective manager.                                   |
     * >------------------------------------------------------------------------<
     */
    public int clock() {
        return state.elapsed();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restore interrupted challenge counters without duplicating a submitted |
     * | answer.                                                                |
     * >------------------------------------------------------------------------<
     */
    public void restore(ConfigurationSection data) {
        tasks.restore(data);
        state.restore(data.getInt("progress"), data.getInt("clock"), data.getInt("answer"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Forward validated party events without recursively broadcasting them.  |
     * >------------------------------------------------------------------------<
     */
    public void share(int amount) {
        if (!session.run.paused() && state != null) state.credit(amount);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize ObjectiveManager with plugin, session.                      |
     * >------------------------------------------------------------------------<
     */
    public ObjectiveManager(HelpGen plugin, Session session) {
        this.plugin = plugin;
        this.session = session;
        player = session.player;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reset counters every time a stage is entered, including retries.       |
     * >------------------------------------------------------------------------<
     */
    public void begin(ConfigurationSection next) {
        step = next;
        tasks = new TaskManager(plugin, session, step);
        rule =
                new ir.devwebs.helpgen.core.objective.ObjectiveRule(
                        next.getString("objective", ""), next.getInt("amount", 1));
        kind = rule.kind();
        target = rule.target();
        deadline = Timeline.ticks(step.getString("deadline", "0s"));
        state =
                new ir.devwebs.helpgen.core.objective.ObjectiveState(
                        rule,
                        step.getStringList("answers").size(),
                        step.getInt("correct"),
                        deadline);
        passed = false;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Count only matching gameplay events and share eligible progress with   |
     * | the party.                                                             |
     * >------------------------------------------------------------------------<
     */
    public boolean credit(String event, String value, int amount) {
        return credit(event, value, amount, null);
    }

    /**
     * <------------------------------------------------------------------------>
     * | The legacy objective matches a command label while ordered tasks       |
     * | receive the whole line.                                                |
     * >------------------------------------------------------------------------<
     */
    public boolean credit(String event, String value, int amount, Location where) {
        return creditAt(
                event,
                value,
                amount,
                where == null || where.getWorld() == null ? null : Locations.pose(where));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Share one matching path between native listeners and                   |
     * | platform-independent service calls.                                    |
     * >------------------------------------------------------------------------<
     */
    public boolean creditAt(String event, String value, int amount, Pose where) {
        if (session.run.paused() || state == null || amount < 1 || event == null || value == null)
            return false;
        boolean accepted = tasks.observeAt(event, value, amount, where);
        String legacy =
                event.equals("command") ? value.replaceFirst("^/", "").split(" ")[0] : value;
        if (!state.observe(event, legacy, amount)) return accepted;
        plugin.parties().credit(session, amount);
        player.sendMessage(
                session.format(
                        Lang.config(
                                        plugin.settings(),
                                        "messages.tasks.progress",
                                        "gameplay.progress")
                                .replace("{kind}", kind)
                                .replace("{count}", String.valueOf(progress()))
                                .replace("{required}", String.valueOf(step.getInt("amount")))));
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Accept one numbered response for the active question.                  |
     * >------------------------------------------------------------------------<
     */
    public void answer(int number) {
        Schema.require(state != null && !session.run.paused(), "No active question");
        state.answer(number);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Count time only while the lesson is waiting for the player's response. |
     * >------------------------------------------------------------------------<
     */
    public boolean ready() throws Exception {
        if (passed) return true;
        boolean finished = tasks.ready();
        if (finished && state.prompt()) {
            PlayerMenus.question(plugin, session, step);
        }
        if (state.failed()) {
            if (state.waiting() || state.answer() > 0) player.closeInventory();
            plugin.metrics().mark(session, "fail");
            session.actions.run(step.getStringList("actions.fail"));
            String failure = step.getString("failure", "retry");
            player.sendMessage(
                    session.format(
                            Lang.config(
                                            plugin.settings(),
                                            "messages.tasks.failed",
                                            "gameplay.failed")
                                    .replace("{failure}", failure)));
            if (failure.equals("stop")) plugin.playback().stop(player.getUniqueId());
            else session.jump(failure.equals("retry") ? session.stageId() : failure);
            return false;
        }
        int clock = state.elapsed();
        if (deadline > 0 && clock % 20 == 1)
            player.sendMessage(
                    session.format(
                            Lang.config(plugin.settings(), "messages.tasks.timer", "gameplay.timer")
                                    .replace(
                                            "{seconds}",
                                            String.valueOf((deadline - clock + 19) / 20))));
        if (!finished || state.waiting()) return false;
        int amount = step.getInt("amount", 1);
        boolean done;
        switch (kind) {
            case "":
                done = true;
                break;
            case "inventory":
                done = player.getInventory().containsAtLeast(plugin.hooks().item(target), amount);
                break;
            case "wear":
                done =
                        Arrays.stream(player.getInventory().getArmorContents())
                                .anyMatch(
                                        i ->
                                                i != null
                                                        && i.getType()
                                                                .name()
                                                                .equalsIgnoreCase(target));
                break;
            case "region":
                done = plugin.hooks().inRegion(player, target);
                break;
            case "custom":
                done = plugin.playback().extensions.run(session, "objective", target);
                break;
            default:
                done = state.satisfied();
        }
        passed = done && new ObjectiveCompleteEvent(session).allow();
        return passed;
    }
}
