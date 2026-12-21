package ir.devwebs.helpgen.core.storage;

import java.io.File;
import java.sql.*;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | One single-server record per UUID, independent of the selected storage |
 * | engine.                                                                |
 * >------------------------------------------------------------------------<
 */
public abstract class ProgressStore implements ir.devwebs.helpgen.api.platform.RecordStore {
    enum Engine {
        YAML,
        SQLITE,
        H2,
        HSQLDB,
        DERBY,
        MYSQL,
        MARIADB,
        POSTGRESQL,
        SQLSERVER,
        ORACLE
    }

    /**
     * <------------------------------------------------------------------------>
     * | Open YAML by default or resolve a JDBC engine from the supplied        |
     * | properties.                                                            |
     * >------------------------------------------------------------------------<
     */
    public static ProgressStore open(File folder, Map<String, String> options) throws Exception {
        File data = new File(folder, "data");
        java.nio.file.Files.createDirectories(data.toPath());
        Engine engine =
                Engine.valueOf(options.getOrDefault("type", "yaml").toUpperCase(Locale.ROOT));
        if (engine == Engine.YAML) return new YamlStore(data.toPath());
        return new JdbcStore(folder, options, engine);
    }
}
