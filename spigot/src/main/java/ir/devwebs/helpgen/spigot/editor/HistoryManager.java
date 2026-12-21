package ir.devwebs.helpgen.spigot.editor;

import ir.devwebs.helpgen.core.storage.Filesafe;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Full-file undo and bounded, on-disk recovery points for individual     |
 * | lessons.                                                               |
 * >------------------------------------------------------------------------<
 */
public final class HistoryManager {
    private final HelpGen plugin;
    private final Deque<String> undo = new ArrayDeque<>();
    private final Deque<String> redo = new ArrayDeque<>();
    private final File folder;
    private long revision;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize HistoryManager with plugin.                                 |
     * >------------------------------------------------------------------------<
     */
    public HistoryManager(HelpGen plugin) {
        this.plugin = plugin;
        folder = new File(plugin.getDataFolder(), "history");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Order persisted configuration snapshots from newest to oldest.         |
     * >------------------------------------------------------------------------<
     */
    private List<File> files() {
        File[] entries = folder.listFiles(f -> f.getName().matches("[0-9]+\\.yml"));
        List<File> result =
                entries == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(entries));
        result.sort(Comparator.comparing(File::getName).reversed());
        return result;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Commit a dated snapshot before enforcing retention.                    |
     * >------------------------------------------------------------------------<
     */
    public String backup(YamlConfiguration current) throws Exception {
        revision = Math.max(revision + 1, System.currentTimeMillis());
        String yaml = current.saveToString();
        Filesafe.save(new File(folder, revision + ".yml").toPath(), yaml);
        int limit = current.getInt("settings.backups", 30);
        List<File> entries = files();
        for (int i = limit; i < entries.size(); i++)
            java.nio.file.Files.deleteIfExists(entries.get(i).toPath());
        return yaml;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Invalidate redo history only after an accepted edit.                   |
     * >------------------------------------------------------------------------<
     */
    public void remember(String yaml) {
        undo.push(yaml);
        while (undo.size() > plugin.settings().getInt("editor.undo-limit", 30)) undo.removeLast();
        redo.clear();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Move between the undo and redo stacks after a successful publication.  |
     * >------------------------------------------------------------------------<
     */
    public void restore(boolean forward) throws Exception {
        Deque<String> source = forward ? redo : undo;
        Schema.require(!source.isEmpty(), "History is empty");
        String before = plugin.settings().saveToString();
        YamlConfiguration copy = new YamlConfiguration();
        copy.loadFromString(source.peek());
        plugin.configs().publish(copy, true);
        source.pop();
        (forward ? undo : redo).push(before);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Find recovery points containing a particular lesson.                   |
     * >------------------------------------------------------------------------<
     */
    public List<String> revisions(String id) throws Exception {
        Schema.identifier(id);
        List<String> result = new ArrayList<>();
        for (File file : files()) {
            YamlConfiguration snapshot = new YamlConfiguration();
            snapshot.load(file);
            if (snapshot.contains("tutorials." + id))
                result.add(file.getName().replace(".yml", ""));
        }
        return result;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restore one lesson while preserving unrelated edits.                   |
     * >------------------------------------------------------------------------<
     */
    public void rollback(String id, String version) throws Exception {
        Schema.identifier(id);
        long number = Long.parseLong(version);
        YamlConfiguration snapshot = new YamlConfiguration();
        snapshot.load(new File(folder, number + ".yml"));
        String path = "tutorials." + id;
        ConfigurationSection old = snapshot.getConfigurationSection(path);
        Schema.require(old != null, "Unknown revision");
        plugin.edit(copy -> ir.devwebs.helpgen.spigot.config.ConfigFiles.copy(copy, path, old));
    }
}
