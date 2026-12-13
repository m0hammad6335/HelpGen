# Server compatibility

HelpGen compiles against the Spigot 1.8.8 API and emits Java 8 bytecode. That is a compatibility baseline for the classes and API calls used at compile time. It is not proof that every feature can run on every server from 1.8.9 through 26.3.

## Why feature checks matter

The requested feature set crosses major API generations. For example, Warden entities and their appearance do not exist on 1.8.9, while features such as entity scale, per-player entity visibility, and modern boss-bar APIs were added much later. A server may also use Paper or another fork with extra APIs. HelpGen must check server capabilities and choose a graceful fallback rather than loading references to unavailable classes during plugin startup.

## Expected fallback policy

- An unavailable NPC type falls back to a configured entity supported by the server, or reports the missing capability before the session starts.
- A modern-only appearance setting such as entity scale is ignored with an administrator-visible notice on servers that do not expose it.
- If a boss bar is unavailable, tutorial text uses chat or another configured legacy display.
- If a per-player NPC cannot be created safely, the guide reports that private NPC display is unavailable and can use a non-NPC guide mode.
- Player state is restored after normal completion, `/tutorial leave`, `/help leave`, disconnect, plugin disable, or a failed startup whenever the server exposes the required state.

## Support matrix

| Server range | Build/API baseline | Core commands and YAML | View/spect camera | NPC types | Scale and private visibility |
| --- | --- | --- | --- | --- | --- |
| 1.8.9 | Compiled against 1.8.8 API | Intended baseline | Legacy movement/display only | Legacy entities | Not available through the base API |
| 1.9–1.19 | Compatibility requires runtime verification | Intended baseline | Feature-dependent | Version-dependent | Mostly version-dependent |
| 1.20+ through 26.3 | Compatibility requires runtime verification | Intended baseline | Modern API features where detected | Modern entity types where detected | Requires modern server API support |

This matrix describes the compatibility target, not a certification report. Record the exact server software, version, Java runtime, and tested features in release notes when a version is actually tested. A single Spigot 1.8.8 compile cannot certify every Paper/Spigot release or guarantee interoperability with forks.

## JavaScript and Bukkit plugins

Bukkit and Spigot load plugins through their Java plugin API. The deployable plugin therefore needs Java classes and `plugin.yml`. JavaScript can be used for external tooling or optional scripting if a JavaScript engine is deliberately added, but it cannot replace the Java plugin entry point in this project.
