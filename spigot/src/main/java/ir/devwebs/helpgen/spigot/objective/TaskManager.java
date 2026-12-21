package ir.devwebs.helpgen.spigot.objective;

import ir.devwebs.helpgen.api.model.Pose;
import ir.devwebs.helpgen.api.model.TaskStatus;
import ir.devwebs.helpgen.core.objective.*;
import ir.devwebs.helpgen.core.text.AuthorToken;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.camera.Locations;
import ir.devwebs.helpgen.spigot.playback.Session;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Maps a live viewer and their inventory to the portable ordered         |
 * | objective engine.                                                      |
 * >------------------------------------------------------------------------<
 */
public final class TaskManager {
    private final HelpGen plugin;
    private final Session owner;
    private final TaskSequence sequence;
    private boolean announced;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize TaskManager with plugin, owner, stage.                      |
     * >------------------------------------------------------------------------<
     */
    public TaskManager(HelpGen plugin, Session owner, ConfigurationSection stage) {
        this.plugin = plugin;
        this.owner = owner;
        List<String> script = new ArrayList<>();
        for (String line : stage.getStringList("tasks")) {
            script.add(
                    AuthorToken.expand(line, owner.player.getName()).replace("{name}", owner.id));
        }
        sequence = new TaskSequence(script);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Expose a detached task snapshot, including the location and required   |
     * | count.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public Optional<TaskStatus> status() {
        return sequence.status();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Discard delayed menu events if another observation moved the ordered   |
     * | task cursor.                                                           |
     * >------------------------------------------------------------------------<
     */
    int cursor() {
        return sequence.index();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Persist the authored script as well as the cursor to detect changed    |
     * | tasks on resume.                                                       |
     * >------------------------------------------------------------------------<
     */
    public void save(ConfigurationSection record) {
        record.set("resume.tasks", sequence.script());
        record.set("resume.task-index", sequence.index());
        record.set("resume.task-count", sequence.count());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restore using data in TaskManager.                                     |
     * >------------------------------------------------------------------------<
     */
    public void restore(ConfigurationSection data) {
        sequence.restore(
                data.getStringList("tasks"), data.getInt("task-index"), data.getInt("task-count"));
        announced = false;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Ignore unlocated virtual menus when the author specified a physical    |
     * | target.                                                                |
     * >------------------------------------------------------------------------<
     */
    public boolean observe(String kind, String target, int count, Location at) {
        return observeAt(
                kind,
                target,
                count,
                at == null || at.getWorld() == null ? null : Locations.pose(at));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Consume a portable observation without a world lookup or a cast to     |
     * | platform classes.                                                      |
     * >------------------------------------------------------------------------<
     */
    boolean observeAt(String kind, String target, int count, Pose at) {
        if (owner.run.paused() || sequence.done()) return false;
        if (!sequence.observe(kind, target, at, count)) return false;
        announced = false;
        hint();
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Emit one current prompt on entry and after each accepted observation.  |
     * >------------------------------------------------------------------------<
     */
    public void hint() {
        if (announced || sequence.script().isEmpty() || !owner.step.getBoolean("task-hints", true))
            return;
        announced = true;
        boolean end = sequence.done();
        String pattern =
                Lang.config(
                        plugin.settings(),
                        end ? "messages.tasks.done" : "messages.tasks.prompt",
                        end ? "gameplay.done" : "gameplay.prompt");
        String text =
                pattern.replace("{index}", String.valueOf(sequence.index() + 1))
                        .replace("{size}", String.valueOf(sequence.script().size()));
        if (!end)
            text =
                    text.replace("{task}", sequence.current().hint())
                            .replace("{count}", String.valueOf(sequence.count()))
                            .replace("{required}", String.valueOf(sequence.current().amount()));
        owner.player.sendMessage(owner.format(text));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Poll continuous predicates. Discrete actions arrive from event         |
     * | listeners only.                                                        |
     * >------------------------------------------------------------------------<
     */
    public boolean ready() throws Exception {
        if (sequence.done()) return true;
        hint();
        TaskRule rule = sequence.current();
        String target = rule.target();
        boolean ok;
        switch (rule.kind()) {
            case "visit":
                return observe("visit", "", 1, owner.player.getLocation()) && sequence.done();
            case "inventory":
                ok =
                        owner.player
                                .getInventory()
                                .containsAtLeast(plugin.hooks().item(target), rule.amount());
                break;
            case "wear":
                ok =
                        Arrays.stream(owner.player.getInventory().getArmorContents())
                                .anyMatch(
                                        i ->
                                                i != null
                                                        && i.getType()
                                                                .name()
                                                                .equalsIgnoreCase(target));
                break;
            case "region":
                ok = plugin.hooks().inRegion(owner.player, target);
                break;
            case "custom":
                ok = plugin.playback().extensions.run(owner, "objective", target);
                break;
            default:
                return false;
        }
        if (ok) observe(rule.kind(), target, rule.amount(), null);
        return sequence.done();
    }
}
