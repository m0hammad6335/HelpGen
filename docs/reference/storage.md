# Player data and migration

**HelpGen 1.0.0** · Reference · 13 / 14 · [Contents](../index.md)

The catalog and player records have separate lifecycles. Back up both before changing a database or upgrading your server. Configure [database/storage.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/database/storage.yml) with these keys.

| Path | Default | Value and effect |
| --- | --- | --- |
| `storage.type` | `yaml` | One of the ten identifiers below. |
| `storage.url` | `''` | JDBC connection URL. Empty selects the local default where available. |
| `storage.user` | `''` | Database login. |
| `storage.password` | `''` | Database secret. Keep this file private. |
| `storage.driver` | `''` | Override the fully qualified JDBC driver class. |

## Storage engines

The default record is `plugins/HelpGen/data/<uuid>.yml`. SQL stores one serialized record per player in `hg_players`. Login prefetches records. Writes use an ordered queue. An uncached lookup, migration, configuration change or shutdown flush can block. Use one writer per UUID. Changing engines selects a different set of records. Back up the data and run `/hg database migrate yaml sqlite` during maintenance before switching from YAML to SQLite. Destination conflicts stop the copy. A verification failure can leave a partial copy. The source remains in place.

| storage.type | Driver or local default |
| --- | --- |
| yaml | Built-in files |
| sqlite | org.sqlite.JDBC, data/helpgen.db |
| h2 | org.h2.Driver, data/helpgen.mv.db |
| hsqldb | org.hsqldb.jdbc.JDBCDriver, data/helpgen |
| derby | org.apache.derby.jdbc.EmbeddedDriver, data/helpgen directory |
| mysql | com.mysql.cj.jdbc.Driver, jdbc:mysql://localhost:3306/helpgen |
| mariadb | org.mariadb.jdbc.Driver, jdbc:mariadb://localhost:3306/helpgen |
| postgresql | org.postgresql.Driver, jdbc:postgresql://localhost:5432/helpgen |
| sqlserver | com.microsoft.sqlserver.jdbc.SQLServerDriver, jdbc:sqlserver://localhost:1433;databaseName=helpgen |
| oracle | oracle.jdbc.OracleDriver, jdbc:oracle:thin:@//localhost:1521/FREEPDB1 |

For JDBC, put the driver and its required libraries in `plugins/HelpGen/drivers/` unless supplied by the server. Set storage.url, user and password before selecting a remote type. Keep driver empty to use the table default. Use the file for credentials to avoid command logs. The database user needs permission to create the table on first use and to select, insert and update rows. Leave url empty for local defaults.

## Migration checklist

1. Stop joins, let current sessions finish and make restorable copies of both stores. Record a known UUID’s completions, rewards and language.
2. Install the target driver and prepare destination credentials while retaining your current type. Restart to pick up new driver libraries.
3. Run `/hg database migrate yaml sqlite` with the correct source and target names. Supply the optional destination URL for remote engines. The migration reuses configured credentials and resets the driver override. Inspect the result before changing `type`. A nonempty destination needs review.
4. Choose the destination in `database/storage.yml`, reload and reconnect the test account. Compare the recorded data before reopening the server.
5. If verification fails, keep writes paused, switch back to the original type and inspect both copies. Preserve any newer records before retrying.

## Older layouts

On detection of a legacy tutorial configuration, HelpGen saves a timestamped backup and imports common stages, coordinate strings, messages, frames, paths and rewards. Guide ID collisions receive a -guide suffix. Review custom motion, style and permissions against the backup. Legacy player history requires separate migration.

The [file map](settings.md) covers the split-folder upgrade. Test a copied installation and inspect your own data before deleting obsolete files.

---

[← Previous · English string index](translations.md) · [Contents](../index.md) · [Next · Bundled lessons and course map →](examples.md)
