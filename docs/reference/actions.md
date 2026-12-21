# Conditions and actions

**HelpGen 1.0.0** · Reference · 08 / 14 · [Contents](../index.md)

Conditions decide whether a player qualifies. Actions run in sequence when a particular event occurs. Both use lists of strings with lowercase keywords. Separate the keyword from its arguments with a single space and quote each YAML string, especially a negated condition starting with `!`.

## A complete example

Merge these entries into a [lesson](lesson.md). In this example a player needs level 3 and a permission. A first-time visitor can receive bread. Repeat visitors still see the completion message.

```yaml
conditions:
  - 'permission ports.training'
  - 'level 3'
actions:
  start:
    - 'message &bWelcome to the docks, {player}.'
  complete:
    - 'title &aDock training complete'
reward:
  enabled: true
  conditions:
    - '!runs 1'
  items:
    '1': 'BREAD 4'
```

Test this with a regular player launch. Editor previews bypass lesson and stage entry conditions and suppress payouts. Reward eligibility is checked before the new completion is saved, so `!runs 1` checks for zero previous completions.

## Where each rule runs

| Relative path | Timing |
| --- | --- |
| Lesson `conditions` | Checked at session start. |
| Lesson `actions.start` | Run on a fresh start. Restoring a saved session skips this hook. |
| Stage `conditions` | Checked on entry before the new stage's objective state is initialized. A failed check blocks entry. Use [branches](tasks.md) to choose an alternate route. |
| Stage `actions.enter` | Run after objective setup. Skipped during restoration. |
| Frame `effect` | A single action string fired on the first tick of that segment. |
| Stage `actions.fail` | Run before the configured response to a wrong answer or deadline expiry. |
| Stage `actions.finish` | Run when the stage completes normally and its completion event is accepted, before the stage pool payout. |
| Lesson `actions.stop` | Run when an unfinished session with an initialized route stops. This includes interrupted runs and restarts. |
| Lesson `reward.conditions` | Additional eligibility checks for the configured completion reward. |
| Lesson `actions.complete` | Run for an online player after a successful completion is saved and any eligible reward is delivered. |

An action list is independent of `reward.enabled`, `reward.conditions` and the reward's claim limits. A grant in `actions.enter` can run again if the player revisits a stage. Put one-time rewards in the reward configuration. Test money and inventory changes using a separate test account.

## Condition vocabulary

All lines must pass. Evaluation stops on the first failed line. An empty list passes. Prefix an individual keyword with `!` to invert its result, for example `'!completed port'`. Arguments are literal. Use lowercase keywords exactly as shown.

| Condition | Test |
| --- | --- |
| `permission ports.training` | Player has the specified permission node. |
| `group builders` | Player has `group.builders`. This checks a permission node directly. |
| `level 3` | Current Minecraft level is at least the supplied integer. |
| `runs 2` | The current lesson has at least two recorded completions. |
| `completed port` | The named lesson has at least one recorded completion. |
| `choice 2` | The current recorded answer equals this one-based number. Zero means no answer yet. At stage entry this can still be the preceding stage's answer. |
| `world world_nether` | Current world name matches, ignoring case. |
| `region docks` | The current location belongs to this WorldGuard region. A named region without WorldGuard fails the check. |
| `region world,0,60,-10,20,90,10` | Inside a coordinate box, including its boundary. Use `world,x1,y1,z1,x2,y2,z2` without spaces around commas. The world name is exact and corner order is flexible. |
| `item BREAD 4` | The inventory contains at least the specified stack quantity. The items remain in the player's inventory. |
| `<extension-key> [arguments...]` | Invoke a registered `condition` handler and use its boolean result. |

## Action vocabulary

### Presentation

These actions can run in a preview. Use them to check timing without issuing rewards.

