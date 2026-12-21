# Player commands

**HelpGen 1.0.0** · Reference · 01 / 14 · [Contents](../index.md)

Use `/tutorial docs` as an alias for `/tutorial use`. Run `/tutorial` in game with `helpgen.use`, granted to players by default. To try the built-in handbook, run `/tutorial use`. A typical player gets the lesson selected by `handbook.player-lesson` (default `docs_player`). Administrators get a mode picker and can use `/tutorial use view`, `/tutorial use npc` or `/tutorial use spect` directly. A player without `helpgen.admin` still gets the player lesson when adding a mode.

## Find a lesson

| Command | Result |
| --- | --- |
| `/tutorial`, `/tutorial menu` or `/tutorial list` | Open the player catalog. |
| `/tutorial <id>` | Launch an exact lesson ID, for example `/tutorial docs_player`. |
| `/tutorial categories` | Select a category from up to 54 distinct labels. |
| `/tutorial category <name>` | Match a category, ignoring case. Use the menu for labels containing spaces. |
| `/tutorial search <word>` | Match part of the lesson ID, ignoring case. The command reads one search token. |
| `/tutorial progress` | Browse visible lessons with progress, completion count, last duration and claim status. Click a book to start. |
| `/tutorial history` | Show the same list filtered to completed lessons. |
| `/tutorial assistant` | Summon the active NPC guide again, or start `settings.assistant` (default `docs_player`). |
| `/tutorial assistant dismiss` | Stop the active session, even if it is a different mode. |

The progress, history, category and search results show up to 45 enabled, visible, published lessons per page. A hidden menu entry can still launch by ID. If a launch fails, check `settings.enabled`, the lesson's `enabled` and `draft` flags, its stage order, `permission`, required prior completion (`requires`), `cooldown` since the last finish and [entry conditions](actions.md).

## Control playback

| Command | Effect |
| --- | --- |
| `/tutorial pause` | Freeze the playback clock when `controls.pause` is enabled. |
| `/tutorial resume` | Unpause the current session, or load the saved lesson if no session is active. |
| `/tutorial stop` | End the active run and clear the saved resume point for a normal run. |
| `/tutorial restart` | Stop and start the same lesson again. |
| `/tutorial back` or `/tutorial previous` | Jump to the preceding position in the lesson order. At the first stage, replay it. |
| `/tutorial intro` | Jump to the first position, regardless of its stage ID. |
| `/tutorial next` | Request a skip when permitted. |
| `/tutorial confirm` | Confirm a pending skip from `controls.confirm-skip`. |
| `/tutorial answer <number>` | Choose a quiz answer by its one-based position, e.g. `/tutorial answer 2`. |
| `/tutorial rewards` or `/tutorial choose` | Open the reward mailbox. |

`controls.skip` permits skipping ordinary timed stages. A stage with tasks, an objective, a question, a click requirement or a positive wait radius blocks manual skips in regular playback. Follow the prompt and let the stage advance. Skipping bypasses the stage payout and can finish a lesson on its last stage.

## Personal preferences

| Command | Saved setting |
| --- | --- |
| `/tutorial toggle` | Toggle the player's opt-out from automatic join playback. Manual starts remain available. |
| `/tutorial language <code>` | Save a caption language listed in `settings.languages`. The server interface language is controlled with [`/hg lang`](commands.md). |
| `/tutorial speed <multiplier>` | Save a speed from `0.25` through `4` and apply it immediately to the current session. Use `1` for normal speed. The lesson's `controls.speed` applies until a preference is saved. |
| `/tutorial access` | Toggle reduced sound, motion, shake or effects independently. The server's `accessibility` defaults apply before a personal choice. |

## Play together

1. The leader runs `/tutorial party invite Alex` with the exact name of another online player. The first invitation creates the leader's group.
2. Alex runs `/tutorial party accept`. A newer invitation replaces the pending invitation.
3. The leader runs `/tutorial party start <id>` for a lesson with `party: true`. Each online member starts an individual session and must qualify for the lesson.
4. Either player can run `/tutorial party leave`. If the leader leaves, the group disbands.

Shared objective credit applies to members of the same group playing the same lesson and stage. Each player still follows their own task sequence.

## Custom launch commands

An administrator can add `lessons` to `settings.aliases` to make `/lessons mine` forward to `/tutorial mine`. A lesson-specific command added with `/hg view command mine miningguide` makes `/miningguide` launch `mine` directly. Additional words on a direct alias are ignored. Both forms intercept player chat commands, so choose names that are free on your server.

All player subcommands in this page are reserved as lesson IDs, including `use`, `intro`, `previous` and `choose`. Stage names can still use `intro`.

---

[← Previous · Build and test a complete harbor tour](../learn/12-capstone.md) · [Contents](../index.md) · [Next · Administrator commands →](commands.md)
