# Install HelpGen 1.0.0

**HelpGen 1.0.0** · Course · 01 / 12 · [Contents](../index.md)

By the end of this course you will have built **Harbor Walk**, a guided tour that takes a player from a floating welcome to a camera shot, a walking guide and an interactive workshop. You can follow the course on a test server with a small open area, one chest and one anvil.

## Prepare a test server

1. Stop the server. If upgrading, save the old JAR, the entire `plugins/HelpGen/` directory and any external data store together.
2. Place one `HelpGen-1.0.0.jar` in `plugins/`. The Spigot distribution already includes Core and API.
3. Start the server using the Java version required by your server. Check the console for errors while HelpGen enables.
4. Sign in as an operator. Run `/hg help`, then `/hg menu`. Both should open inventories. Use a second account with ordinary permissions to test the player experience later.

### Building from a checkout

Use JDK 21 from the project root and pick one build. The plugin targets Java 8 bytecode and compiles against the Spigot 1.16.5 API. Available entity types, display effects and materials depend on your server.

| Build | Command | Install this output |
| --- | --- | --- |
| Gradle on Windows | `gradlew.bat clean build` | `spigot/build/libs/HelpGen-1.0.0.jar` |
| Gradle on Linux or macOS | `./gradlew clean build` | `spigot/build/libs/HelpGen-1.0.0.jar` |
| Maven | `mvn clean verify` | `spigot/target/HelpGen-1.0.0.jar` |

## Find the live files

Open `plugins/HelpGen/` on the running server. All file paths in this course are relative to that directory.

| Location | What you will edit |
| --- | --- |
| `config.yml` | Global settings |
| `defaults/view.yml`, `defaults/spect.yml`, `defaults/npc.yml` | Mode presets |
| `help/<mode>/<id>.yml` | One lesson per file |
| `menus/handbook.yml` | Lesson IDs used by the built-in training course |
| `data/` | Local progress when using the default YAML store |

On upgraded installations you may see older `tutorials/` files. Use the active `help/` tree for lesson edits. Keep the backup until you have tested an existing lesson and checked a returning player's progress.

**Checkpoint.** Run `/hg validate`. Resolve any errors before editing. If `/hg` is claimed by another plugin, try `/helpgen help`. If both commands are missing, check the startup log and installed JAR first.

---

[← Previous · HelpGen documentation](../index.md) · [Contents](../index.md) · [Next · Take a lesson as a player →](02-player.md)