| Action | Effect |
| --- | --- |
| `message &aHello, {player}` | Send a formatted chat line to the participant. |
| `title &6Welcome` | Show a formatted title with an empty subtitle and 5/40/5 ticks of fade-in, stay and fade-out. |
| `sound minecraft:entity.player.levelup` | Play a sound key at the player using `playback.volume` and `playback.pitch`. Reduced sound suppresses it. |
| `particle END_ROD` | Spawn 15 particles one block above the player unless effects are reduced. Use a server-supported, case-sensitive Bukkit particle name that requires no extra data. |
| `emote wave` | Animate the current living NPC guide. See supported motions below. |
| `animation <key> [arguments...]` | Call a registered `animation` extension. |

Guide emotes include `point` (swing once), `wave` (swing twice, eight ticks apart), `offhand`, `sit`, `sleep` (player or villager) and `sneak` (player). Behavior depends on the guide entity. Emotes on the living guide do not animate a packet-only stand-in.

### Gameplay and rewards

The action dispatcher skips the following operations in preview.

| Action | Effect |
| --- | --- |
| `effect SPEED 5s` | Apply a Bukkit potion effect at amplifier 0 using a [duration in seconds](authoring.md). |
| `xp 20` | Give the integer number of experience points. |
| `money 12.5` | Give a positive finite amount using `reward.currency`. Vault needs a registered economy service. PlayerPoints takes whole points only. |
| `item BREAD 4` | Give one stack. Inventory overflow goes to the mailbox. |
| `pool supplies` | Roll each line in `pools.supplies` independently and give the resulting stacks. |
| `permission ports.access` | Grant a permission with LuckPerms. Add a LuckPerms duration, e.g. `permission ports.access 1h`, for a temporary grant. |
| `command say Welcome {player}` | Dispatch a server console command. An initial slash is optional. Only `{player}` and `{uuid}` are substituted. |
| `tutorial port` | Schedule a normal launch for the same player two server ticks later. Avoid loops between lessons. |
| `reward <key> [arguments...]` | Invoke a registered `reward` extension. |
| `<extension-key> [arguments...]` | Invoke a registered `action` handler for an otherwise unknown keyword. |

Console commands run with server authority. Restrict editing to trusted administrators. Inside `reward.commands` write the command itself, e.g. `'say Welcome {player}'`. Inside an action list include the `command` keyword. A custom `reward.currency` other than `vault` or `playerpoints` is itself a console command template accepting `{player}` and `{amount}`.

## Item and pool syntax

A standard item is `MATERIAL [count]`. The count defaults to 1 and must fit the item's maximum stack size. Use a non-air material that exists as an item. Hook-aware inputs such as `item` actions and conditions, inventory checks and pools also accept `ia:namespace:item_id` for ItemsAdder and `oraxen:item_id` for Oraxen when available. For a required inventory quantity in a task, use the task count, for example `4 * inventory BREAD`.

```yaml
pools:
  supplies:
    - '100 BREAD 4'
    - '25 TORCH 8'
```

Each chance is a percentage from 0 to 100. Both lines can succeed on the same roll. This example always grants bread and independently gives the player a one-in-four chance of receiving torches.

## Formatting and extensions

`message` and `title` use `{player}`, `{author}`, `{uuid}`, `{world}`, `{name}` (lesson ID), `{mode}`, `{step}` (position), `{total}` and `{runs}`. Use `&` color codes and `/n` for line breaks in chat. PlaceholderAPI tokens are resolved when the integration is active. These substitutions apply to formatted text, so keep IDs and numerical arguments literal elsewhere.

The extension registry looks up a handler by kind and key. For example, `animation sparkle blue` calls the `animation` handler `sparkle` with argument `blue`. [Custom objectives](tasks.md) use the `objective` kind and a stage's `extension` string invokes the `mode` kind. A missing handler raises an error at runtime. Check that the providing plugin has registered the exact key before publishing.

---

[← Previous · Ordered tasks and objectives](tasks.md) · [Contents](../index.md) · [Next · Rewards and delivery →](rewards.md)
