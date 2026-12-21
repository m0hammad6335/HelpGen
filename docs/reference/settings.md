# Configuration map

**HelpGen 1.0.0** · Reference · 04 / 14 · [Contents](../index.md)

Use `/hg config` to browse the live tree. To adjust a scalar, locate the file below, append the key to its logical prefix and read it before editing.

```text
/hg config get playback.volume
/hg config set playback.volume 0.7
/hg config get playback.volume
/hg config set playback.volume 1
```

This changes `volume` in [playback/timing.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/playback/timing.yml). On disk write only `volume: 0.7` at the original indentation. In the GUI open **playback → volume**. For lists, deletion and workflow syntax see [admin commands](commands.md).

## Files

Paths are relative to `plugins/HelpGen`. Edit the owning file, then run `/hg reload` before using another editor. Configuration commands and the GUI use the logical paths below. The reload validates a detached configuration before switching active settings.

| File | Logical path |
| --- | --- |
| config.yml | layout, schema, settings |
| help/npc, help/spect, help/view | One YAML file per tutorial. Browse `tutorials.ID` or use `help.MODE.ID` in config commands |
| menus/tutorial.yml | menu |
| menus/handbook.yml | handbook |
| menus/interface.yml | interface |
| messages/gameplay.yml | messages |
| database/storage.yml | storage |
| defaults/npc.yml, defaults/spect.yml, defaults/view.yml | presets.npc, presets.spect, presets.view |
| defaults/stage.yml | presets.stage |
| editor/tools.yml | editor |
| playback/timing.yml | playback |
| players/accessibility.yml | accessibility |
| language/&lt;id&gt;/&lt;group&gt;.yml | language.&lt;group&gt; in the current pack |
| npc/skins.yml | skins |
| rewards/pools.yml | pools |
| commands/workflows.yml | workflows |

Start a draft with `/hg lab view` or follow the [YAML lab](../learn/03-first-lesson.md). For upgrades, see the [documentation courses](examples.md).

Each file contains its own section body. A lesson file can specify `steps` and omit `order` to use the written sequence. The compact examples use `stages`, `lines` and `options` instead. Avoid mixing the formats. On older split installations, migration reads the former `tutorials/` and `defaults/modes.yml` and leaves them in place. Keep `layout: split-v1` and `lesson-folder: help` in the generated root configuration. Back up the entire plugin folder and external database before upgrading.

**Editing order.** Back up first. Do one round of file changes, reload, then check the resulting values with `get`. Active runs keep a snapshot. Disabling a lesson or switching storage ends affected runs. Schema 2 upgrades on load. Writes use temporary files and attempt rollback if a multi-file change fails.

## Reading types

- `true` and `false` are YAML booleans. Quotes preserve literal strings such as `'true'` in three-way overrides. `''` means an empty string and `[]` an empty list.
- Times use one to six digits, optionally a decimal point and one to six more digits, then lowercase `s`. The ceiling is `86400s`. Fractions round up to a tick. At 20 TPS, `0.51s` takes 11 ticks. Values measured in ticks take a plain integer.
- Use a lowercase ID matching `[a-z0-9_-]{1,40}`. Avoid [player command names](player.md). Keep IDs stable when editing a live catalog.
- Quote colored strings and strings containing a colon followed by a space. Use spaces for nesting. Keep each key unique in its parent mapping.

## Root and server settings

[config.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/config.yml) contains these server defaults. The empty bundled `tutorials` map is populated from lesson files in a split installation.

