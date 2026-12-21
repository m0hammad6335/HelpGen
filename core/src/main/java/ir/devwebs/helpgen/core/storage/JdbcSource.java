package ir.devwebs.helpgen.core.storage;

import java.sql.*;
import java.util.Properties;

/**
 * <------------------------------------------------------------------------>
 * | Adapts the isolated JDBC driver to a pool without registering it       |
 * | globally.                                                              |
 * >------------------------------------------------------------------------<
 */
final class JdbcSource implements javax.sql.DataSource {
    private final Driver driver;
    private final String url;
    private final Properties options;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize JdbcSource with driver, url, options.                       |
     * >------------------------------------------------------------------------<
     */
    JdbcSource(Driver driver, String url, Properties options) {
        this.driver = driver;
        this.url = url;
        this.options = options;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve get connection for jdbc source.                                |
     * >------------------------------------------------------------------------<
     */
    public Connection getConnection() throws SQLException {
        return driver.connect(url, options);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve get connection for jdbc source from user, password.            |
     * >------------------------------------------------------------------------<
     */
    public Connection getConnection(String user, String password) throws SQLException {
        Properties copy = new Properties();
        copy.putAll(options);
        copy.setProperty("user", user);
        copy.setProperty("password", password);
        return driver.connect(url, copy);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve get login timeout for jdbc source.                             |
     * >------------------------------------------------------------------------<
     */
    public int getLoginTimeout() {
        return DriverManager.getLoginTimeout();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Set login timeout using seconds in JdbcSource.                         |
     * >------------------------------------------------------------------------<
     */
    public void setLoginTimeout(int seconds) {
        DriverManager.setLoginTimeout(seconds);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve get log writer for jdbc source.                                |
     * >------------------------------------------------------------------------<
     */
    public java.io.PrintWriter getLogWriter() {
        return DriverManager.getLogWriter();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Set log writer using out in JdbcSource.                                |
     * >------------------------------------------------------------------------<
     */
    public void setLogWriter(java.io.PrintWriter out) {
        DriverManager.setLogWriter(out);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve get parent logger for jdbc source.                             |
     * >------------------------------------------------------------------------<
     */
    public java.util.logging.Logger getParentLogger() {
        return java.util.logging.Logger.getLogger("HelpGen");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check is wrapper for for jdbc source using type.                       |
     * >------------------------------------------------------------------------<
     */
    public boolean isWrapperFor(Class<?> type) {
        return type.isInstance(this);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve unwrap for jdbc source from type.                              |
     * >------------------------------------------------------------------------<
     */
    public <T> T unwrap(Class<T> type) throws SQLException {
        if (!type.isInstance(this)) throw new SQLException("Unsupported data source");
        return type.cast(this);
    }
}
