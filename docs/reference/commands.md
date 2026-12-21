# Administrator commands

**HelpGen 1.0.0** · Reference · 02 / 14 · [Contents](../index.md)

Use `/hg` or `/helpgen` with `helpgen.admin` (operators by default). You can run most text commands from the console. Menus, inventory tools, previews and capturing a location require an in-game player. Switching the server language also checks operator status.

| Goal | Start here |
| --- | --- |
| Play a lesson or manage progress | [Player commands](player.md) |
| Create, edit, copy or publish lessons | [Authoring commands](authoring.md) |
| Change a global option | [Settings](settings.md) |
| Require player interaction | [Tasks and objectives](tasks.md) |
| Trigger an effect | [Actions and conditions](actions.md) |

Use lowercase subcommands. Replace `<required>` arguments, omit `[optional]` ones when unnecessary, and type the remaining words for `<value...>`. Do not type the brackets. A final `[enter]` completion means the command is ready to run. Use Tab for available IDs and argument hints.

## Value completion

Type a trailing space and press Tab after a setting path. Try /hg npc set docs_npc npc.type followed by a space. The list includes supported living actors, PLAYER and WARDEN. The same choices apply to /hg config set help.npc.docs_npc.npc.type. Filter long lists by typing the first letters. For View, try view.anchor, view.alignment and view.background-color. Save receipts identify the affected key, stage or entry. Connection details stay hidden.

## Personal labs

`/hg lab <view|spect|npc>` creates a two-stage author-owned draft or reopens the existing matching workspace. [Play the 59 chapters](examples.md). Examples using the lesson ID `mine` assume you created a lesson with that name.

## Navigate and inspect

| Command | Result |
| --- | --- |
| `/hg` or `/hg menu` | Open the administrator home. |
| `/hg help` | Browse command examples. Console receives the configured `handbook.commands` list. |
| `/hg list` | Print lesson IDs, including drafts. |
| `/hg config` | Browse the live configuration tree. |
| `/hg search <word>` | Print matching paths. Searches keys and values case-insensitively with one token, skipping `storage.*`. |
| `/hg favorite <path-or-id>` | Toggle a personal bookmark. Use an exact configuration path or a lesson ID. |
| `/hg lang [name]` | Open the language picker or activate a language folder such as `en` for the server. |
| `/hg reload` | Load the files from disk and validate them. Use after manual edits. |
| `/hg validate [id]` | Validate the live configuration. An ID adds checks for a nonempty stage order and resolvable locations, path points, spawn and fixed tracking targets. |
| `/hg performance` | Read the runtime performance report. |
| `/hg analytics [id]` | Read lesson metrics with an optional lesson filter. |

## Edit a setting

Paths start at the merged configuration root. For example, `help.view.mine.steps.intro.loc` resolves to `tutorials.mine.steps.intro.loc` after checking that `mine` belongs to `view`. Use the actual ID and stage name from your installation. Commands validate changes as they are applied.

| After `/hg config` | Effect |
| --- | --- |
| `get <path>` | Read a value or list a section's direct children. Direct reads of `storage.password` are hidden. |
| `set <path> <value...>` | Replace a single value or the entire list, following the current type. |
| `toggle <path>` | Invert an existing boolean. |
| `unset <path>` | Delete an existing dynamic entry. |
| `append <path> <value...>` | Add one list entry at the end. |
| `insert <path> <n> <value...>` | Insert at position `n` and shift following entries right. |
| `replace <path> <n> <value...>` | Replace an existing entry. |
| `move <path> <from> <to>` | Remove one entry and place it at the destination index. |
| `remove <path> <n>` | Delete one entry and close the gap. |

List positions start at 1. Only `insert` accepts the position immediately after the last entry. For a full list replacement, separate entries with `|` or send `[]` to empty it. Use `append` for a single entry that itself contains a pipe. Strings take the remaining words literally. Use `''` for an empty string. Booleans take `true` or `false`. Preserve integer or decimal types for numeric fields.

```text
/hg config get settings.aliases
/hg config append settings.aliases lessons
/hg config get tutorials.mine.steps
/hg config set tutorials.mine.enabled true
/hg config set tutorials.mine.steps.intro.loc @here
```

The last command saves your current position and facing. The editor expands `@here` for fields ending in `.loc` or `.npc.spawn`. The string `here` stays relative to playback. Keep `schema` read-only. Setting `settings.language` goes through the same operator check as `/hg lang`.

New keys are supported under `skins.<name>`, `pools.<name>`, `workflows.<name>` and `tutorials.<id>.steps.<stage>.texts.<n>.lang.<locale>`. Use lowercase letters and underscores for caption locale keys. Pools and workflows contain lists. Skins and translations contain strings. These four kinds of keys support `unset`. Use [reward slot commands](authoring.md) for individual items.

## Run several edits together

`/hg workflow` opens the workflow browser. `/hg workflow <name>` runs a configured list in order as the sender. Each entry can be a bare admin command, a command prefixed with `hg` or `helpgen`, or a `tutorial` command for a player. A leading slash is optional.

```text
/hg config set workflows.review validate mine | view info mine | view preview mine
/hg workflow review
/hg config unset workflows.review
```

Use up to 100 nonblank entries and avoid nested workflows. If a command throws an error, execution stops and earlier edits remain in place. A workflow does not wait for a player to finish an opened menu or preview.

## Restore configuration

| Command | Scope |
| --- | --- |
| `/hg backup` | Save a full configuration snapshot under `plugins/HelpGen/history/`. Back up player records separately. |
| `/hg undo` and `/hg redo` | Restore recent configuration states shared by the server's editors. Coordinate with other administrators first. |
| `/hg history <id>` | List saved snapshot numbers containing the lesson. |
| `/hg rollback <id> <number>` | Restore that lesson from the chosen snapshot. Use a number from `history`, independent of the lesson's publication revision. |

## Storage and local tools

**`/hg database migrate <source> <target> [url]`** copies player records. The source must match the active storage type. Choose a different destination type from the [storage settings](storage.md). The migration inherits current options including credentials, clears the explicit driver override and uses the supplied URL or an empty string. Keep credentials out of chat and command logs.

1. Stop player activity and back up both stores. The automatic configuration snapshot excludes player data.
2. Run the migration. HelpGen checks for conflicting target records before writing, fills empty records and compares each result with the source.
3. After successful verification, configure the destination as the active store and reload. The copy command leaves the active configuration unchanged. Check a known player's progress before reopening the server.

**`/hg web`** reports the local editor endpoint and session key when running. Enable it with `/hg config set settings.web.enabled true`, then visit `http://127.0.0.1:8787` on the server computer using the configured port. Keep the key private. To stop the editor, set `settings.web.enabled` to `false`.

**`/hg pack [format]`** generates `plugins/HelpGen/HelpGen-cinema.zip` using an integer resource pack format (default `46`). Match the format to your clients and distribute the generated pack separately.

---

[← Previous · Player commands](player.md) · [Contents](../index.md) · [Next · Lesson authoring commands →](authoring.md)
