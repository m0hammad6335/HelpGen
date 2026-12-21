# Languages and formatting

**HelpGen 1.0.0** · Reference · 11 / 14 · [Contents](../index.md)

The [file map](settings.md#files) lists each physical YAML file and the matching path in `/hg config`. For example, edit `language/en/chat.yml` under `plugins/HelpGen`, browse `language → chat → ok` with English active, or run `/hg config set language.chat.ok &aSaved &f{0}`.

- Server operators switch packs from `/hg lang`, `/hg lang en`, `/hg lang fa` or the language button in `/hg menu`. The selection is saved as `settings.language`. Personal `/tutorial language` affects translated lesson captions only.
- Create a folder such as `language/de/` containing one or more files named like the English originals. Use a lowercase letter followed by up to 31 lowercase letters, digits, underscores or hyphens. Copy only the keys you want to translate and keep positional tokens such as `{0}`. Each entry must be a quoted string. Missing translations fall back to local English, then bundled English. Explicitly customized legacy labels can override the default translation.
- Set `settings.small-caps` to false for ordinary Latin text. Edit `language/en/style.yml` for names and lore. The shared filler is `menu.filler` in `menus/tutorial.yml`, initially `RED_STAINED_GLASS_PANE`. Set `home.filler` in `menus/interface.yml` to override the dashboard alone. Use `inherit` to follow the global value again. GUI copies hide item attributes while the stored reward keeps its metadata.

## Finglish and custom packs

Use /hg lang fa as an operator for Persian UI messages written in Latin characters. The English courses and custom captions stay as authored. Existing stock files from previous builds are refreshed when their normalized contents match a known default. Customized files stay in place. Compare customized sections with the [string index](translations.md) before upgrading.

## Create a pack

Copy [language/en/chat.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/language/en/chat.yml) to `plugins/HelpGen/language/de/chat.yml`. Edit the value of `ok`, keeping its positional argument.

```yaml
ok: '&aGespeichert &f{0}'
```

Run `/hg reload`, select `/hg lang de` as an operator, then edit a harmless label and check the response. Return with `/hg lang en`. Use the [English string index](translations.md) for the full pack including chat, errors, prompts, item names, lore, button hints, logs and reports.

## Player captions

Add the language code to `settings.languages` and write the translation at `steps.<id>.texts.1.lang.de`. The player selects `/tutorial language de`. Untranslated captions keep their original message. See the [caption example](stage.md).

Messages accept ampersand colors, repeated `/n` line breaks and variables `{player}`, `{author}`, `{uuid}`, `{world}`, `{name}`, `{mode}`, `{step}`, `{total}`, `{runs}`. PlaceholderAPI can expand external placeholders. Boss bars and titles flatten line breaks.

## Task notifications

[messages/gameplay.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/messages/gameplay.yml) provides legacy gameplay defaults. Keep the named tokens intact. The chat language files use positional tokens where indicated in the string index.

| Editor path | Default |
| --- | --- |
| `messages.tasks.prompt` | `&6[{index}/{size}] &f{task} &7({count}/{required})` |
| `messages.tasks.done` | `&aAll tasks completed.` |
| `messages.tasks.failed` | `&cChallenge failed • {failure}` |
| `messages.tasks.timer` | `&e⏱ {seconds}s` |
| `messages.tasks.progress` | `&b{kind} {count}/{required}` |

## Formatting checklist

Use `&0`–`&9` and `&a`–`&f` for legacy colors. Use `&l` for bold, `&o` for italics, `&n` for underline, `&m` for strike-through, `&k` for obfuscation and `&r` to reset. Check titles at a smaller GUI scale and verify lore with a translated pack. Keep commands, paths and placeholder identifiers in ordinary ASCII.

---

[← Previous · Catalog and menu design](menus.md) · [Contents](../index.md) · [Next · English string index →](translations.md)