| Path | Default | Value and effect |
| --- | --- | --- |
| `schema` | `3` | Format version. Keep 3 for this release. |
| `settings.language` | `en` | Operator-selected interface pack under `language/`. |
| `settings.small-caps` | `true` | Convert supported Latin letters for styled text. |
| `settings.enabled` | `true` | Master switch for normal starts. |
| `settings.join` | `''` | Lesson ID to start on login. Empty disables it. |
| `settings.first-join-only` | `true` | Check the server’s first-visit flag before auto-start. |
| `settings.join-delay` | `2s` | Wait after login before starting. Use seconds. |
| `settings.aliases` | `["learn"]` | List of additional menu commands without slashes. |
| `settings.prefix` | `&3HelpGen &8» &r` | Legacy prefix. See [language precedence](language.md). |
| `settings.finish` | `&aCompleted {name}!` | Legacy completion line. |
| `settings.stopped` | `&eTutorial stopped.` | Legacy stop notice. |
| `settings.locked` | `&cThis tutorial is locked.` | Legacy failed access check. |
| `settings.busy` | `&eUse /tutorial stop first.` | Legacy active-session notice. |
| `settings.unavailable` | `&cThis tutorial is unavailable.` | Legacy missing or unavailable lesson notice. |
| `settings.refresh-ticks` | `5` | 1–100 ticks between content updates. Position tracking has its own interval. |
| `settings.backups` | `30` | Keep 1–1,000 configuration backups. |
| `settings.autosave` | `15s` | Checkpoint interval in seconds. |
| `settings.languages` | `["en","fa"]` | List of personal caption languages. |
| `settings.network` | `false` | Enable proxy transfers via BungeeCord messaging. |
| `settings.server-name` | `local` | Unique name for this server in a network. |
| `settings.assistant` | `docs_player` | Lesson to open with `/tutorial assistant`. |
| `settings.suggestions` | `true` | Offer contextual help to idle players. |
| `settings.failed-attempts` | `3` | Attempt threshold for suggestions. Use a positive integer. |
| `settings.private-packets` | `false` | Request private packet actors where supported by PacketEvents. |
| `settings.web.enabled` | `false` | Start the loopback editor. See [local web access](../operations/integrations.md). |
| `settings.web.port` | `8787` | Local TCP port from 1024 through 65535. |
| `settings.resource-pack` | `''` | Download URL of the pack for lessons that request it. |
| `settings.bar-glyph` | `` | Glyph supplied by the cinema pack. The bundled character is U+E001. |
| `settings.recovery` | `true` | Save restoration information for interrupted sessions. Practice has separate safeguards. |

## Editor

[editor/tools.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/editor/tools.yml) controls prompts and path capture. At the defaults, the recording budget is roughly five minutes at 20 TPS.

| Path | Default | Value and effect |
| --- | --- | --- |
| `editor.prompt-ticks` | `1200` | 20–72,000 ticks to answer a chat prompt. |
| `editor.cancel-word` | `cancel` | A nonblank cancellation word of 1–32 characters without a slash. |
| `editor.undo-limit` | `30` | 1–500 changes in edit history. |
| `editor.recording-max-samples` | `1500` | 2–10,000 saved route samples. |
| `editor.recording-interval` | `4` | 1–200 ticks between positions. |
| `editor.target-distance` | `8` | 1–100 blocks for target selection. |

## Playback

[playback/timing.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/playback/timing.yml) sets server-wide effect timing.

| Path | Default | Value and effect |
| --- | --- | --- |
| `playback.pointer-ticks` | `10` | 1–1,200 ticks between pointer updates. |
| `playback.resume-delay` | `12` | 1–1,200 ticks of delay for resume. |
| `playback.title-fade-in` | `0` | 0–1,200 ticks for title appearance. |
| `playback.title-fade-out` | `0` | 0–1,200 ticks for title disappearance. |
| `playback.volume` | `1` | Sound volume from 0 to 16. |
| `playback.pitch` | `1` | Sound pitch from 0.5 to 2. |

## Accessibility

[players/accessibility.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/players/accessibility.yml) supplies defaults until the player makes a personal choice in `/tutorial access`. A true value requests a reduction.

| Path | Default | Value and effect |
| --- | --- | --- |
| `accessibility.sound` | `false` | Suppress supported tutorial sounds. |
| `accessibility.motion` | `false` | Reduce camera motion. |
| `accessibility.shake` | `false` | Suppress camera shake. |
| `accessibility.effects` | `false` | Reduce optional visual effects. |

## Workflows

[commands/workflows.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/commands/workflows.yml) maps names to ordered lists of administrator subcommands. The defaults are `workflows.check` and `workflows.review`. Keep commands without the `/hg` prefix. Review every line before running a workflow.

```yaml
check:
  - validate
  - list
  - performance
review:
  - backup
  - validate
```

## Specialized files

Use the [lesson fields](lesson.md), [stage format](stage.md), [reward rules](rewards.md), [menu layouts](menus.md), [language packs](language.md) and [storage guide](storage.md) for the other sections. The [bundled library](examples.md) lists the seed files used by the installer.

---

[← Previous · Lesson authoring commands](authoring.md) · [Contents](../index.md) · [Next · Lesson settings →](lesson.md)
