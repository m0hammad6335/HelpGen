# Drive playback from game events

**HelpGen 1.0.0** · Java developers · 03 / 6 · [Contents](../index.md)

A session belongs to one player. Use its UUID for all service calls. A lesson definition describes what can happen, `PlaybackState` describes what is happening, and `PlayerProgress` summarizes what has been saved.

## Start and inspect

`api.start(id, "quarry_intro")` starts a normal run. The player must be online and free of any active or closing session. Spigot checks the global switch, lesson availability, `helpgen.use`, lesson permission, prerequisite completions, and cooldown. An event veto or initialization failure can also return `false`.

Use `api.playback().state(id)` for a HUD. Use `task(id)` when you need the current ordered requirement. A stage may still be playing captions, waiting on an objective, or awaiting input when the task optional is empty.

```java
package example.enrollment;

import ir.devwebs.helpgen.api.HelpGenApi;
import ir.devwebs.helpgen.api.model.Pose;
import ir.devwebs.helpgen.api.service.PlaybackService;
import java.util.UUID;

public final class QuarryProgress {
    public static String describe(HelpGenApi api, UUID id) {
        PlaybackService playback = api.playback();
        return playback.state(id).map(state -> {
            String detail = playback.task(id)
                .map(task -> task.hint() + " (" + task.completed()
                    + "/" + task.required() + ")")
                .orElse("No pending ordered task");
            return state.tutorial() + "/" + state.stage() + " - " + detail;
        }).orElse("Idle");
    }

    public static boolean onVirtualChestOpened(HelpGenApi api, UUID id, Pose chest) {
        return api.playback().signal(id, "open", "CHEST", 1, chest);
    }
}
```

## Credit an interaction

Imagine your plugin opens a virtual inventory that has no native block event. In your stage, define an ordered task and a second requirement.

```yaml
tasks:
  - 'open CHEST @ world 12 65 -8 => Open the supplies crate'
  - 'command /quarry return => Report back to the foreman'
```

Only use the second line if your plugin implements that command. The sample in [Connect a Java plugin](01-setup.md) handles starting a lesson. Extend its argument handling before using this exercise.

1. After verifying the player really opened the virtual crate, pass its block position to `onVirtualChestOpened`. For this example use `new Pose("world", 12, 65, -8, 0f, 0f)`.
2. Check `task(id)` again. It should now request the command. A command typed before opening the crate cannot satisfy the later requirement.
3. Enter `/quarry return`. The ordered command matcher trims whitespace, strips the initial slash, lowercases the command name and preserves argument case. Observing a command does not prove its handler succeeded. For a state change, credit a trusted event only after the operation succeeds.
4. Let the lesson finish normally. Check `api.completions(id, "quarry_intro")` after the save callback.

The four-argument `signal` overload works without coordinates. For a spatial rule pass the five-argument overload with a matching world and pose. Block rules floor coordinates. A `visit` rule uses a three-dimensional radius. A successful signal means an event was credited to a task or objective. Captions and other gates may still hold the stage.

Avoid sending a second signal for an event already observed by HelpGen. A duplicate could count twice or advance two similar tasks. Keep counts positive and derive them from trusted server events.

## Control an active run

| Goal | Call through `api.playback()` | Checks and consequences |
| --- | --- | --- |
| Pause | `pause(id)` | Requires an active unpaused run with `controls.pause` enabled. A listener can veto. |
| Continue | `resume(id)` | Unpauses after the pause event or launches a saved lesson for an online player if idle. |
| Change pace | `speed(id, 1.5)` | Session-only multiplier. Inactive returns false. Invalid active values throw. Recorded motion can keep real-time pacing. |
| Pick a displayed answer | `answer(id, 2)` | One-based choice. Inactive or invalid answers return false. |
| Request a save | `checkpointNow(id)` | Requires a non-preview run with `resume` enabled. Acknowledges the request, without waiting for durable storage. |
| End early | `api.stop(id)` on the root service | Removes an active session and triggers cleanup. Returns false if idle. This does not grant completion. |

## Interpret progress correctly

Fetch `api.playback().progress(id, "quarry_intro")` for a registered lesson. A first read may need storage access, so avoid reading it every tick. An unknown ID raises an exception. The percentage is based on the position of the active stage or saved checkpoint in the ordered list. In a two-stage lesson, the second stage gives 50% before completion. Branches may skip positions. Once any run has completed, the percentage is 100 even during a replay.

The checkpoint belongs to the requested tutorial. Pending rewards cover the player's mailbox across tutorials. The claimed flag cannot tell you whether every delivery reached the player's inventory.

**Checkpoint** — Pause during the first requirement and verify that a signal returns false. Resume, supply the matching event, then check `remaining()` on the next task or listen for stage completion.

---

[← Previous · Build, validate, and publish a tutorial](02-catalog.md) · [Contents](../index.md) · [Next · Subscribe to events and add extensions →](04-events.md)
