package ir.devwebs.helpgen.spigot.storage;

import ir.devwebs.helpgen.core.storage.ProgressStore;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Level;

/**
 * <------------------------------------------------------------------------>
 * | Ordered writes preserve read-after-write semantics for callbacks and   |
 * | reconnects.                                                            |
 * >------------------------------------------------------------------------<
 */
public final class StorageManager {
    private final HelpGen plugin;
    private final ExecutorService io =
            Executors.newSingleThreadExecutor(job -> new Thread(job, "HelpGen-storage"));
    private final Map<UUID, YamlConfiguration> cache = new ConcurrentHashMap<>();
    private final Map<UUID, String> dirty = new ConcurrentHashMap<>();
    private ProgressStore store;
    public volatile long latency;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize StorageManager with plugin.                                 |
     * >------------------------------------------------------------------------<
     */
    public StorageManager(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve call for storage manager from job.                             |
     * >------------------------------------------------------------------------<
     */
    private <T> T call(Callable<T> job) throws Exception {
        try {
            return io.submit(job).get();
        } catch (ExecutionException error) {
            throw new IllegalStateException(error.getCause());
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Convert the plugin configuration at the storage boundary.              |
     * >------------------------------------------------------------------------<
     */
    private Map<String, String> properties(ConfigurationSection options) {
        Map<String, String> fields = new HashMap<>();
        for (String key : options.getKeys(false)) fields.put(key, options.getString(key, ""));
        return fields;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize the selected engine on the storage executor.                |
     * >------------------------------------------------------------------------<
     */
    public ProgressStore open(ConfigurationSection options) throws Exception {
        return call(() -> ProgressStore.open(plugin.getDataFolder(), properties(options)));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Drain pending writes before replacing the active connection and        |
     * | clearing the cache.                                                    |
     * >------------------------------------------------------------------------<
     */
    public synchronized void replace(ProgressStore next) throws Exception {
        if (store != null) {
            flush();
            io.submit(() -> closeStore(store)).get();
        }
        cache.clear();
        store = next;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Log shutdown failures without losing their original stack traces.      |
     * >------------------------------------------------------------------------<
     */
    private void closeStore(ProgressStore db) {
        try {
            db.close();
        } catch (Exception failure) {
            plugin.getLogger().log(Level.WARNING, Lang.log("storage"), failure);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve a UUID from the cache or load its first snapshot through the   |
     * | executor.                                                              |
     * >------------------------------------------------------------------------<
     */
    public synchronized YamlConfiguration load(UUID id) {
        try {
            if (!cache.containsKey(id)) {
                YamlConfiguration record = new YamlConfiguration();
                record.loadFromString(call(() -> store.read(id)));
                cache.put(id, record);
            }
            return cache.get(id);
        } catch (Exception failure) {
            throw new IllegalStateException("Cannot load " + id, failure);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Commit a detached record and run the completion callback after the     |
     * | durable write.                                                         |
     * >------------------------------------------------------------------------<
     */
    public synchronized void update(
            UUID id, java.util.function.Consumer<YamlConfiguration> action, Runnable success)
            throws Exception {
        YamlConfiguration before = load(id);
        YamlConfiguration record = new YamlConfiguration();
        record.loadFromString(before.saveToString());
        action.accept(record);
        String payload = record.saveToString();
        cache.put(id, record);
        dirty.put(id, payload);
        org.bukkit.entity.Player owner = success == null ? null : org.bukkit.Bukkit.getPlayer(id);
        io.execute(
                () -> {
                    try {
                        long time = System.nanoTime();
                        store.write(id, payload);
                        latency = (System.nanoTime() - time) / 1000000;
                        dirty.remove(id, payload);
                        if (success != null && plugin.isEnabled())
                            plugin.tasks().later(owner, success, 1);
                    } catch (Exception failure) {
                        plugin.getLogger().log(Level.SEVERE, Lang.log("pending", id), failure);
                    }
                });
    }

    /**
     * <------------------------------------------------------------------------>
     * | Evict only the snapshot associated with the departing connection.      |
     * >------------------------------------------------------------------------<
     */
    public synchronized void forget(UUID id) {
        YamlConfiguration previous = cache.get(id);
        if (previous != null)
            io.execute(
                    () -> {
                        if (!dirty.containsKey(id)) cache.remove(id, previous);
                    });
    }

    /**
     * <------------------------------------------------------------------------>
     * | Retry outstanding writes before a migration, shutdown or storage       |
     * | change.                                                                |
     * >------------------------------------------------------------------------<
     */
    private void flush() throws Exception {
        call(
                () -> {
                    for (Map.Entry<UUID, String> entry : dirty.entrySet())
                        store.write(entry.getKey(), entry.getValue());
                    dirty.clear();
                    return null;
                });
    }

    /**
     * <------------------------------------------------------------------------>
     * | Snapshot the source, verify every copied record and refuse conflicting |
     * | destination data.                                                      |
     * >------------------------------------------------------------------------<
     */
    public synchronized int migrate(ConfigurationSection options) throws Exception {
        flush();
        return call(
                () -> {
                    try (ProgressStore target =
                            ProgressStore.open(plugin.getDataFolder(), properties(options))) {
                        return ir.devwebs.helpgen.core.storage.RecordMigration.copy(store, target);
                    }
                });
    }

    /**
     * <------------------------------------------------------------------------>
     * | Stop accepting work once the active backend has been drained.          |
     * >------------------------------------------------------------------------<
     */
    public void close() {
        try {
            if (store != null) {
                flush();
                closeStore(store);
            }
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, Lang.log("flush"), e);
        } finally {
            io.shutdown();
        }
    }
}
