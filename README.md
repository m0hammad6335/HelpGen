# HelpGen 1.0.0

**[Documentation and 12-part course](docs/index.md)** · [Working YAML project](docs/learn/12-capstone.md) · [File map](docs/reference/settings.md)

Create Minecraft tutorials with spectator cameras, floating captions and walking NPCs. Manage them through commands, inventory menus and the generated YAML files.

[فارسی](README.fa.md) · [Commands](docs/reference/commands.md) · [Configuration and storage](docs/reference/settings.md) · [Java API](docs/develop/01-setup.md)

[100 features and limitations](docs/operations/features.md) · [Shared engine](docs/develop/05-platforms.md) · [Verification](docs/operations/verification.md)

## Start learning

Use `/tutorial use`. Players follow `docs_player` through the catalog, progress screen, settings and mailbox. Administrators with `helpgen.admin` can choose `/tutorial use npc`, `/tutorial use spect` or `/tutorial use view`. Follow each prompt in order. A lesson can check the command, the screen that opened, the button you clicked and the return to gameplay separately.

The examples are in English. Operators can switch the server interface with `/hg lang en` or `/hg lang fa`. Players choose authored caption translations independently with `/tutorial language fa`. See [language settings](docs/reference/language.md) and [ordered tasks](docs/reference/tasks.md).

Start with `/tutorial docs`. Select `npc`, `spect` or `view` as an administrator. The 59 chapters include three hands-on labs. The player route is `docs_player`. See [every chapter](docs/reference/examples.md). The fa interface uses Finglish.

## Upgrade an existing server

Stop the server and back up the plugin directory and external database. Replace the old plugin JAR with one 1.0.0 JAR. Schema 2 upgrades to schema 3. Single-file settings are split by section. Existing split installations keep their old `tutorials/` tree and `defaults/modes.yml`. After migration, edit `plugins/HelpGen/help/<mode>/<id>.yml` and `defaults/<mode>.yml`. The global settings remain in `config.yml`.

Existing lessons keep their IDs. The installer preserves custom routes and adds a suffix when a documentation ID is already in use. Check `menus/handbook.yml` and run `/hg validate`.

## New in 1.0.0

[Download the plugin JAR](https://github.com/m0hammad6335/HelpGen/releases/download/1.0.0/HelpGen-1.0.0.jar). The dashboard groups camera, text and NPC tools in a central row. [Menu settings](docs/reference/menus.md) control the frame, background, icon shine and automatic centering for each screen.

Use `/hg lab view` for a private authoring workspace. Tab completion shares choices with the [local Studio](docs/operations/integrations.md). Native text displays support [configurable lighting, panels and screen-relative placement](docs/reference/lesson.md). Keep a copy of the previous JAR and data for rollback.

## Build

Use JDK 21. Java sources target Java 8 bytecode and compile against Spigot API 1.16.5. Run the server with its required Java version.

| Build | Command | Installable plugin |
| --- | --- | --- |
| Gradle wrapper | `./gradlew clean build` or `gradlew.bat clean build` | `spigot/build/libs/HelpGen-1.0.0.jar` |
| Maven | `mvn clean verify` | `spigot/target/HelpGen-1.0.0.jar` |

Install one plugin JAR. Both builds embed the API and core. Use the separate API JAR as a compile-only dependency in other plugins. The API contains immutable lesson models, services, lifecycle signals and platform contracts. Core runs the shared timeline, camera track, objectives, templates, storage providers and reward rules. Spigot connects that engine to game objects, menus, integrations, commands and scheduling.

## Create an interactive lesson

Run `/hg template survival oak` to create a draft. Open `/hg timeline oak` to edit the introduction, guide and practice objective. Use `/hg view preview oak` and `/hg director jump practice` to inspect the last stage. Stop the preview, run `/hg validate oak`, then `/hg publish oak`. Players can launch it with `/tutorial oak`. The built-in survival preset asks the player to break an oak log.

## Compatibility

The code targets Spigot-compatible servers from 1.16.5. Warden falls back to Villager on old versions and in Peaceful. Exact scaling requires a scale attribute. Without it, small ageable entities use their baby model. Per-player entity hiding requires Player.hideEntity. On older servers other players may see guides. Camera sessions hide the scoreboard and Bukkit-registered keyed boss bars. Other plugins can display independent overlays. Corner labels use world positions relative to the camera, so placement varies with field of view.

Optional integrations include Citizens for player models and skins, Vault with an economy provider for money and PlaceholderAPI for external expansions. YAML and the sample lessons work independently of these plugins. PacketEvents enables optional private models. The region scheduler bridge is experimental. Use a disposable practice area for world edits. Grant `helpgen.admin` only to trusted operators who may already run console commands.

## Maintainer

Mohamad Nikkhah · m0hammad1 · [m0hammad6335](https://github.com/m0hammad6335) · [devwebs.ir](https://devwebs.ir) · 09392456335
