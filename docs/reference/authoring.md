# Lesson authoring commands

**HelpGen 1.0.0** · Reference · 03 / 14 · [Contents](../index.md)

Pick a lesson mode with `/hg spect`, `/hg view` or `/hg npc`. Each opens its own lesson browser. Every command in the first two tables follows `/hg <mode>`. Use the **lesson's** mode even when an individual stage overrides the renderer.

Lesson, stage and command identifiers use 1–40 lowercase letters, digits, underscores or hyphens. Lesson IDs are unique across modes. Avoid the reserved words in [player commands](player.md). Choose a test ID that does not already exist.

## Build a first draft

```text
/hg view create port
/hg draft port
/hg view text port intro 1 4s Welcome, {player}. Walk to the dock.
/hg view add port dock 2
/hg view text port dock 1 5s Open the supply chest.
/hg view task port dock 1 open CHEST
/hg validate port
/hg view preview port
```

Open a chest during the second stage. If you need a specific chest, look directly at it and replace the rule with `/hg view task port dock 1 open CHEST @target`. Test again before running `/hg publish port`. See [task syntax](tasks.md) for precise event matching.

| After `/hg <mode>` | Behavior |
| --- | --- |
| `create <id>` | Create a lesson with an `intro` stage using the current presets. Run `/hg draft <id>` to hide work in progress. |
| `editor <id>` | Browse all [lesson fields](lesson.md). |
| `info <id> [stage]` | Print leaf values for a lesson or stage. Players also receive clickable editor, preview and reward shortcuts. |
| `set <id> <field> <value...>` | Set a path relative to the lesson, e.g. `/hg npc set guide npc.spawn @here`. Uses the [configuration value rules](commands.md). |
| `command <id> <alias>` | Append a unique launch alias without a slash. Remove it by index with `/hg config remove tutorials.<id>.commands <n>`. |
| `preview <id>` | Play privately as an editor, including drafts. Preview bypasses normal entry conditions and payouts. Test access and rewards in a regular run too. |
| `reward <id> [field value...]` | Open the reward menu or set a field relative to `reward`. |
| `delete <id>` | Remove the entire lesson immediately. Export it first if you need a portable copy. |

## Stages, timing and locations

| After `/hg <mode>` | Behavior |
| --- | --- |
| `add <id> <stage> [n]` | Append a unique stage. If supplied, `n` must be the next position. |
| `remove <id> <stage> [n]` | Delete the stage. An optional index must match its current position. Review branch references first. |
| `swap <id> <stage> <n>` | Exchange positions with the stage currently at `n`. |
| `loc <id> <stage> [pose]` | Set the destination. Omit the pose to capture your current view. |
| `frame <id> <stage> <n> <duration> [pose]` | Write a movement keyframe, capturing your view if omitted. Its duration covers travel toward the next frame or final location. |
| `text <id> <stage> <n> <duration> <message...>` | Add or replace one timed caption. |
| `task <id> <stage> <n> <rule...>` | Add or replace one ordered requirement. Use `clear` in place of the rule to delete it. |
| `path <id> <stage> <point>` | Append an NPC waypoint using a pose or `@here`. Use `undo` to remove the last point or `clear` to remove all. |
| `wand <id> <stage>` | Receive a linked blaze rod. Left-click a block with the main hand to add a centered point one block above it. Sneak and left-click to undo. |
| `record <id> <operation> [stage]` | Capture a movement track using `start`, `stop` and `save`. |

**Positions** start at 1 without gaps. Reuse an existing caption, task or frame index to replace it. Delete a caption or frame using `0s` with no further arguments. Remaining entries shift down automatically.

**Durations** use seconds with a lowercase `s`, up to six digits before and six after the decimal point. Examples include `0.5s`, `3s` and the maximum `86400s`. A positive duration rounds up to the next whole tick at 20 ticks per second.

**A pose** is `world x y z yaw pitch`. Supply absolute numbers, for example `world 14.5 68 -8.5 90 12`. Use `here` for a position resolved during playback. To save the editor's location now, omit the pose on `loc` or `frame`. The separate `path` command requires a point. Use it on the departing NPC stage to guide travel toward the following stage.

```text
/hg spect frame main intro 1 1.5s world 0 90 0 45 15
/hg spect frame main intro 2 2s world 8 82 0 90 25
/hg spect loc main intro world 15 75 4 120 10
/hg spect frame main intro 2 0s
```

