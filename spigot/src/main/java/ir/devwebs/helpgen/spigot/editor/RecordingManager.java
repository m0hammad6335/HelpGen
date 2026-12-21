package ir.devwebs.helpgen.spigot.editor;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.camera.Locations;
import ir.devwebs.helpgen.spigot.config.Features;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Capture player poses at a fixed interval per take. The final sample    |
 * | becomes the destination.                                               |
 * >------------------------------------------------------------------------<
 */
public final class RecordingManager {
    private final HelpGen plugin;
    private final Map<UUID, Take> takes = new HashMap<>();

    private static final class Take {
        final List<String> samples = new ArrayList<>();
        Runnable stop;
        boolean recording;
        int interval;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize RecordingManager with plugin.                               |
     * >------------------------------------------------------------------------<
     */
    public RecordingManager(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Start, stop or save a bounded capture from the operator's viewpoint.   |
     * >------------------------------------------------------------------------<
     */
    public void command(Player p, String id, String stage, String action) throws Exception {
        UUID uuid = p.getUniqueId();
        Take take = takes.computeIfAbsent(uuid, ignored -> new Take());
        switch (action) {
            case "start":
                cancel(uuid);
                takes.put(uuid, take);
                take.samples.clear();
                take.recording = true;
                take.interval = plugin.settings().getInt("editor.recording-interval", 4);
                int limit = plugin.settings().getInt("editor.recording-max-samples", 1500);
                take.stop =
                        plugin.tasks()
                                .timer(
                                        p,
                                        () -> {
                                            take.samples.add(Locations.pack(p.getLocation()));
                                            if (take.samples.size() >= limit) pause(take);
                                        },
                                        take.interval);
                break;
            case "stop":
                pause(take);
                break;
            case "save":
                pause(take);
                Schema.require(take.samples.size() > 1, "Record at least two samples");
                plugin.edit(
                        copy -> {
                            ConfigurationSection step =
                                    copy.getConfigurationSection(
                                            "tutorials." + id + ".steps." + stage);
                            Schema.require(step != null, "Unknown stage");
                            step.createSection("frames");
                            step.set("recorded", true);
                            for (int i = 0; i < take.samples.size() - 1; i++) {
                                ConfigurationSection frame =
                                        step.createSection("frames." + (i + 1));
                                frame.set("loc", take.samples.get(i));
                                frame.set("time", (take.interval / 20.0) + "s");
                                frame.set("motion", "LINEAR");
                                Features.frame(frame);
                            }
                            step.set("loc", take.samples.get(take.samples.size() - 1));
                        });
                takes.remove(uuid);
                break;
            default:
                throw new IllegalArgumentException("start | stop | save");
        }
        Lang.send(p, "reports.recording", take.samples.size());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Stop the sample timer while retaining the recording for a later save.  |
     * >------------------------------------------------------------------------<
     */
    private void pause(Take take) {
        if (take.recording) take.stop.run();
        take.recording = false;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Discard unsaved poses when the operator disconnects.                   |
     * >------------------------------------------------------------------------<
     */
    public void cancel(UUID id) {
        Take old = takes.remove(id);
        if (old != null) pause(old);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Cancel each recorder before plugin shutdown.                           |
     * >------------------------------------------------------------------------<
     */
    public void close() {
        new ArrayList<>(takes.keySet()).forEach(this::cancel);
    }
}
