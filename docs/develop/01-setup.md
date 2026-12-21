# Connect a Java plugin to HelpGen

**HelpGen 1.0.0** · Java developers · 01 / 6 · [Contents](../index.md)

Build a small Spigot plugin that opens the bundled `mine` lesson with `/quarry`. By the end of the developer track you will also be able to publish a lesson, drive it from game events, subscribe to completion, and run a portable lesson without a Minecraft server.

## Choose a dependency

HelpGen 1.0.0 ships its Java API inside the server plugin. Put the **HelpGen plugin JAR** in `plugins/` alongside your own plugin. Keep the API on your compile classpath only. Bundling a second copy can cause service lookup to fail because class identity includes the class loader.

Both recipes assume your consumer already compiles against Bukkit or Spigot. HelpGen itself uses `org.spigotmc:spigot-api:1.16.5-R0.1-SNAPSHOT` for its Spigot compile classpath.

### Maven

From the checkout at version 1.0.0, install the parent and API locally.

```sh
mvn -pl api -am install
```

Add this inside the consumer's `<dependencies>`. A clean CI worker also needs the local install or a copy in your organization's artifact repository.

```xml
<dependency>
  <groupId>ir.devwebs</groupId>
  <artifactId>helpgen-api</artifactId>
  <version>1.0.0</version>
  <scope>provided</scope>
</dependency>
```

### Gradle

Run `./gradlew :api:jar` or `.\gradlew.bat :api:jar` at the HelpGen root. Copy `api/build/libs/helpgen-api-1.0.0.jar` into your consumer's `libs/` directory. In Groovy `build.gradle` add the file dependency.

```groovy
dependencies {
    compileOnly files('libs/helpgen-api-1.0.0.jar')
}
```

## Declare load order

Create `src/main/resources/plugin.yml` in the consumer. A hard dependency ensures HelpGen can register its service before your `onEnable` runs.

```yaml
name: QuarryGuide
version: '1.0.0'
main: example.enrollment.QuarryPlugin
api-version: '1.16'
depend: [HelpGen]
commands:
  quarry:
    description: Start the mine lesson
    usage: /quarry
```

## Start a lesson

Save this as `src/main/java/example/enrollment/QuarryPlugin.java`.

```java
package example.enrollment;

import ir.devwebs.helpgen.api.HelpGenApi;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class QuarryPlugin extends JavaPlugin {
    private HelpGenApi api;

    @Override
    public void onEnable() {
        api = Bukkit.getServicesManager().load(HelpGenApi.class);
        if (api == null) {
            getLogger().severe("HelpGen service unavailable");
            Bukkit.getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd,
                             String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Run this command in game.");
            return true;
        }
        Player player = (Player) sender;
        if (!api.start(player.getUniqueId(), "mine")) {
            player.sendMessage("Could not start mine. Check access and active lessons.");
        }
        return true;
    }
}
```

Build your plugin and start a test server with both JARs. Confirm `/tutorial mine` works, finish or stop that run, then enter `/quarry`. Both entry points should open the same lesson. If you removed the sample, substitute the ID of an enabled, published tutorial.

## Ownership and threading

- Run the Spigot service on the server thread. Schedule calls from asynchronous database or HTTP callbacks with `Bukkit.getScheduler().runTask(plugin, runnable)`.
- HelpGen owns the service, live sessions, and storage. Your plugin owns the subscriptions and extension handles it creates. [Close those handles on disable](04-events.md).
- Treat returned data as snapshots. Fetch the next state when an event arrives or a value needs refreshing.
- Keep optional integrations in a separate class loaded only when HelpGen is present. A `softdepend` declaration alone cannot resolve missing API classes.

**Checkpoint** — If service lookup works but starting fails, inspect `api.tutorials()` and `api.active(playerId)`. An ID in the catalog proves that a definition exists. Publishing, access rules, and session admission still apply.

---

[← Previous · Verification for 1.0.0](../operations/verification.md) · [Contents](../index.md) · [Next · Build, validate, and publish a tutorial →](02-catalog.md)
