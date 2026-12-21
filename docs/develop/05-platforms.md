# Run the portable engine outside Spigot

**HelpGen 1.0.0** · Java developers · 05 / 6 · [Contents](../index.md)

Use the API service when extending a running HelpGen server. Use the core engine when writing a simulator, a test harness, or a new platform adapter. This exercise runs the timeline in a terminal and needs no Minecraft classes.

## Assemble the modules

| Module | Responsibility |
| --- | --- |
| `helpgen-api` | Model objects, service contracts, event values, playback and storage ports |
| `helpgen-core` | Timeline, clock, routing, task rules, validation, progress changes, storage implementations |
| `spigot` | Player sessions, server events, menus, visual effects, configuration and game integrations |

From the checkout run `mvn -pl core -am install`. A standalone Maven application can then depend on `ir.devwebs:helpgen-core:1.0.0` with the normal compile scope. This pulls in the API. With Gradle, `./gradlew :api:jar :core:jar` produces the two module JARs. The example uses only those two JARs. Storage implementations may require additional dependencies and a database driver.

## Run a deterministic lesson

Save this as `ConsoleLesson.java` at the checkout root or adjust the paths below to your scratch directory.

```java
import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.api.platform.PlaybackPort;
import ir.devwebs.helpgen.core.playback.LessonRun;
import java.util.Collections;

public final class ConsoleLesson {
    public static void main(String[] args) throws Exception {
        Stage intro = Stage.builder("intro")
            .caption("Welcome to the quarry.", "0.5s")
            .build();
        Tutorial lesson = new Tutorial("demo", Mode.VIEW,
            Collections.singletonList(intro));

        PlaybackPort port = new PlaybackPort() {
            public void enter(Stage stage, Mode mode) {
                System.out.println(mode.key() + " / " + stage.id());
            }
            public boolean travel() { return false; }
            public void render(Caption line, boolean first, int elapsed, int duration) {
                if (first) System.out.println(line.text() + " [" + duration + " ticks]");
            }
            public boolean ready() { return true; }
            public int leave() { return 0; }
        };

        LessonRun run = new LessonRun(lesson, port, 1.0, 0, false);
        try {
            run.start();
            for (int i = 0; i < 40 && !run.complete(); i++) run.tick();
            if (!run.complete()) throw new AssertionError("Lesson stalled");
            System.out.println("Finished at tick " + run.age());
        } finally {
            run.stop();
        }
    }
}
```

With the Maven outputs on Windows PowerShell, compile and run the file.

```powershell
$cp = 'api/target/classes;core/target/classes'
javac -cp $cp ConsoleLesson.java
java -cp ".;$cp" ConsoleLesson
```

On Linux or macOS use `:` as the classpath separator.

```text
view / intro
Welcome to the quarry. [10 ticks]
Finished at tick 11
```

The first ten logical ticks display the line. The next tick checks readiness and resolves the outgoing link. This bounded loop is for tests. A live adapter schedules one `tick()` per platform tick and returns control to the server between calls.

## Implement PlaybackPort

The contract lives in `ir.devwebs.helpgen.api.platform`. Methods can throw `Exception` except `captionConfirmed` and `recordedMotion`. The host should stop the run and restore platform state if a hook fails.

| Method | Implement this behavior |
| --- | --- |
| `void enter(Stage stage, Mode mode)` | Prepare the resolved mode, travel path, objectives and visuals for each stage entry. |
| `void pulse(int age)` | Optional per-logical-tick work before travel. Defaults to no action. |
| `boolean travel()` | Return true while moving to consume this tick, false when caption playback may proceed. |
| `void render(Caption line, boolean first, int elapsed, int duration)` | Draw the current line. Use `first` for a new draw, including a restored caption. Redraws also occur while paused or waiting. |
| `boolean captionConfirmed()` | Defaults to true. Return false to hold an expired caption until the player acknowledges it. |
| `boolean ready()` | After the last caption, return true when all required actions are complete. The port owns these checks. |
| `int leave()` | Apply stage-exit behavior and return the one-based answer, or 0 for ordinary routing. |
| `void save()` | Optional autosave callback for non-preview runs. Defaults to no action. |
| `boolean recordedMotion()` | Defaults to false. True advances one logical frame each unpaused tick regardless of speed. |

## Manage LessonRun

`new LessonRun(lesson, port, speed, autosaveTicks, preview)` requires at least one stage. Speed ranges from 0.25 to 4. Set autosave to 0 to disable it. The `controls.timeout` setting defaults to `600s` and `0s` disables this timeout. The constructor does not perform complete lesson validation. Call `LessonValidator.validate(lesson)` from `ir.devwebs.helpgen.core.lesson` first when accepting authored data.

- Call `start()` once for a fresh run or `restore(stageId, age, line, elapsed)` to re-enter a stage and recover its caption cursor. Restore your own objective data as well.
- Use `pause(boolean)`, `paused()` and `clock().setSpeed(double)` to control pacing. `clock().speed()` returns the configured multiplier.
- Inspect `current()`, `number()`, `caption()`, `elapsed()` and `age()` for the current stage, one-based stage number, caption number (0 before the first), caption ticks and run ticks.
- `jump(id)` re-enters a stage. `advance(answer)` resolves a branch directly. These are explicit navigation operations and can bypass ordinary readiness checks.
- `seek(ticks)` restarts the current stage and simulates up to 12,000 ticks in preview only, stopping at a stage change.
- Track cancellation separately. `stop()` prevents further ticks. `complete()` describes reaching the end of the lesson. Clean up entities, user interfaces, camera position, and scheduled tasks on both paths.

## Implement RecordStore

`ir.devwebs.helpgen.api.platform.RecordStore` extends `AutoCloseable`. Every operation can throw `Exception`. Keep payloads opaque so a round trip preserves unknown fields.

| Method | Required behavior |
| --- | --- |
| `String read(UUID id)` | Return the stored payload verbatim, or the empty string for a missing player. |
| `void write(UUID id, String payload)` | Atomically replace one player's record. |
| `Set<UUID> ids()` | Enumerate known players for migration. |
| `void close()` | Release files, connections or pools. The default does nothing. |

A platform integrating this interface must wire its store into its own persistence layer. `HelpGenApi.register` handles authored extensions and provides no database registration mechanism.

**Checkpoint** — Make `ready()` return false until a simulated confirmation. Confirm the final line remains visible and the test reaches its bound when no confirmation arrives. Then release the gate and verify exactly one exit.

---

[← Previous · Subscribe to events and add extensions](04-events.md) · [Contents](../index.md) · [Next · Java API reference for 1.0.0 →](06-reference.md)
