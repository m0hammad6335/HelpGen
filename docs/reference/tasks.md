# Ordered tasks and objectives

**HelpGen 1.0.0** · Reference · 07 / 14 · [Contents](../index.md)

Use `tasks` to teach a sequence. Use `objective` for a single goal that can accumulate credit while the player follows that sequence. If both are present, **both must pass**. Put these keys in a [stage](stage.md). Choose a mode that allows the required interaction. For example, use a moving player's `view` stage for walking, mining and opening containers.

## Wait for an exact interaction

```yaml
task-hints: true
tasks:
  - 'visit world 12.5 64 -4.5 3 => Walk to the supply hut.'
  - 'open CHEST @ world 12 64 -5 => Open the marked chest.'
  - 'close CHEST @ world 12 64 -5 => Return to the game.'
  - '4 * inventory BREAD => Carry at least four loaves.'
```

Replace the world and positions with your own. The location suffix compares the event's block coordinates. Without it, any matching chest counts. To require an anvil instead, use `open ANVIL` and `close ANVIL`. For inventories without a physical location, omit the suffix.

### Task grammar

```text
[count * ]kind target[ @ world x y z][ => hint]
visit world x y z radius[ => hint]
```

- A count defaults to 1 and must be a positive integer. Put whitespace after `*` and on both sides of `@` and `=>`. Quote the whole rule in YAML.
- Each event applies only to the current task. Excess units do not carry to the next task. Actions performed out of order are ignored. Paused sessions receive no credit.
- World names can contain spaces and must match exactly for coordinates. Each coordinate has a maximum absolute value of 30,000,000. The `@` suffix takes integers. Visit coordinates may be fractional. The visit radius must be positive and at most 30,000,000 blocks.
- Task strings expand `{name}` to the lesson ID and `{author}` to the player's lowercase name with unsupported characters replaced by underscores. Hint text also receives [message formatting](actions.md). Omitting the hint displays the rule itself.
- `task-hints` defaults to `true`. Prompt templates can use `{index}`, `{size}`, `{task}`, `{count}` and `{required}`. Saved task position and partial credit resume only when the expanded task list still matches.

### Capture locations in game

```text
/hg view task port dock 1 visit @here 3
/hg view task port dock 2 open CHEST @target
/hg view task port dock 3 close CHEST @target
/hg view task port dock 4 4 * inventory BREAD
/hg view task port dock 4 clear
```

The [task editor](authoring.md) expands `@here` to your world and coordinates without facing angles. Point at the chest for both `@target` commands. The targeting distance defaults to 8 blocks (`editor.target-distance`). Write explicit coordinates in YAML. The final example removes the fourth task.

## Event and state reference

The following kinds work as tasks and objectives unless marked **tasks only**. Targets normally ignore case. Use the names supported by the running server's material, entity and inventory types. Only rows marked with `@` support a location suffix in a task.

| Example | What counts | Location |
| --- | --- | --- |
| `break OAK_LOG` | One successful block break | `@` block |
| `place TORCH` | One successful block placement | `@` block |
| `click LEVER` | Main-hand right-click on the matching block with block interaction allowed | `@` block |
| `kill ZOMBIE` | A death credited to the player as killer | `@` death block |
| `pickup COAL` | Number of items actually picked up, excluding the remainder | `@` dropped item |
| `craft STICK` | Recipe result amount per accepted crafting event | — |
| `open CHEST` | A non-HelpGen inventory of this type opens | `@` inventory |
| `close ANVIL` | A non-HelpGen inventory closes back to gameplay | `@` inventory |
| `menu home` | A HelpGen inventory with the given key opens | — |
| `button home 12` | Click View on the dashboard (stable ID 12) | — |
| `exit modes` | Leave that HelpGen menu and return to gameplay | — |
| `command hg menu` | Observe a non-cancelled player command before dispatch. See matching rules below. | — |
| `applied hg list` | An admin command returns successfully through the HelpGen player command handler | — |
| `inventory BREAD` | Check inventory for the required quantity of a matching item | — |
| `wear IRON_HELMET` | At least one equipped armor slot matches the material | — |
| `region spawn` | In the named WorldGuard region or a [coordinate box](actions.md) | — |
| `custom bridge is_ready` | Poll the registered `objective` extension named `bridge` with argument `is_ready` | — |
| `visit world 0 64 0 3` | **Tasks only.** Stand within the three-dimensional radius. Count must be 1. | Built in |
| `signal trade_finished` | **Tasks only.** An integration reports the event `signal` and target `trade_finished` through the playback API. | — |

