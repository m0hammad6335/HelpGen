package ir.devwebs.helpgen.spigot.analytics;

import ir.devwebs.helpgen.core.storage.Filesafe;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.playback.Session;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Aggregate starts, outcomes and abandonment by stage without storing    |
 * | chat or player names.                                                  |
 * >------------------------------------------------------------------------<
 */
public final class AnalyticsManager {
    private final File file;
    private final YamlConfiguration counts;
    private final HelpGen plugin;
    private long ticks;
    private long nanos;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize AnalyticsManager with plugin.                               |
     * >------------------------------------------------------------------------<
     */
    public AnalyticsManager(HelpGen plugin) {
        this.plugin = plugin;
        file = new File(plugin.getDataFolder(), "analytics.yml");
        counts = YamlConfiguration.loadConfiguration(file);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Record elapsed nanoseconds for one active-session update.              |
     * >------------------------------------------------------------------------<
     */
    public synchronized void tick(long elapsed) {
        ticks++;
        nanos += elapsed;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Count a real run outcome and record elapsed ticks for completed        |
     * | lessons.                                                               |
     * >------------------------------------------------------------------------<
     */
    public synchronized void mark(Session session, String event) {
        if (session.preview) return;
        String key = session.id + "." + event;
        counts.set(key, counts.getLong(key) + 1);
        if (event.equals("complete")) {
            String time = session.id + ".ticks";
            counts.set(time, counts.getLong(time) + session.run.age());
        }
        if (!event.equals("start")) close();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Summarize conversion, average completion time and per-stage exits.     |
     * >------------------------------------------------------------------------<
     */
    public synchronized String report(String id) {
        boolean all = id == null || id.trim().isEmpty();
        Set<String> lessons = all ? counts.getKeys(false) : Collections.singleton(id);
        Map<String, Long> exits = new LinkedHashMap<>();
        long started = 0, completed = 0, skipped = 0, failed = 0, elapsed = 0;
        for (String lesson : lessons) {
            String key = lesson + ".";
            started += counts.getLong(key + "start");
            completed += counts.getLong(key + "complete");
            skipped += counts.getLong(key + "skip");
            failed += counts.getLong(key + "fail");
            elapsed += counts.getLong(key + "ticks");
            if (counts.isConfigurationSection(key + "exit")) {
                for (String stage : counts.getConfigurationSection(key + "exit").getKeys(false)) {
                    String name = all ? key + stage : stage;
                    exits.put(name, counts.getLong(key + "exit." + stage));
                }
            }
        }
        return Lang.text(
                "reports.analytics",
                all ? "*" : id,
                started,
                completed,
                completed * 100 / Math.max(1, started),
                skipped,
                failed,
                elapsed / Math.max(1, completed) / 20,
                exits);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Report active work and measured execution time rather than estimates.  |
     * >------------------------------------------------------------------------<
     */
    public synchronized String performance() {
        Runtime vm = Runtime.getRuntime();
        long guides =
                plugin.playback().sessions.values().stream()
                        .filter(s -> "npc".equals(s.mode))
                        .count();
        return Lang.text(
                "reports.performance",
                plugin.playback().sessions.size(),
                guides,
                nanos / Math.max(ticks, 1) / 1000,
                (vm.totalMemory() - vm.freeMemory()) / 1048576,
                plugin.records().latency);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Write the accumulated counters to the plugin data folder.              |
     * >------------------------------------------------------------------------<
     */
    public synchronized void close() {
        try {
            Filesafe.save(file.toPath(), counts.saveToString());
        } catch (Exception error) {
            plugin.getLogger().warning(Lang.log("analytics", error));
        }
    }
}
