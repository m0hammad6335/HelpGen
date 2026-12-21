# Java API reference for 1.0.0

**HelpGen 1.0.0** · Java developers · 06 / 6 · [Contents](../index.md)

This index covers the public types in `ir.devwebs.helpgen.api` and its subpackages. Signatures use simple Java names. `UUID`, `List`, `Map`, `Set` and `Optional` come from `java.util`. `Predicate` comes from `java.util.function`. The Spigot service is obtained through the [Bukkit services manager](01-setup.md).

## HelpGenApi

| Method | Result |
| --- | --- |
| `TutorialService catalog()` | Read and edit tutorial definitions. |
| `PlaybackService playback()` | Control player sessions and inspect progress. |
| `Set<String> tutorials()` | Registered IDs, including disabled lessons and drafts. |
| `boolean start(UUID player, String tutorial)` | Attempt a standard run. False if unavailable, rejected or busy. |
| `boolean stop(UUID player)` | Stop the active run. False if idle. |
| `Optional<String> active(UUID player)` | Active lesson ID, including a paused run. |
| `int completions(UUID player, String tutorial)` | Recorded run count for this ID. |
| `AutoCloseable listen(Milestone type, Predicate<TutorialSignal> listener)` | Subscribe to one milestone. Return true to allow the operation. |
| `AutoCloseable onComplete(CompletionListener listener)` | Subscribe to committed completions. |
| `AutoCloseable register(String kind, String key, Extension extension)` | Register a named handler. The key must be unique within its kind. |

Two nested functional interfaces define the callbacks. Keep the returned handles and close them when unloading.

- `HelpGenApi.CompletionListener` defines `void completed(UUID player, String tutorial, int runs)`. The count includes the newly committed run.
- `HelpGenApi.Extension` defines `boolean apply(UUID player, String tutorial, String stage, String argument)`. Kinds are `objective`, `mode`, `action`, `animation` and `reward`. See [dispatch and cancellation rules](04-events.md).

## service.TutorialService

| Method | Contract |
| --- | --- |
| `Optional<Tutorial> find(String id)` | Read a definition. A missing valid ID yields empty. Invalid syntax can throw. |
| `List<String> validate(Tutorial lesson)` | Return validation messages without modifying the live catalog. Empty means the checks passed. |
| `void create(Tutorial lesson)` | Insert a validated new ID over server defaults. |
| `void patch(String id, Map<String, ?> settings)` | Change existing relative leaf paths such as `steps.dig.amount`. |
| `void publish(String id, boolean published)` | Pass true to publish or false to withdraw to draft. |
| `void delete(String id)` | Remove an existing tutorial. |

All four write methods declare `throws Exception`. Handle each failure independently. Validation and mutation are separate calls. See the [complete create and publish example](02-catalog.md).

## service.PlaybackService

| Method | Contract |
| --- | --- |
| `Optional<PlaybackState> state(UUID player)` | Empty when the player has no session. |
| `PlayerProgress progress(UUID player, String tutorial)` | Combine the registered lesson's run history, position, checkpoint, and mailbox count. |
| `boolean pause(UUID player)` | Pause an eligible playing session. |
| `boolean resume(UUID player)` | Unpause or attempt to resume a saved run. |
| `boolean speed(UUID player, double multiplier)` | Set a finite multiplier from 0.25 through 4. |
| `boolean signal(UUID player, String event, String target, int count)` | Credit a positive event count without a location. |
| `boolean signal(UUID player, String event, String target, int count, Pose at)` | Include the event position. The interface default delegates only when `at` is null. Spigot supports poses. |
| `Optional<TaskStatus> task(UUID player)` | Pending ordered task. The interface default is empty. Spigot provides live snapshots. |
| `boolean answer(UUID player, int option)` | Submit a one-based option. |
| `boolean checkpointNow(UUID player)` | Request checkpoint persistence for an eligible run. |

See [playback and signals](03-playback.md) for admission, return values and an event-bridging example.