Inventory, wear, region, visit and custom tasks are checked when the stage tests readiness. Use a count for `inventory`. For `wear`, `region` and `custom` a single successful check satisfies the entire count. Event listeners can already record actions while captions play.

## Teach a menu workflow

```yaml
tasks:
  - 'command hg menu => Type /hg menu.'
  - 'menu home => Wait for the administrator menu.'
  - 'exit home => Close it and return to the game.'
  - 'command hg menu => Open /hg menu again.'
  - 'button home 12 => Select View.'
  - 'menu modes => Inspect the lesson list.'
  - 'exit modes => Close the list.'
```

Use this example only for administrators. A task command compares the full line, ignores a leading slash, collapses whitespace and lowercases just the command label. Arguments retain case. `hg` and `helpgen` are distinct labels. For a command that must succeed, use `applied`. When an admin command opens a menu, the `menu` event can occur **before** `applied`. Use the order shown above to observe the initial command and the resulting menu.

Menu keys in 1.0.0 include `home`, `help`, `handbook`, `workflows`, `modes`, `languages`, `editor`, `list`, `studio`, `search`, `timeline`, `rewards`, `catalog`, `access`, `quiz`, `resume`, `skip`, `controls`, `suggestion`, `categories`, `progress` and `mailbox`. The administrator reward editor is `rewards`. Player reward claims use `mailbox`.

Button IDs run from 0 to 53 and must refer to an active button. The [centered layout](menus.md) can move an icon without changing its ID. Home uses 0 for command input, 4 for studio, 8 for operator language selection, 10 for Spect, 12 for View, 14 for NPC, 16 for settings, 20 for the player menu, 22 for help, 24 for reload and 26 for workflows.

`close` and `exit` wait one tick. The player must still be in the same session and task, back at the normal crafting or creative inventory. Opening a replacement screen cancels that pending exit. If a button opens a submenu, wait for `menu` on the destination instead.

## Add a goal, quiz or timeout

```yaml
objective: 'break STONE'
amount: 5
deadline: '60s'
failure: retry
question: 'What did you mine?'
answers: ['Stone', 'Sand']
correct: 1
branches: ['workshop', 'review']
```

Create the referenced stages before using this example. The quiz can appear as soon as the task list is complete, even if the single objective still needs credit. For a guaranteed mine-then-quiz sequence, move the mining requirement to `tasks` as `5 * break STONE` and remove `objective`.

- **Single objective.** The default is an empty string. Supply `kind target` and a separate `amount` from 1 to 2,147,483,647 (default 1). An empty event target accepts any value of that kind. Omit counts, location suffixes and hints inside `objective`. For `command` use only a label such as `command hg`, without the slash. `applied` still checks the full line. Matching event credit can be shared by [party members](player.md) on the same stage.
- **Timing.** `deadline: '0s'` disables the timer. The counter advances during readiness checks after movement and captions, once radius and click requirements allow those checks. It is measured in playback ticks. A wrong answer or expired deadline runs `actions.fail`, then `failure` retries the stage (`retry`), ends playback (`stop`) or jumps to a stage ID.
- **Answers.** Use up to 54 options. `correct: 0` accepts any answer. A positive value selects a one-based correct answer. In the example, choosing Sand triggers retry before the second branch runs. Use `correct: 0` to let both choices lead to their own stages.
- **Routing.** A matching `branches` entry takes priority over `next`. An empty target follows stage order. `end` finishes the lesson unless you created an actual stage named `end`.
- **Additional gates.** `wait-radius` accepts 0–1,000 blocks around the destination, with 0 disabling the check. `wait-click` requires a right-click. In NPC mode click the actual guide after movement stops. `npc-click` can override `npc.require-click` per stage. When active, each caption requires confirmation. These gates also prevent normal manual skips.

---

[← Previous · Stages, frames and captions](stage.md) · [Contents](../index.md) · [Next · Conditions and actions →](actions.md)
