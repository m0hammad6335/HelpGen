# Stages, frames and captions

**HelpGen 1.0.0** · Reference · 06 / 14 · [Contents](../index.md)

A stage sits under `steps.<stage>` in a lesson file. Its global path begins with `tutorials.<id>.steps.<stage>`. New stages take defaults from [defaults/stage.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/defaults/stage.yml). Start with [arranging stages](../learn/04-stages.md) to create the surrounding lesson.

## A camera stop

This fragment flies from a keyframe to the destination over two seconds, then displays one caption. Replace the world and coordinates. A pose is `world x y z yaw pitch`. Use `here` for a relative location or capture your position in the editor. `@here` and `@target` are command shortcuts.

```yaml
steps:
  lookout:
    mode: spect
    loc: 'world 10 76 8 90 12'
    frames:
      '1':
        loc: 'world 2 72 8 90 5'
        time: 2s
        motion: ARC_UP
        speed: 1
        pause: 0s
        effect: ''
    texts:
      '1':
        message: '&bThe harbor is below you.'
        time: 4s
        lang:
          fa: '&bبندر زیر پای توست.'
```

## Indexed entries

Use consecutive, one-based keys for both maps. The time on frame 1 covers travel from frame 1 to frame 2, or to the stage destination when there is only one frame. The final frame always leads to `loc`. Captions appear in numeric order. Set the duration to `0s` **in the frame or text command** to delete and renumber entries. Stored durations must be positive.

| Path | Type and allowed values |
| --- | --- |
| `frames.N.loc` | Source pose of the segment. |
| `frames.N.time` | Positive [seconds](settings.md) such as `0.5s`. |
| `frames.N.motion` | `inherit` or one of the curves below. |
| `frames.N.speed` | Segment multiplier from 0.1 to 10. |
| `frames.N.pause` | Additional hold, including `0s`. |
| `frames.N.effect` | One [action](actions.md) or an empty string. |
| `texts.N.message` | Default formatted caption. |
| `texts.N.time` | Positive duration. Waiting for interaction can extend the stage. |
| `texts.N.lang.<id>` | Optional translation selected by the player. |

## Stage defaults

| Path | Default | Value and effect |
| --- | --- | --- |
| `loc` | `here` | Destination pose or here. NPC stages can inherit npc.spawn. |
| `motion` | `SMOOTH` | Default segment curve. See the table below. |
| `amplitude` | `1.5` | Curve displacement, 0–1,000. |
| `path` | `[]` | Ordered list of NPC route poses. |
| `texts.1.time` | `5s` | First caption duration. |
| `texts.1.message` | `&bWelcome, {player}! &fThis is {name}.` | First caption template. |
| `wait-radius` | `0` | Reach the destination within 0–1,000 blocks. Zero disables it. |
| `wait-click` | `false` | Require a right-click. |
| `npc-click` | `auto` | Quoted auto, true or false. Auto inherits npc.require-click. |
| `recorded` | `false` | Mark the frames as recorded for the NPC timing policy. |
| `mode` | `inherit` | inherit, view, spect or npc. |
| `camera-lock` | `auto` | Quoted auto, true or false. Override movement lock. |
| `allow-look` | `auto` | Quoted auto, true or false. Override camera rotation. |
| `track` | `''` | Empty, destination, npc, `player Steve`, `mob WARDEN`, `entity UUID` or `loc` followed by a pose. |
| `orbit` | `0` | Camera orbit radius, −1,000 to 1,000. |
| `orbit-speed` | `30` | Degrees per second, −3,600 to 3,600. |
| `orbit-height` | `1` | Vertical orbit offset, −1,000 to 1,000. |
| `zoom` | `0` | Zoom strength, 0–10. |
| `shake` | `0` | Camera shake strength, 0–5. |
| `transition` | `none` | none, flash, fade-in, fade-out or darkness. |
| `bars` | `false` | Cinema overlay using the resource pack. |
| `pointer` | `false` | Show a direction cue. |
| `highlight` | `false` | Mark the destination. |
| `tasks` | `[]` | List of [ordered requirements](tasks.md). |
| `task-hints` | `true` | Show prompts for pending tasks. |
| `objective` | `''` | Single objective expression. See [objectives](tasks.md). |
| `amount` | `1` | Required count, 1–2,147,483,647. |
| `deadline` | `0s` | Response window in seconds. Zero disables it. |
| `failure` | `retry` | retry, stop or an existing stage ID. |
| `question` | `''` | Quiz prompt. Empty for no question. |
| `answers` | `[]` | Up to 54 formatted answers. |
| `correct` | `0` | One-based correct answer. Zero accepts any answer. |
| `branches` | `[]` | Destination list indexed by answer. Use stage IDs or end. |
| `next` | `''` | Stage ID, end, or empty for normal order. |
| `actions.enter` | `[]` | Actions on entry. |
| `actions.finish` | `[]` | Actions on success. |
| `actions.fail` | `[]` | Actions on failure. |
| `reward-pool` | `''` | Named [pool](rewards.md) for this stage. |
| `npc-speaker` | `''` | Speaker text for the current stage. |
| `conditions` | `[]` | [Predicates](actions.md) governing this stage. |
| `server` | `''` | Destination server for a network transfer. |
| `extension` | `''` | Key and optional argument for a registered mode extension. |

## All 22 motion curves

| Choice | Result |
| --- | --- |
| `LINEAR` | Constant progress. |
| `HOLD` | Stay at the source until the cut. |
| `STEP` | Advance in eighths. |
| `SMOOTH`, `SMOOTHER` | Cubic or quintic easing at both ends. |
| `QUAD_IN`, `QUAD_OUT` | Quadratic acceleration or deceleration. |
| `CUBIC_IN`, `CUBIC_OUT` | Stronger cubic acceleration or deceleration. |
| `SINE_IN`, `SINE_OUT`, `SINE_IN_OUT` | Sinusoidal easing at the start, end or both. |
| `EXPO_IN`, `EXPO_OUT` | Concentrate movement near the end or beginning. |
| `CIRC_IN`, `CIRC_OUT` | Circular acceleration or deceleration. |
| `ARC_UP`, `ARC_DOWN` | Rise above or dip below the straight path. |
| `SWEEP_LEFT`, `SWEEP_RIGHT` | Offset the path sideways and return to the destination. |
| `WAVE` | Rise then dip over one cycle. |
| `SPIRAL` | Combine vertical and lateral movement for two shrinking and growing turns. |

Keep a clear route around solid blocks. Test both a full-effects run and a reduced-motion run. For interactive tasks, make sure the viewer can reach the target before adding a deadline.

---

[← Previous · Lesson settings](lesson.md) · [Contents](../index.md) · [Next · Ordered tasks and objectives →](tasks.md)