After the deletion, the first frame leads directly to the destination. Edit easing, pauses and other [stage settings](stage.md) with `set`, for example `/hg spect set main steps.intro.frames.1.motion LINEAR`.

## Record a walk

Stand at the starting point. Run `/hg npc record guide start`, walk the route, then run `/hg npc record guide stop`. Save with `/hg npc record guide save intro`. Use your actual lesson and destination stage names. The stage defaults to `intro` at save time.

One take is held per editor. Starting a new take replaces the unsaved one. Defaults sample every 4 ticks and stop at 1,500 samples (`editor.recording-interval` and `editor.recording-max-samples`). Save requires two or more samples. It replaces that stage's frames with linear segments, marks it `recorded` and uses the final sample as `loc`. This is separate from the waypoint list.

## Configure a payout

```text
/hg view reward port items.1 BREAD 4
/hg view reward port items.2 hand
/hg view reward port enabled true
```

`hand` copies the main-hand stack with its metadata. Plain items take a material and optional count (default 1, maximum the item's stack size). Use `clear` to erase a slot. The reward GUI shows 18 slots per page, with controls for activation, money and all other reward fields. Right-click a reward to remove it.

## Studio tools

These commands start directly with `/hg`.

| Command | Result |
| --- | --- |
| `/hg template <type> <new-id>` | Create a draft with a spectator introduction, an NPC guide and a practice stage. |
| `/hg timeline <id>` | Show five stages per page. Left-click two books to swap them or right-click one to edit. Use the eye to preview from that stage. |
| `/hg toolbox <id> [stage]` | Give stage editing tools. Reserve nine inventory slots. The default stage is `intro`. |
| `/hg pathpreview <id> [stage]` | Draw route samples and waypoints using end-rod particles for the sender. Defaults to `intro`. |
| `/hg skin <alias> <profile>` | Set `skins.<alias>` to a profile name. |
| `/hg draft <id>` | Hide a lesson from ordinary launches. |
| `/hg publish <id>` | Validate, clear the draft flag and increment `revision`. The separate `enabled` flag is preserved. |

Template choices and their practice goals are `survival` (break an oak log), `skyblock` (`/is`), `skymine` (break five stone blocks), `prison` (hold coal), `factions` (`/f`), `bedwars` (place white wool), `rpg` (kill a zombie), `lobby` (`/server`), `oneblock` (break dirt) and `smp` (craft a crafting table). Adapt external commands to those available on your server.

### Direct a preview

Start with `/hg <mode> preview <id>`. Follow `/hg director` with one operation.

| Operation | Effect |
| --- | --- |
| `jump <stage>` or `back` | Go to a named stage or the preceding position. |
| `seek <duration>` | Replay up to the requested point in the stage, at most `600s`. |
| `speed <multiplier>` | Change the preview clock within `0.25`–`4`. |
| `live` | Refresh the running preview from the current configuration. |
| `pause`, `resume`, `next` or `stop` | Use session controls. Preview allows skipping a gated stage. |

### Copy, move and share content

| Command | Result |
| --- | --- |
| `/hg duplicate <id> <new-id>` | Make a draft copy under an unused name. |
| `/hg copy <source>` | Snapshot a lesson or section into the sender's clipboard. |
| `/hg paste <target>` | Copy to a corresponding destination section. Existing content can be overwritten. Pasting a new stage appends it to the order. |
| `/hg export <id>` | Write `plugins/HelpGen/exports/<id>.yml` with a top-level `value` section. |
| `/hg import <file-id> [new-id] [here]` | Read the exported file by stem. The target must be unused and defaults to the file ID. |

For a single stage, run `/hg copy port.steps.dock` followed by `/hg paste port.steps.pier`. Whole lessons copied by paste, duplicate or import become drafts with empty command aliases.

To relocate a build, stand at the intended starting position and run `/hg import port newport here`. The first fixed stage location anchors the translation, falling back to NPC spawn or a fixed sub-location. The importer shifts absolute locations, path points, NPC spawn and `loc` tracking targets into the destination world. Review coordinates embedded in task strings separately. Relative `here` values remain relative.

---

[← Previous · Administrator commands](commands.md) · [Contents](../index.md) · [Next · Configuration map →](settings.md)
