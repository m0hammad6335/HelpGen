package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.core.storage.Filesafe;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Map one validated settings tree to independent editable YAML           |
 * | documents.                                                             |
 * >------------------------------------------------------------------------<
 */
public final class ConfigFiles {
    private static final Map<String, String> SECTIONS = new LinkedHashMap<>();

    private static final Map<String, String> LEGACY = new LinkedHashMap<>();
    private static final String EXAMPLE = "_example.yml";

    static {
        SECTIONS.put("storage", "database/storage.yml");
        SECTIONS.put("menu", "menus/tutorial.yml");
        SECTIONS.put("interface", "menus/interface.yml");
        SECTIONS.put("handbook", "menus/handbook.yml");
        SECTIONS.put("messages", "messages/gameplay.yml");
        SECTIONS.put("skins", "npc/skins.yml");
        SECTIONS.put("pools", "rewards/pools.yml");
        SECTIONS.put("workflows", "commands/workflows.yml");
        LEGACY.putAll(SECTIONS);
        LEGACY.put("presets", "defaults/modes.yml");
        for (String mode : Defaults.MODES)
            SECTIONS.put("presets." + mode, "defaults/" + mode + ".yml");
        SECTIONS.put("presets.stage", "defaults/stage.yml");
        SECTIONS.put("editor", "editor/tools.yml");
        SECTIONS.put("playback", "playback/timing.yml");
        SECTIONS.put("accessibility", "players/accessibility.yml");
    }

