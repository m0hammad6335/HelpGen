package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.core.storage.ProgressStore;
import ir.devwebs.helpgen.spigot.HelpGen;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.function.Consumer;

/**
 * <------------------------------------------------------------------------>
 * | Validates detached snapshots and serializes edits from the UI, console |
 * | and web.                                                               |
 * >------------------------------------------------------------------------<
 */
public final class ConfigManager {
    private final HelpGen plugin;
    private volatile YamlConfiguration current;
    private final ConfigFiles files;
    private final LanguageFiles languages;

    /**
     * <------------------------------------------------------------------------>
     * | Return the languages for this config manager.                          |
     * >------------------------------------------------------------------------<
     */
    public LanguageFiles languages() {
        return languages;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify operator status and load a detached language pack before        |
     * | publishing.                                                            |
     * >------------------------------------------------------------------------<
     */
    public synchronized void switchLanguage(org.bukkit.command.CommandSender sender, String name)
            throws Exception {
        Schema.require(sender.isOp(), "Operator required");
        YamlConfiguration next = new YamlConfiguration();
        next.loadFromString(current.saveToString());
        languages.load(next, name);
        publish(next, true, false, null);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the last validated settings snapshot.                           |
     * >------------------------------------------------------------------------<
     */
    public YamlConfiguration current() {
        return current;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize ConfigManager with plugin.                                  |
     * >------------------------------------------------------------------------<
     */
    public ConfigManager(HelpGen plugin) {
        this.plugin = plugin;
        languages = new LanguageFiles(plugin.getDataFolder().toPath());
        files = new ConfigFiles(plugin.getDataFolder().toPath());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Decode legacy guides before filling newly introduced settings.         |
     * >------------------------------------------------------------------------<
     */
    public synchronized void reloadSettings() throws Exception {
        File file = new File(plugin.getDataFolder(), "config.yml");
        boolean first = !file.isFile();
        YamlConfiguration candidate = new YamlConfiguration();
        if (first) {
            try (java.io.Reader reader =
                    new java.io.InputStreamReader(
                            plugin.getResource("config.yml"),
                            java.nio.charset.StandardCharsets.UTF_8)) {
                candidate.load(reader);
            }
            ConfigFiles.seed(candidate);
            Defaults.seed(candidate);
        } else candidate.load(file);
        if (!candidate.contains("schema") && candidate.contains("tutorials")) {
            java.nio.file.Files.copy(
                    file.toPath(),
                    new File(
                                    plugin.getDataFolder(),
                                    "config-v1-" + System.currentTimeMillis() + ".yml")
                            .toPath());
            candidate = Legacy.convert(plugin, candidate);
            first = true;
        }
        boolean split = "split-v1".equals(candidate.getString("layout"));
        if (candidate.contains("layout") && !split)
            throw new IllegalArgumentException("Invalid configuration layout");
        boolean migrate =
                !split
                        || files.read(
                                candidate,
                                plugin.getServer().getWorlds().get(0).getSpawnLocation());
        if (migrate && !first) plugin.history().backup(candidate);
        if (migrate) ConfigFiles.seed(candidate);
        if (candidate.getInt("schema") == 2) candidate.set("schema", 3);
        languages.load(candidate, candidate.getString("settings.language", "en"));
        Features.upgrade(candidate);
        YamlConfiguration previousFiles = null;
        if (candidate.getInt("docs-version") < 1) {
            if (!migrate) {
                plugin.history().backup(candidate);
                previousFiles = new YamlConfiguration();
                previousFiles.loadFromString(candidate.saveToString());
            }
            CourseUpgrade.install(
                    candidate, plugin.getServer().getWorlds().get(0).getSpawnLocation());
        }
        publish(candidate, migrate || previousFiles != null, migrate, previousFiles);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Copy before editing so a rejected change cannot leak into a live       |
     * | session.                                                               |
     * >------------------------------------------------------------------------<
     */
    public synchronized void edit(Consumer<YamlConfiguration> operation) throws Exception {
        YamlConfiguration copy = new YamlConfiguration();
        ConfigFiles.detached(plugin.settings(), copy);
        operation.accept(copy);
        if (!current.getString("settings.language").equals(copy.getString("settings.language")))
            languages.load(copy, current.getString("settings.language"));
        String previous = publish(copy, true, false, null);
        plugin.history().remember(previous);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Prepare the replacement database before committing a storage switch.   |
     * >------------------------------------------------------------------------<
     */
    public synchronized void publish(YamlConfiguration next, boolean save) throws Exception {
        if (current != null
                && !current.getString("settings.language")
                        .equals(next.getString("settings.language")))
            languages.load(next, current.getString("settings.language"));
        publish(next, save, false, null);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Legacy migration writes every file once. Ordinary reloads leave        |
     * | hand-edited YAML intact.                                               |
     * >------------------------------------------------------------------------<
     */
    private String publish(
            YamlConfiguration next,
            boolean save,
            boolean migration,
            YamlConfiguration previousFiles)
            throws Exception {
        ConfigFiles.seed(next);
        Features.upgrade(next);
        Schema.validate(next);
        YamlConfiguration current = plugin.settings();
        ConfigurationSection options = next.getConfigurationSection("storage");
        boolean change =
                current == null
                        || !current.getConfigurationSection("storage")
                                .getValues(false)
                                .equals(options.getValues(false));
        ProgressStore replacement = change ? plugin.records().open(options) : null;
        YamlConfiguration baseline = previousFiles != null ? previousFiles : current;
        String previous = null;
        boolean written = false;
        try {
            if (current != null) previous = plugin.history().backup(current);
            if (save) {
                files.write(next, migration ? null : baseline, migration);
                written = true;
            }
            if (change) {
                plugin.playback().stopAll();
                plugin.records().replace(replacement);
            }
        } catch (Exception failure) {
            if (replacement != null) replacement.close();
            if (written && baseline != null) files.write(baseline, next, false);
            throw failure;
        }
        this.current = next;
        ir.devwebs.helpgen.spigot.text.Lang.activate(next);
        plugin.playback().stopDisabled();
        if (plugin.web() != null) plugin.web().refresh();
        return previous;
    }
}
