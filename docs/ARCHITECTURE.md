# Architecture

## Runtime flow

The plugin has a small runtime core organized under `ir.devwebs.helpgen`:

- `HelpGen` owns plugin lifecycle, command entry points, persistence, inventory interactions, and reward delivery.
- `Admin` parses management commands, validates configuration edits, and creates the route wand.
- `Sessions` owns per-player tutorial and guide sessions, camera movement, stage timing, guide movement, and restoration of player state.
- `Data` centralizes identifiers, seconds parsing, locations, motion interpolation, and common configuration helpers.

Each active session is keyed by player UUID. This prevents one player's stop, retry, or exit action from advancing another player's guide. Persistent player state belongs in `players.yml`; editable content belongs in `config.yml`.

## Resource layout

```text
src/main/java/ir/devwebs/helpgen/   Java plugin implementation
src/main/resources/plugin.yml       Bukkit metadata, commands, permissions
src/main/resources/config.yml       Default tutorial and guide content
docs/                               User, developer, and compatibility guides
tools/                              Local build and smoke-test utilities
```

## Extension boundaries

Keep YAML parsing and validation near the configuration model. Keep server API calls inside runtime services, with reflection or explicit compatibility adapters for newer APIs. GUI click handlers should invoke the same configuration operations as commands so all entry points persist and validate the same values. Every scheduled task and temporary entity must be tied to a player session and cleaned up when that session ends.

The code targets Java 8 source and bytecode. Newer Java language features must not be used in the plugin runtime unless the declared minimum runtime changes.

## Quality expectations

- Use one class per focused responsibility and descriptive method and field names.
- Add comments for server-version edge cases and non-obvious lifecycle behavior.
- Validate all user-entered IDs, numbers, durations, worlds, entity types, and list order before saving.
- Keep defaults usable on the oldest supported API, and gate version-specific options behind capability checks.
- Do not claim a mode or setting is supported until the server behavior is verified.