    private final Path folder;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize ConfigFiles with folder.                                    |
     * >------------------------------------------------------------------------<
     */
    public ConfigFiles(Path folder) {
        this.folder = folder;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Copy nested values with the target parent so Bukkit resolves relative  |
     * | paths correctly.                                                       |
     * >------------------------------------------------------------------------<
     */
    public static ConfigurationSection copy(
            ConfigurationSection root, String name, ConfigurationSection source) {
        ConfigurationSection child = root.createSection(name);
        for (String key : source.getKeys(false)) {
            if (source.isConfigurationSection(key))
                copy(child, key, source.getConfigurationSection(key));
            else child.set(key, source.get(key));
        }
        return child;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Load bundled settings only for new sections. Preserve empty            |
     * | administrator-defined maps.                                            |
     * >------------------------------------------------------------------------<
     */
    public static void seed(YamlConfiguration tree) throws Exception {
        for (Map.Entry<String, String> entry : SECTIONS.entrySet()) {
            if (tree.contains(entry.getKey())) continue;
            YamlConfiguration defaults = new YamlConfiguration();
            defaults.loadFromString(resource(entry.getValue()));
            copy(tree, entry.getKey(), defaults);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Read a bundled UTF-8 document and report missing resources by name.    |
     * >------------------------------------------------------------------------<
     */
    static String resource(String name) throws IOException {
        InputStream input = ConfigFiles.class.getResourceAsStream("/" + name);
        if (input == null) throw new FileNotFoundException(name);
        try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            StringBuilder result = new StringBuilder();
            char[] buffer = new char[4096];
            int count;
            while ((count = reader.read(buffer)) != -1) result.append(buffer, 0, count);
            return result.toString();
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return true if a split installation needs its one-time,                |
     * | non-destructive folder migration.                                      |
     * >------------------------------------------------------------------------<
     */
    public boolean read(YamlConfiguration tree, org.bukkit.Location spawn) throws Exception {
        boolean legacy = !tree.contains("lesson-folder");
        Schema.require(
                legacy || "help".equals(tree.getString("lesson-folder")),
                "Expected lesson-folder: help");
        tree.set("layout", null);
        tree.set("lesson-folder", null);
        for (Map.Entry<String, String> item : (legacy ? LEGACY : SECTIONS).entrySet()) {
            String key = item.getKey();
            if (tree.contains(key)) throw new IOException("Duplicate " + key + " in config.yml");
            copy(tree, key, load(folder.resolve(item.getValue())));
        }
        if (tree.contains("tutorials")) throw new IOException("Use help/<mode>/<id>.yml");
        tree.createSection("tutorials");
        for (String mode : Defaults.MODES) {
            Path directory = folder.resolve(legacy ? "tutorials" : "help").resolve(mode);
            List<Path> paths = new ArrayList<>();
            try (DirectoryStream<Path> files = Files.newDirectoryStream(directory, "*.yml")) {
                for (Path file : files)
                    if (!file.getFileName().toString().equals(EXAMPLE)) paths.add(file);
            }
            Collections.sort(paths);
            for (Path file : paths) {
                String name = file.getFileName().toString();
                String id = name.substring(0, name.length() - 4);
                try {
                    LessonFiles.add(tree, mode, id, load(file), spawn);
                } catch (Exception error) {
                    throw new IOException(
                            "Invalid tutorial " + file + ": " + error.getMessage(), error);
                }
            }
        }
        return legacy;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reject missing or malformed files instead of silently substituting     |
     * | empty sections.                                                        |
     * >------------------------------------------------------------------------<
     */
    private YamlConfiguration load(Path path) throws Exception {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Missing config " + path);
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(path.toFile());
        } catch (Exception error) {
            throw new IOException("Invalid YAML in " + path, error);
        }
        return yaml;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Always serialize a detached document so sections keep their original   |
     * | parent.                                                                |
     * >------------------------------------------------------------------------<
     */
    static String serialize(ConfigurationSection source) {
        YamlConfiguration copy = new YamlConfiguration();
        source.getValues(false).forEach(copy::set);
        return copy.saveToString();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Leave the root config as the global settings and layout marker.        |
     * >------------------------------------------------------------------------<
     */
    private Map<Path, String> documents(YamlConfiguration tree, Set<String> unchanged) {
        Map<Path, String> files = new LinkedHashMap<>();
        YamlConfiguration main = new YamlConfiguration();
        main.set("layout", "split-v1");
        main.set("lesson-folder", "help");
        SECTIONS.forEach(
                (key, path) ->
                        files.put(
                                folder.resolve(path),
                                serialize(tree.getConfigurationSection(key))));
        for (String key : tree.getKeys(false)) {
            if (!SECTIONS.containsKey(key)
                    && !key.equals("language")
                    && !key.equals("presets")
                    && !key.equals("tutorials")) main.set(key, tree.get(key));
        }
        for (String id : Schema.keys(tree, "tutorials")) {
            if (unchanged.contains(id)) continue;
            ConfigurationSection lesson = tree.getConfigurationSection("tutorials." + id);
            Path file =
                    folder.resolve("help").resolve(lesson.getString("mode")).resolve(id + ".yml");
            files.put(file, serialize(lesson));
        }
        files.put(folder.resolve("config.yml"), main.saveToString());
        return files;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Commit only changed sections. Restore every modified file if a later   |
     * | operation fails.                                                       |
     * >------------------------------------------------------------------------<
     */
    public void write(YamlConfiguration next, YamlConfiguration before, boolean migration)
            throws Exception {
        for (String mode : Defaults.MODES)
            Files.createDirectories(folder.resolve("help").resolve(mode));
        Set<String> unchanged = new HashSet<>();
        if (before != null)
            for (String id : Schema.keys(next, "tutorials")) {
                String path = "tutorials." + id;
                if (equivalent(
                        next.getConfigurationSection(path), before.getConfigurationSection(path)))
                    unchanged.add(id);
            }
        Map<Path, String> old =
                before == null ? Collections.emptyMap() : documents(before, unchanged);
        Map<Path, String> desired = documents(next, unchanged);
        Map<Path, String> changes = new LinkedHashMap<>();
        LanguageFiles.changes(folder, next, before, changes);
        if (migration) {
            /*
             * <------------------------------------------------------------------------>
             * | Preserve shared files and their comments during legacy migration.      |
             * >------------------------------------------------------------------------<
             */
            Path main = folder.resolve("config.yml");
            if (Files.exists(main) && "split-v1".equals(load(main).getString("layout"))) {
                for (String path : LEGACY.values()) desired.remove(folder.resolve(path));
                Path handbook = folder.resolve("menus/handbook.yml");
                YamlConfiguration existing = load(handbook);
                boolean updated = false;
                for (String key :
                        Arrays.asList(
                                "npc.lesson", "view.lesson", "spect.lesson", "player-lesson")) {
                    String id = next.getString("handbook." + key);
                    if (id != null
                            && id.startsWith("docs_")
                            && !id.equals(existing.getString(key))) {
                        existing.set(key, id);
                        updated = true;
                    }
                }
                if (updated) changes.put(handbook, existing.saveToString());
            }
        }
        for (Map.Entry<Path, String> entry : desired.entrySet()) {
            Path path = entry.getKey();
            if (entry.getValue().equals(old.get(path))) continue;
            if ((migration || !old.containsKey(path))
                    && Files.exists(path)
                    && !path.equals(folder.resolve("config.yml")))
                throw new IOException("Refusing to overwrite " + path);
            changes.put(path, entry.getValue());
        }
        for (Path path : old.keySet()) if (!desired.containsKey(path)) changes.put(path, null);
        Map<Path, String> originals = new LinkedHashMap<>();
        try {
            for (Map.Entry<Path, String> change : changes.entrySet()) {
                Path path = change.getKey();
                if (Files.isSymbolicLink(path)) throw new IOException("Unexpected link " + path);
                String data =
                        Files.exists(path)
                                ? new String(Files.readAllBytes(path), StandardCharsets.UTF_8)
                                : null;
                if (Objects.equals(data, change.getValue())) continue;
                originals.put(path, data);
                replace(path, change.getValue());
            }
        } catch (Exception failure) {
            for (Map.Entry<Path, String> entry : originals.entrySet()) {
                try {
                    replace(entry.getKey(), entry.getValue());
                } catch (IOException error) {
                    failure.addSuppressed(error);
                }
            }
            throw failure;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Remove only paths belonging to a lesson explicitly deleted from the    |
     * | validated tree.                                                        |
     * >------------------------------------------------------------------------<
     */
    private static void replace(Path path, String value) throws IOException {
        if (value == null) Files.deleteIfExists(path);
        else Filesafe.save(path, value);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Compare ordered leaf values before serialization. Unchanged lessons    |
     * | never enter the write set or rollback log.                             |
     * >------------------------------------------------------------------------<
     */
    private static boolean equivalent(ConfigurationSection a, ConfigurationSection b) {
        if (a == null || b == null) return false;
        List<String> keys = new ArrayList<>(a.getKeys(false));
        if (!keys.equals(new ArrayList<>(b.getKeys(false)))) return false;
        for (String key : keys) {
            if (a.isConfigurationSection(key)) {
                if (!equivalent(a.getConfigurationSection(key), b.getConfigurationSection(key)))
                    return false;
            } else if (!Objects.equals(a.get(key), b.get(key))) return false;
        }
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Copy mutable leaves for edit isolation without decoding an entire YAML |
     * | snapshot on the server thread.                                         |
     * >------------------------------------------------------------------------<
     */
    static void detached(ConfigurationSection from, ConfigurationSection to) {
        if (from instanceof YamlConfiguration && to instanceof YamlConfiguration)
            ((YamlConfiguration) to)
                    .options()
                    .header(((YamlConfiguration) from).options().header());
        for (String k : from.getKeys(false)) {
            Object value = from.get(k);
            if (value instanceof ConfigurationSection)
                detached((ConfigurationSection) value, to.createSection(k));
            else if (value instanceof List) to.set(k, new ArrayList<>((List<?>) value));
            else if (value instanceof org.bukkit.inventory.ItemStack)
                to.set(k, ((org.bukkit.inventory.ItemStack) value).clone());
            else to.set(k, value);
        }
    }
}
