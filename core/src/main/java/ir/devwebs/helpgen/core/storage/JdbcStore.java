package ir.devwebs.helpgen.core.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.*;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Drivers may be supplied by the server or installed in HelpGen/drivers. |
 * >------------------------------------------------------------------------<
 */
final class JdbcStore extends ProgressStore {
    private final URLClassLoader loader;
    private final Driver driver;
    private final boolean embeddedDerby;
    private final String url;
    private final Properties credentials = new Properties();
    private Connection connection;
    private HikariDataSource pool;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize JdbcStore with folder, options, engine.                     |
     * >------------------------------------------------------------------------<
     */
    JdbcStore(File folder, Map<String, String> options, Engine engine) throws Exception {
        embeddedDerby = engine == Engine.DERBY && options.getOrDefault("url", "").isEmpty();
        String path = new File(folder, "data/helpgen").getAbsolutePath().replace('\\', '/');
        String defaultUrl = "";
        String driverName;
        String column = "TEXT";
        switch (engine) {
            case SQLITE:
                driverName = "org.sqlite.JDBC";
                defaultUrl = "jdbc:sqlite:" + path + ".db";
                break;
            case H2:
                driverName = "org.h2.Driver";
                defaultUrl = "jdbc:h2:file:" + path;
                column = "CLOB";
                break;
            case HSQLDB:
                driverName = "org.hsqldb.jdbc.JDBCDriver";
                defaultUrl = "jdbc:hsqldb:file:" + path + ";shutdown=true";
                column = "LONGVARCHAR";
                break;
            case DERBY:
                driverName = "org.apache.derby.jdbc.EmbeddedDriver";
                defaultUrl = "jdbc:derby:" + path + ";create=true";
                column = "CLOB";
                break;
            case MYSQL:
                driverName = "com.mysql.cj.jdbc.Driver";
                column = "LONGTEXT";
                break;
            case MARIADB:
                driverName = "org.mariadb.jdbc.Driver";
                column = "LONGTEXT";
                break;
            case POSTGRESQL:
                driverName = "org.postgresql.Driver";
                break;
            case SQLSERVER:
                driverName = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
                column = "NVARCHAR(MAX)";
                break;
            case ORACLE:
                driverName = "oracle.jdbc.OracleDriver";
                column = "CLOB";
                break;
            default:
                throw new IllegalArgumentException("Invalid SQL engine");
        }
        url = options.getOrDefault("url", "").isEmpty() ? defaultUrl : options.get("url");
        if (!url.startsWith("jdbc:"))
            throw new IllegalArgumentException("Set storage.url before changing storage.type");
        for (String key : Arrays.asList("user", "password")) {
            String value = options.getOrDefault(key, "");
            if (!value.isEmpty()) credentials.setProperty(key, value);
        }
        File[] jars =
                new File(folder, "drivers").listFiles(file -> file.getName().endsWith(".jar"));
        List<URL> urls = new ArrayList<>();
        if (jars != null) for (File jar : jars) urls.add(jar.toURI().toURL());
        loader = new URLClassLoader(urls.toArray(new URL[0]), getClass().getClassLoader());
        try {
            String override = options.getOrDefault("driver", "");
            driver =
                    (Driver)
                            Class.forName(override.isEmpty() ? driverName : override, true, loader)
                                    .getDeclaredConstructor()
                                    .newInstance();
            if (defaultUrl.isEmpty()) {
                HikariConfig config = new HikariConfig();
                config.setDataSource(new JdbcSource(driver, url, credentials));
                config.setMaximumPoolSize(3);
                config.setMinimumIdle(1);
                config.setConnectionTimeout(8000);
                pool = new HikariDataSource(config);
            }
            try (Statement query = db().createStatement()) {
                try (ResultSet ignored =
                        query.executeQuery("SELECT payload FROM hg_players WHERE 1=0")) {
                    /*
                     * <------------------------------------------------------------------------>
                     * | This schema probe also works on engines without CREATE IF NOT EXISTS.  |
                     * >------------------------------------------------------------------------<
                     */
                } catch (SQLException missing) {
                    query.executeUpdate(
                            "CREATE TABLE hg_players (player_id VARCHAR(36) PRIMARY KEY, payload "
                                    + column
                                    + " NOT NULL)");
                }
            }
        } catch (Exception failure) {
            close();
            throw failure;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reopen an invalid connection before issuing any statements.            |
     * >------------------------------------------------------------------------<
     */
    private Connection db() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(3)) {
            if (connection != null) connection.close();
            connection = pool == null ? driver.connect(url, credentials) : pool.getConnection();
            if (connection == null) throw new SQLException("Driver rejected JDBC URL");
        }
        return connection;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Enumerate player UUIDs for administrative migration.                   |
     * >------------------------------------------------------------------------<
     */
    public Set<UUID> ids() throws SQLException {
        Set<UUID> result = new HashSet<>();
        try (Statement statement = db().createStatement();
                ResultSet rows = statement.executeQuery("SELECT player_id FROM hg_players")) {
            while (rows.next()) result.add(UUID.fromString(rows.getString(1)));
        }
        return result;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Fetch one record with a bound UUID parameter.                          |
     * >------------------------------------------------------------------------<
     */
    public String read(UUID id) throws SQLException {
        try (PreparedStatement query =
                db().prepareStatement("SELECT payload FROM hg_players WHERE player_id=?")) {
            query.setString(1, id.toString());
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? rows.getString(1) : "";
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Commit an update or insert as one transaction and roll back on         |
     * | failure.                                                               |
     * >------------------------------------------------------------------------<
     */
    public void write(UUID id, String payload) throws SQLException {
        Connection db = db();
        db.setAutoCommit(false);
        try (PreparedStatement update =
                        db.prepareStatement("UPDATE hg_players SET payload=? WHERE player_id=?");
                PreparedStatement insert =
                        db.prepareStatement(
                                "INSERT INTO hg_players (payload,player_id) VALUES (?,?)")) {
            update.setString(1, payload);
            update.setString(2, id.toString());
            if (update.executeUpdate() == 0) {
                insert.setString(1, payload);
                insert.setString(2, id.toString());
                insert.executeUpdate();
            }
            db.commit();
        } catch (SQLException failure) {
            db.rollback();
            throw failure;
        } finally {
            db.setAutoCommit(true);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Release pooled resources and explicitly shut down embedded Derby.      |
     * >------------------------------------------------------------------------<
     */
    public void close() throws Exception {
        try {
            if (connection != null) {
                connection.close();
                /*
                 * <------------------------------------------------------------------------>
                 * | Derby keeps its file lock until an explicit database shutdown.         |
                 * >------------------------------------------------------------------------<
                 */
                if (embeddedDerby) {
                    try {
                        driver.connect(url.replace(";create=true", ";shutdown=true"), credentials);
                    } catch (SQLException result) {
                        if (!"08006".equals(result.getSQLState())) throw result;
                    }
                }
            }
        } finally {
            if (pool != null) pool.close();
            loader.close();
        }
    }
}
