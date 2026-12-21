# Verification for 1.0.0

**HelpGen 1.0.0** · Operations · 04 / 4 · [Contents](../index.md)

Both builds passed the same 52 JVM tests, 34 in Core and 18 in Spigot. Both runs had zero failures, errors or skips. Run `gradle --offline test` or `mvn -o test` with the dependencies cached.

Layout checks cover administrator permissions, grid sizes from zero to 45, fixed navigation, custom slots and stable button IDs. The suite also checks four documentation lessons, schema upgrades, configuration migration, partial translations, task matching, per-caption NPC confirmation, recording speed and command suggestions. The admin course tests check the presence of a requirement in every chapter and simulate the dashboard command, the correct menu and the exit event in order.

The automated suite does not establish live behavior for the camera, label latency, NPC movement, inventory events, third-party plugins and server compatibility. The Paper checks under 3.1.0 apply only to the older build.

## Earlier Paper 1.21.4 checks

These results predate the dashboard redesign. The new visuals still need an in-game review.

The test server loaded the four courses. An automated client and a test plugin checked the Finglish interface, three author drafts, native View alignment, custom panel alpha, lighting, interpolation, course starts and reload. Chrome exercised numeric, choice and list editing, stage selection and storage options. The test plugin dispatched all 71 authoring-lab commands as an operator, including the three final validations. It did not simulate the entire sequence of menu clicks and quizzes. A burst of many synchronous edits in one tick still triggered a server lag warning. Space out bulk edits on a running server. Full 59-chapter playthroughs and visual comfort still need a human client.

## Earlier handbook checks

- Both clean builds completed with JDK 21. The tests are the same suite under both build tools.
- The full YAML drafts in chapters 3 and 12 and the compact library example passed the plugin’s configuration loader and schema checks in temporary directories.
- All five complete Java examples compiled together against the local API, Core and Spigot dependencies with Java 8 bytecode targeting. The console example reached its expected finish at tick 11.
- A local HTTP server served all 38 reader pages in Chrome. Checks covered chapter order, internal links, code blocks, search, section links and narrow-screen layout. The [manual checklist](verification.md#manual-server-checklist) covers behavior that needs a running game.

## Verification for 3.1.0

Gradle and Maven each passed the same 23 JUnit tests. TaskSequenceTest covers order, location, command arguments, missing inventory locations, changed checkpoint definitions, credit saturation and malformed targets.

A local Paper 1.21.4 test client and separate plugin passed 28 checks. These included opening the catalog and handbook, verifying all three courses and 15 new lesson starts, changing and clearing a task across reloads, dispatching a command event and completing a workshop with real chest and anvil inventories. Incorrect and premature actions did not advance the workshop. The command event was emitted by the test plugin. The test did not simulate the effects of another plugin's commands. The tests started each scenario and checked its active state. They did not play every course to the end or verify every visual effect.

A separate migration run used a copy of the prior server configuration. Manual checks exercised workflow execution, UI overrides, defaults applied at creation, rejected reloads with a negative radius, deleting and restoring a lesson, and reloading its ordered tasks. Manual checks and integration checks are separate from the automated JVM suite.

## Earlier verification for 3.0.0

## Repeatable JVM tests

Run `gradlew.bat clean build` on Windows or `./gradlew clean build` on Unix. Run `mvn clean verify` for Maven. Both builds use JDK 21 with Java 8 release targeting. Each ran the same 20 JUnit tests with no failures or skips. Results are in `core/build/reports/tests/test` and `core/target/surefire-reports`.

The tests cover timing and index validation, model immutability, graph selection, motion, reward policy, signal delivery, engine tick sequencing, pausing, timeout, cancellation inside callbacks, quiz restoration, preview isolation, camera cues, all ten presets, YAML copy conflicts and bounded history. The tests use no Minecraft server classes.

## Local integration run

The server check used an isolated Paper 1.21.4 instance, a separate Java consumer plugin and a local test client. The consumer compiled against the API artifact. The harness changes player inventory and settings and was kept off the user's normal server. The following counts are recorded results of that separate run.

| Checks | Coverage |
| --- | --- |
| 13 | External definition validation, lookup, start, pause, resume, speed, hooks, branch, checkpoint, ignored event, objective, progress and delete |
| 37 | Player catalog, admin help, wand, reward editor, spectator state, inventory, once-only delivery, hologram, NPC lifecycle, progress, persistence, editors, undo and redo, timeline, toolbox, hybrid transitions, quiz, command goal, virtual model, placeholders, icon, choice rewards, export and import, practice inventory |
| 4 | Start before disconnect, restored mode, saved cursor and remaining time after reconnect |

The final isolated migration copied and verified 17 records from YAML to a new SQLite database. Local engine runs covered YAML, SQLite, H2, HSQLDB and Derby. The loopback web form returned HTTP 200 on login and edit and confirmed a saved change. PacketEvents 2.9.4, PlaceholderAPI 2.11.6 and Skript 2.10.2 were present on the test server.

## Manual server checklist

1. Test on a backed-up local world with one copy of the plugin. Confirm the startup log lists docs_npc, docs_view, docs_spect and docs_player.
2. Run `/tutorial docs spect` from survival, test movement lock, exit and verify game mode, flight and location. Inspect `/tutorial docs view` and `/tutorial docs npc` from a second viewer.
3. Create a draft using `/hg template survival oak`, preview it, then use `/hg timeline oak` to change a caption and swap two stages. Check undo, redo and reload.
4. Enable a disposable item reward, finish a lesson twice and confirm a once-only grant. Fill the inventory first to check the mailbox.
5. Disconnect partway through a timed narration, reconnect and resume. Check elapsed time and the restored inventory after stopping practice.

Only the listed environment was exercised. Remote MySQL, MariaDB, PostgreSQL, SQL Server and Oracle services, proxy transfer, Folia region transitions, other server versions and all combinations of optional providers require separate deployment tests. Client aesthetics such as cinematic masks and smoothness need an in-game visual review.

---

[← Previous · HelpGen feature guide](features.md) · [Contents](../index.md) · [Next · Connect a Java plugin to HelpGen →](../develop/01-setup.md)
