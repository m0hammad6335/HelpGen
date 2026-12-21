# Subscribe to events and add extensions

**HelpGen 1.0.0** · Java developers · 04 / 6 · [Contents](../index.md)

Choose a hook based on when you need to act. To prevent a start, subscribe to `START`. To update a scoreboard after a recorded completion, use `onComplete`. To evaluate an external quest predicate, register an `objective` extension.

## Manage subscriptions

Create one instance of `QuarryHooks` in `onEnable` after resolving the API. Keep it in a field. Call `hooks.close()` in `onDisable` if initialization succeeded.

```java
package example.enrollment;

import ir.devwebs.helpgen.api.HelpGenApi;
import ir.devwebs.helpgen.api.event.Milestone;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.logging.Logger;

public final class QuarryHooks implements AutoCloseable {
    private final AutoCloseable gate;
    private final AutoCloseable completion;
    private final AutoCloseable extension;

    public QuarryHooks(HelpGenApi api, Predicate<UUID> inducted, Logger log) {
        extension = api.register("objective", "quarry_pass",
            (id, tutorial, stage, argument) -> inducted.test(id));
        gate = api.listen(Milestone.START, signal ->
            signal.state().preview()
            || !"deep_mine".equals(signal.state().tutorial())
            || inducted.test(signal.player()));
        completion = api.onComplete((id, tutorial, runs) -> {
            if ("quarry_intro".equals(tutorial)) {
                log.info(id + " completed induction. Total runs " + runs);
            }
        });
    }

    @Override
    public void close() throws Exception {
        try {
            completion.close();
        } finally {
            try {
                gate.close();
            } finally {
                extension.close();
            }
        }
    }
}
```

Construct it with `new QuarryHooks(api, inductedPlayers::contains, getLogger())` where `inductedPlayers` is your server-thread set of UUIDs. In this example your plugin maintains that set. Logging a completion leaves it unchanged. Catch and log any close failure from the Bukkit disable hook.

## Understand the lifecycle

The Spigot event classes below live in `ir.devwebs.helpgen.spigot.event`. They extend `TutorialEvent`, a cancellable Bukkit `PlayerEvent` with `getPlayer()`, `getTutorial()`, `getStage()`, `isCancelled()` and `setCancelled(boolean)`. Compiling against these concrete events requires the plugin JAR on the compile classpath. The portable `Milestone` enum and `TutorialSignal` ship in the API JAR.

| Milestone | Bukkit event | Meaning of a veto |
| --- | --- | --- |
| `START` | `TutorialStartEvent` | Reject admission before player-state capture |
| `ENTER` | `StageEnterEvent` | Abort stage entry after objective setup |
| `NPC_INTERACT` | `NpcInteractEvent` | Ignore this NPC interaction |
| `PAUSE` | `TutorialPauseEvent` | Block a pause toggle, including unpausing. Inspect the pre-toggle `paused()` value. |
| `OBJECTIVE` | `ObjectiveCompleteEvent` | Keep the objective gate closed. The check can run again. |
| `STAGE_COMPLETE` | `StageCompleteEvent` | Stop the session before stage finish actions |
| `STOP` | `TutorialStopEvent` | Cleanup still occurs. A portable false result cannot prevent it. |
| `FINISH` | `TutorialCompleteEvent` | Skip completion persistence for this run |
| `REWARD` | `RewardClaimEvent` | Skip the eligible completion reward reservation |

Bukkit fires first. Cancellation skips the portable dispatch at that point. Portable predicates run in registration order. A false result does not short-circuit the remaining predicates. Exceptions can interrupt the chain and cause the event to fail, so keep handlers short and catch expected failures.

**A successful run emits STOP before FINISH.** The session manager removes the session, performs cleanup and then considers a non-preview completion. `api.active(id)` may already be empty inside a finish listener. Read `signal.state()` for the session that fired the event. A preview or manual stop can also produce `STOP`.

After `FINISH` passes, HelpGen evaluates reward eligibility, commits the completion and any reservation, attempts delivery and completion actions for online players, then calls `CompletionListener.completed`. Use the callback's run count for your own deduplication. Delivery may still be pending.

## Register an extension point

`api.register(kind, key, handler)` binds a case-sensitive pair. The dispatcher splits the authored input at the first space. The first token identifies the key and the remainder is `argument`, or an empty string. A duplicate registration or unresolved invocation raises an error. Use distinct keys and avoid built-in action names.

| Kind | Where to reference it | Invocation example |
| --- | --- | --- |
| `objective` | Ordered task or objective rule, queried until satisfied | `custom quarry_pass` |
| `mode` | Stage `extension` string, invoked on entry | `quarry_camera east` |
| `action` | Fallback action verb in an actions list | `quarry_chime shift_end` |
| `animation` | Action with the `animation` verb | `animation quarry_sparks blue` |
| `reward` | Action with the `reward` verb | `reward quarry_stamp novice` |

The sample registers only `quarry_pass`. The other keys illustrate what separate handlers would receive. An objective's boolean is the completion condition. The other dispatch sites ignore the return value. The mode hook supplements one of the three base modes. Preview can execute visual hooks, so avoid economic effects there.

**Checkpoint** — Add `custom quarry_pass => Wait for induction` to a test stage. Confirm that the player waits while absent from your set, then advances when your plugin adds their UUID. Keep this predicate side-effect free because it may run repeatedly.

---

[← Previous · Drive playback from game events](03-playback.md) · [Contents](../index.md) · [Next · Run the portable engine outside Spigot →](05-platforms.md)