## model.Tutorial and model.Mode

Construct a definition with `Tutorial(String id, Mode mode, List<Stage> stages)` or `Tutorial(String id, Mode mode, List<Stage> stages, Map<String, ?> settings)`. Settings default to an empty map. Pass strings, numbers, booleans or lists of strings. Represent nested keys with dotted paths.

| Accessor | Meaning |
| --- | --- |
| `String id()` | Tutorial ID |
| `Mode mode()` | Default presentation mode |
| `List<Stage> stages()` | Stages in route order |
| `Optional<Stage> stage(String id)` | First matching stage, empty if absent |
| `Map<String, Object> settings()` | Additional flattened values |

Use IDs matching `[a-z0-9_-]{1,40}`, one or more stages, and unique stage IDs within each lesson. Avoid reserved command words. The Spigot settings snapshot excludes the root mode and order, serialized reward items, step task lists, and nested caption and frame data. Use typed accessors for the corresponding model values.

`Mode` contains `SPECT`, `VIEW` and `NPC`. `String key()` returns `spect`, `view` or `npc`. `static Mode parse(String value)` accepts these names case-insensitively. Omit a stage mode to inherit. The YAML marker `inherit` is not an enum member.

## model.Stage and Stage.Builder

Call `static Stage.Builder builder(String id)` on `Stage`. Every builder operation except `Stage build()` returns the builder for chaining. Collections start empty and preserve insertion order.

| Builder operation | Stage accessor | Meaning |
| --- | --- | --- |
| `Stage.builder(String id)` | `String id()` | Start a new stage. |
| `location(String pose)` or `location(Pose pose)` | `String location()` | Destination. Default `here`. |
| `mode(Mode mode)` | `Optional<Mode> mode()` | Override the lesson's mode. |
| `caption(String text, String time)` or `caption(Caption caption)` | `List<Caption> captions()` | Append a timed message. |
| `frame(Keyframe frame)` | `List<Keyframe> frames()` | Append one incoming travel leg. |
| `task(String rule)` | `List<String> tasks()` | Append an ordered requirement. |
| `objective(String rule, int count)` | `String objective()` and `int amount()` | Set the objective and positive count. Defaults to empty and 1. |
| `next(String id)` | `String next()` | Explicit fallback link. Empty uses list order. |
| `branch(String target)` | `List<String> branches()` | Append a target in answer order, starting with option 1. |
| `build()` | Returns `Stage` | Capture the builder values. Validate the entire graph separately. |

## model.Caption, model.Keyframe and model.Pose

### Captions

`Caption(String text, String duration)` uses an empty translation map. `Caption(String text, String duration, Map<String, String> translations)` supplies localized lines. Read `String text()`, `String duration()` and `Map<String, String> translations()`.

`String localize(String locale)` lowercases the input and replaces hyphens with underscores. For `pt-BR`, lookup tries `pt_br`, then `pt`, then base text. Store lowercase normalized keys.

### Frames and durations

`Keyframe(Pose from, String duration)` defaults to inherited motion, zero hold, speed 1 and empty effect. The full constructor is `Keyframe(String location, String duration, String motion, String hold, double speed, String effect)`.

| Accessor | Allowed values or meaning |
| --- | --- |
| `String location()` | Starting pose of a travel leg |
| `String duration()` | Positive time for the leg |
| `String motion()` | `inherit` or an uppercase motion name below |
| `String hold()` | Additional pause, including `0s` |
| `double speed()` | Frame multiplier from 0.1 through 10 |
| `String effect()` | Platform effect string, empty for none |

Supported motion names in core are grouped by behavior.

