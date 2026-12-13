# HelpGen

HelpGen is a Bukkit-family plugin for guided tutorials and player-specific in-game help. The project is currently in active development. This repository contains the plugin source, configuration defaults, build files, and usage documentation.

## The four guide modes

The requested modes are **view**, **spect**, and **npc**. HelpGen also includes **trail**, a particle guide that follows configurable waypoint routes between stops.

| Mode | Intended experience | Main controls |
| --- | --- | --- |
| `view` | Spectator camera attached to a configurable player, stage, or NPC-relative anchor | Anchor, front/side/overhead/orbit preset, offsets, facing, smoothing, and per-stage text |
| `spect` | Spectator camera tour | Camera frames, movement lock, stage order, on-screen text, skip and exit behavior |
| `npc` | A configurable guide character positioned around the player or at fixed places | Entity appearance, scale, name, pose, distance, facing, visibility, and dialogue |
| `trail` | A particle guide that follows a route and stops at guide stations | Waypoints, speed, wait distance, stop dialogue, continue rules, and blocked-path actions |

The exact set of appearance and camera options depends on the server API and version. A configuration option should be described as supported only when the running server provides it. Settings are intended to be editable from the in-game GUI, `/helpgen` commands, and YAML files.

## Requirements

- A Bukkit-compatible server with the plugin API available at runtime.
- Java 8 bytecode compatibility for the plugin. The server itself may require a newer Java runtime. Use the Java version required by the server distribution you install.
- Maven 3.9+ or Gradle 8+ to build from source.

The code compiles against the Spigot 1.8.8 API to preserve a low bytecode/API baseline. This does not guarantee every newer feature behaves identically on every server. Features such as Warden models, per-player entity visibility, boss bars, entity scale, and modern camera controls vary by server implementation and need version-aware runtime support. See [Compatibility](docs/COMPATIBILITY.md).

## Build

Build with Maven:

```powershell
cd HelpGen
mvn clean verify
```

Build with Gradle:

```powershell
cd HelpGen
.\gradlew.bat clean build
```

Both builds produce `HelpGen.jar` under `target/` or `build/libs/`. Install the jar in the server's `plugins` directory and restart the server.

Both build paths run the duration and camera-path regression tests. The Gradle wrapper downloads the pinned Gradle version on its first run.

## Player commands

- `/tutorial` starts the configured default tutorial.
- `/tutorial <name>` starts a named tutorial.
- `/tutorial leave` exits an active tutorial.
- `/tutorial claim` attempts to collect a pending reward.
- `/help` follows the configured empty-command behavior.
- `/help <guide>` starts a named guide.
- `/help leave` exits an active guide.

## Administrator commands

- `/helpgen` opens the main administration menu.
- `/helpgen help` opens the in-game command and usage guide.
- `/helpgen config` opens the settings interface.
- `/helpgen config get <path>` reads a setting.
- `/helpgen config set <path> <value>` updates a setting.
- `/helpgen config reload` validates and reloads the YAML configuration.
- `/helpgen scene editor [tutorial]` opens the tutorial editor.
- `/helpgen helper editor [guide]` opens the guide editor.

The complete command list and permission nodes are maintained in [Commands and permissions](docs/COMMANDS.md). Use `/helpgen help` on the server for the installed build's interactive help.

## Configuration

The plugin creates `plugins/HelpGen/config.yml` on its first start. Stage coordinates must be recorded in a loaded world before a tutorial or guide can run. Configure server locations in-game with the editor, or set a location in YAML as `world x y z yaw pitch`.

The shipped `mine` entries are examples. They need real locations from your server before they are runnable. Player session data is stored separately so configuration reloads do not overwrite pending state.

## Development

Source is under `src/main/java/ir/devwebs/helpgen`. Plugin metadata and default configuration live under `src/main/resources`. See [Architecture](docs/ARCHITECTURE.md) for the module responsibilities, [Compatibility](docs/COMPATIBILITY.md) for API limits, and [the Persian user guide](docs/راهنمای-فارسی.md) for an installation walkthrough.

CI runs both build systems and checks that the produced plugin uses Java 8 bytecode. To run a disposable Paper smoke test locally, use `python tools/smoke_paper.py --server <paper-install> --plugin target/HelpGen.jar --java <java-21>`. A Spigot smoke test is available with `python tools/smoke_spigot.py --server <spigot.jar> --eula <accepted-eula.txt> --plugin target/HelpGen.jar --java <java-8>`; it runs only against an accepted EULA file and keeps its temporary world outside the project.

## License

See [LICENSE](LICENSE) when present. Until a license file is added, all rights remain with the copyright holder.
