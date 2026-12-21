package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.core.storage.Filesafe;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Read each localized section over the operator's English pack and       |
 * | bundled defaults.                                                      |
 * >------------------------------------------------------------------------<
 */
public final class LanguageFiles {
    public static final List<String> GROUPS =
            Collections.unmodifiableList(
                    Arrays.asList(
                            "chat",
                            "feedback",
                            "reports",
                            "logs",
                            "errors",
                            "home",
                            "editor",
                            "players",
                            "rewards",
                            "tools",
                            "prompts",
                            "style",
                            "gameplay",
                            "handbook",
                            "hints"));
    private final Path folder;
    private static volatile Map<String, String> originals = Collections.emptyMap();

    /**
     * <------------------------------------------------------------------------>
     * | Resolve original for language files from path.                         |
     * >------------------------------------------------------------------------<
     */
    public static String original(String path) {
        return originals.get(path);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Cache factory strings to distinguish explicit local overrides from old |
     * | built-in text.                                                         |
     * >------------------------------------------------------------------------<
     */
    private static synchronized void readOriginals() throws Exception {
        if (!originals.isEmpty()) return;
        Map<String, String> defaults = new LinkedHashMap<>();
        String[] files = {
            "config", "menus/tutorial", "menus/handbook", "messages/gameplay", "language/en/errors"
        };
        String[] prefixes = {"", "menu.", "handbook.", "messages.", "errors."};
        for (int i = 0; i < files.length; i++) {
            YamlConfiguration config = new YamlConfiguration();
            config.loadFromString(ConfigFiles.resource(files[i] + ".yml"));
            for (String key : config.getKeys(true))
                if (config.isString(key)) defaults.put(prefixes[i] + key, config.getString(key));
        }
        originals = Collections.unmodifiableMap(defaults);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize LanguageFiles with plugin.                                  |
     * >------------------------------------------------------------------------<
     */
    public LanguageFiles(Path plugin) {
        this.folder = plugin.resolve("language");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check valid for language files using name.                             |
     * >------------------------------------------------------------------------<
     */
    private static boolean valid(String name) {
        return name != null && name.matches("[a-z][a-z0-9_-]{0,31}");
    }

    /**
     * <------------------------------------------------------------------------>
     * | List installed language directories containing at least one supported  |
     * | section.                                                               |
     * >------------------------------------------------------------------------<
     */
    public List<String> available() {
        List<String> result = new ArrayList<>();
        if (!Files.isDirectory(folder)) return Collections.singletonList("en");
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(folder)) {
            for (Path path : entries) {
                String name = path.getFileName().toString();
                if (valid(name)
                        && Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)
                        && GROUPS.stream()
                                .anyMatch(
                                        group ->
                                                Files.isRegularFile(
                                                        path.resolve(group + ".yml"),
                                                        LinkOption.NOFOLLOW_LINKS)))
                    result.add(name);
            }
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot list language packs", failure);
        }
        Collections.sort(result);
        return result;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Replace only known, unedited 3.1.1 translations. Preserve operator     |
     * | files and reject linked language folders.                              |
     * >------------------------------------------------------------------------<
     */
    private void migrateStock() throws Exception {
        Properties fingerprints = new Properties();
        fingerprints.load(
                new java.io.StringReader(ConfigFiles.resource("language/stock-311.properties")));
        Properties previous = new Properties();
        previous.load(
                new java.io.StringReader(ConfigFiles.resource("language/stock-324.properties")));
        java.util.Set<String> known = new java.util.HashSet<>(previous.stringPropertyNames());
        known.addAll(fingerprints.stringPropertyNames());
        for (String relative : known) {
            Path file = folder.resolve(relative);
            if (Files.isSymbolicLink(file.getParent())
                    || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) continue;
            String current =
                    new String(Files.readAllBytes(file), java.nio.charset.StandardCharsets.UTF_8)
                            .replace("\r\n", "\n");
            java.util.zip.CRC32 crc = new java.util.zip.CRC32();
            crc.update(current.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            String signature = Long.toString(crc.getValue());
            if (signature.equals(fingerprints.getProperty(relative))
                    || signature.equals(previous.getProperty(relative))) {
                String packaged = ConfigFiles.resource("language/" + relative);
                if (!current.equals(packaged.replace("\r\n", "\n"))) Filesafe.save(file, packaged);
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep files editable. A partial pack needs only the groups and keys it  |
     * | changes.                                                               |
     * >------------------------------------------------------------------------<
     */
    public void load(YamlConfiguration tree, String name) throws Exception {
        check(name);
        readOriginals();
        if (Files.isSymbolicLink(folder) || Files.isSymbolicLink(folder.resolve("en")))
            throw new IOException("Unexpected language directory link");
        migrateStock();
        Path persian = folder.resolve("fa");
        if (Files.isSymbolicLink(persian))
            throw new IOException("Unexpected language directory link");
        for (String section : GROUPS) {
            Path file = persian.resolve(section + ".yml");
            if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS))
                Filesafe.save(file, ConfigFiles.resource("language/fa/" + section + ".yml"));
        }
        if (!name.equals("en") && !available().contains(name))
            throw new IllegalArgumentException("Unknown language: " + name);
        YamlConfiguration merged = new YamlConfiguration();
        for (String group : GROUPS) {
            String filename = group + ".yml";
            Path base = folder.resolve("en").resolve(filename);
            String packaged = ConfigFiles.resource("language/en/" + filename);
            if (!Files.exists(base, LinkOption.NOFOLLOW_LINKS)) Filesafe.save(base, packaged);
            YamlConfiguration defaults = new YamlConfiguration();
            defaults.loadFromString(packaged);
            ConfigurationSection section = merged.createSection(group, defaults.getValues(false));
            overlay(section, base);
            if (!name.equals("en")) {
                Path custom = folder.resolve(name).resolve(filename);
                if (Files.exists(custom, LinkOption.NOFOLLOW_LINKS)) overlay(section, custom);
            }
        }
        ConfigFiles.copy(tree, "language", merged);
        tree.set("settings.language", name);
        if (!tree.contains("settings.small-caps")) tree.set("settings.small-caps", true);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check using name in LanguageFiles.                                     |
     * >------------------------------------------------------------------------<
     */
    static void check(String name) {
        Schema.require(valid(name), "Invalid language name");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Merge translated keys over the English defaults after validating       |
     * | scalar types.                                                          |
     * >------------------------------------------------------------------------<
     */
    private static void overlay(ConfigurationSection target, Path file) throws Exception {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Invalid language file " + file);
        YamlConfiguration content = new YamlConfiguration();
        content.load(file.toFile());
        for (String key : content.getKeys(false)) {
            Schema.require(content.isString(key), "Expected text in " + file + " at " + key);
            target.set(key, content.getString(key));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Persist only edited groups. Switching packs must never delete the      |
     * | previous one.                                                          |
     * >------------------------------------------------------------------------<
     */
    static void changes(
            Path plugin,
            YamlConfiguration after,
            YamlConfiguration before,
            Map<Path, String> changes)
            throws Exception {
        if (before == null
                || !before.getString("settings.language", "en")
                        .equals(after.getString("settings.language"))) return;
        String locale = after.getString("settings.language");
        check(locale);
        for (String group : GROUPS) {
            String key = "language." + group;
            ConfigurationSection previous = before.getConfigurationSection(key);
            ConfigurationSection current = after.getConfigurationSection(key);
            if (previous == null
                    || current == null
                    || previous.getValues(false).equals(current.getValues(false))) continue;
            Path dir = plugin.resolve("language").resolve(locale);
            if (Files.isSymbolicLink(dir) || Files.isSymbolicLink(dir.getParent()))
                throw new IOException("Unexpected language directory link");
            Path file = dir.resolve(group + ".yml");
            YamlConfiguration edits = new YamlConfiguration();
            if (Files.exists(file)) edits.load(file.toFile());
            for (String field : current.getKeys(false))
                if (!Objects.equals(current.get(field), previous.get(field)))
                    edits.set(field, current.get(field));
            changes.put(file, edits.saveToString());
        }
    }
}