| Family | Values |
| --- | --- |
| Direct and smooth | `LINEAR`, `HOLD`, `SMOOTH`, `SMOOTHER`, `STEP` |
| Acceleration | `QUAD_IN`, `QUAD_OUT`, `CUBIC_IN`, `CUBIC_OUT` |
| Curves | `SINE_IN`, `SINE_OUT`, `SINE_IN_OUT`, `EXPO_IN`, `EXPO_OUT`, `CIRC_IN`, `CIRC_OUT` |
| Spatial paths | `ARC_UP`, `ARC_DOWN`, `SWEEP_LEFT`, `SWEEP_RIGHT`, `WAVE`, `SPIRAL` |

Core durations use one to six digits, an optional decimal point and one to six fractional digits, then lowercase `s`. The maximum is `86400s`. The engine rounds upward to a whole logical tick at 20 ticks per second. Examples include `0.05s`, `0.5s` and `10s`. Captions and frame legs must have positive durations.

### Poses

`Pose(String world, double x, double y, double z, float yaw, float pitch)` requires a nonblank world and finite numeric values. Accessors are `String world()`, `double x()`, `double y()`, `double z()`, `float yaw()` and `float pitch()`.

- `String encode()` writes `world x y z yaw pitch` with spaces.
- `Pose relativeTo(Pose from, Pose to)` moves this pose by the offset from `from` to `to`, uses the destination world, and preserves this pose's yaw and pitch.

## model.PlaybackState, model.PlayerProgress and model.TaskStatus

These types describe snapshots. Constructing one does not update a server session. Use `PlaybackService` for mutations.

### PlaybackState

`PlaybackState(String tutorial, String stage, Mode mode, int ticks, int progress, double speed, boolean paused, boolean preview)`

| Accessors | Meaning |
| --- | --- |
| `String tutorial()`, `String stage()`, `Mode mode()` | Active lesson, stage and effective mode |
| `int elapsedTicks()`, `int objectiveProgress()` | Logical run age and objective progress counter |
| `double speed()`, `boolean paused()`, `boolean preview()` | Current pacing and flags |

### PlayerProgress

`PlayerProgress(int runs, int percent, long finished, int duration, boolean rewarded, String checkpoint, int pending)`

| Accessors | Meaning |
| --- | --- |
| `int completions()`, `int percent()` | Recorded completions and route percentage from 0 through 100 |
| `long lastFinishedMillis()`, `int lastDurationTicks()` | Last finish timestamp in epoch milliseconds and duration in logical ticks |
| `boolean rewarded()`, `int pendingRewards()` | Lesson claimed flag and player-wide pending reward count |
| `Optional<String> checkpoint()` | Saved stage ID, empty for a null checkpoint |

### TaskStatus

`TaskStatus(int position, int total, int completed, int required, String kind, String target, String hint, Pose location, double radius)`

| Accessors | Meaning |
| --- | --- |
| `int position()`, `int total()` | Current one-based task number and ordered task count |
| `int completed()`, `int required()`, `int remaining()` | Credited amount, positive goal, and difference. Completed must be at least zero and less than required. |
| `String kind()`, `String target()`, `String hint()` | Event kind, expected value, and displayed instruction |
| `Optional<Pose> location()`, `double radius()` | Optional event position and finite nonnegative radius. Positive radius requires a pose. |

## event.TutorialSignal and event.Milestone

`TutorialSignal(Milestone type, UUID player, PlaybackState state)` provides `Milestone type()`, `UUID player()` and `PlaybackState state()`. The enum values are `START`, `ENTER`, `OBJECTIVE`, `STAGE_COMPLETE`, `PAUSE`, `NPC_INTERACT`, `REWARD`, `FINISH` and `STOP`. Declaration order is independent of dispatch order. See [event timing and veto behavior](04-events.md).

## platform.PlaybackPort and platform.RecordStore

The [platform contract tables](05-platforms.md) cover every port method, callback order, default implementation, exception rule and storage guarantee. A portable implementation owns its scheduler, game-state restoration and persistence lifecycle.

---

[← Previous · Run the portable engine outside Spigot](05-platforms.md) · [Contents](../index.md) · [Next · راهنمای شروع HelpGen 1.0.0 →](../fa/start.md)
