package ir.devwebs.helpgen.core.storage;

import java.io.File;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | UUID-keyed, atomic local records.                                      |
 * >------------------------------------------------------------------------<
 */
final class YamlStore extends ProgressStore {
    private final Path directory;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize YamlStore with directory.                                   |
     * >------------------------------------------------------------------------<
     */
    YamlStore(Path directory) {
        this.directory = directory;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Enumerate UUID records while ignoring unrelated files in the data      |
     * | directory.                                                             |
     * >------------------------------------------------------------------------<
     */
    public Set<UUID> ids() {
        Set<UUID> result = new HashSet<>();
        File[] files = directory.toFile().listFiles(file -> file.getName().endsWith(".yml"));
        if (files != null)
            for (File file : files) {
                try {
                    result.add(UUID.fromString(file.getName().replace(".yml", "")));
                } catch (IllegalArgumentException ignored) {
                }
            }
        return result;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return an empty record for players who have never joined.              |
     * >------------------------------------------------------------------------<
     */
    public String read(UUID id) throws Exception {
        Path file = directory.resolve(id + ".yml");
        if (!java.nio.file.Files.exists(file)) return "";
        return new String(
                java.nio.file.Files.readAllBytes(file), java.nio.charset.StandardCharsets.UTF_8);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Replace one UTF-8 YAML record atomically.                              |
     * >------------------------------------------------------------------------<
     */
    public void write(UUID id, String payload) throws Exception {
        Filesafe.save(directory.resolve(id + ".yml"), payload);
    }
}
