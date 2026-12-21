# Catalog and menu design

**HelpGen 1.0.0** · Reference · 10 / 14 · [Contents](../index.md)

## Player catalog

[menus/tutorial.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/menus/tutorial.yml) controls `/tutorial`. With three rows you have 18 lesson slots per page. A zero-based `menu.slot` of 18 on a lesson targets the first position on page two. To change one card, edit [its own menu fields](lesson.md).

| Path | Default | Value and effect |
| --- | --- | --- |
| `menu.title` | `&3Tutorials` | Catalog title. |
| `menu.rows` | `3` | 2–6 rows. Reserve the last row for controls. |
| `menu.filler` | `RED_STAINED_GLASS_PANE` | Material used for blank slots and inheriting screens. |
| `menu.stop-label` | `&cStop tutorial` | Formatted control label. |
| `menu.toggle-label` | `&eAuto-start: {enabled}` | Formatted control label. |
| `menu.next-label` | `&aNext` | Formatted control label. |
| `menu.back-label` | `&aBack` | Formatted control label. |
| `menu.pause-label` | `&bPause / resume` | Formatted control label. |
| `menu.close-label` | `&cClose` | Formatted control label. |
| `menu.show-locked` | `true` | Show entries the player cannot start. |
| `menu.controls.back.slot` | `0` | Unique column 0–8 in the bottom row. |
| `menu.controls.back.icon` | `ARROW` | Item material. |
| `menu.controls.stop.slot` | `2` | Unique column 0–8 in the bottom row. |
| `menu.controls.stop.icon` | `REDSTONE` | Item material. |
| `menu.controls.pause.slot` | `3` | Unique column 0–8 in the bottom row. |
| `menu.controls.pause.icon` | `CLOCK` | Item material. |
| `menu.controls.close.slot` | `4` | Unique column 0–8 in the bottom row. |
| `menu.controls.close.icon` | `BARRIER` | Item material. |
| `menu.controls.toggle.slot` | `6` | Unique column 0–8 in the bottom row. |
| `menu.controls.toggle.icon` | `LEVER` | Item material. |
| `menu.controls.next.slot` | `8` | Unique column 0–8 in the bottom row. |
| `menu.controls.next.icon` | `ARROW` | Item material. |
| `menu.controls.handbook.slot` | `5` | Unique column 0–8 in the bottom row. |
| `menu.controls.handbook.icon` | `WRITABLE_BOOK` | Item material. |
| `menu.handbook-visible` | `true` | Show the built-in guide button. |
| `menu.handbook-label` | `&bHelpGen • /tutorial use` | Formatted control label. |

## Handbook routing

[menus/handbook.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/menus/handbook.yml) controls the guide. Regular players get `handbook.player-lesson`. Administrators can choose any of the three routes. On upgrades, check for alternate IDs such as `docs_npc_2` before editing the wrong lesson.

| Path | Default |
| --- | --- |
| `handbook.title` | `&3HelpGen • Docs` |
| `handbook.player-lesson` | `docs_player` |
| `handbook.help-title` | `&3HelpGen • Handbook` |
| `handbook.description` | `&7Guided lessons and three authoring labs` |
| `handbook.spect.lesson` | `docs_spect` |
| `handbook.spect.icon` | `ENDER_EYE` |
| `handbook.spect.name` | `&bHelpGen • SPECT` |
| `handbook.spect.slot` | `13` |
| `handbook.view.lesson` | `docs_view` |
| `handbook.view.icon` | `NAME_TAG` |
| `handbook.view.name` | `&bHelpGen • VIEW` |
| `handbook.view.slot` | `15` |
| `handbook.npc.lesson` | `docs_npc` |
| `handbook.npc.icon` | `VILLAGER_SPAWN_EGG` |
| `handbook.npc.name` | `&bHelpGen • NPC` |
| `handbook.npc.slot` | `11` |

`handbook.commands` is the ordered list of example lines for the help screen. Edit a line to change what an administrator reads. Use [workflows](commands.md) to execute a sequence.

## Screen overrides

[menus/interface.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/menus/interface.yml) has 22 screens. Each uses `interface.<screen>.title` with `{title}` for the original title, `filler: inherit` for the catalog material and `buttons: []` for unchanged buttons.

| Per-screen option | Default | Effect |
| --- | --- | --- |
| `filler` | `inherit` | Accent material at the edges. Inherits `menu.filler`. |
| `background` | `BLACK_STAINED_GLASS_PANE` | Set to `inherit` for one solid color. |
| `glint` | `true` | Shine on generated action icons. Reward copies, arrows, barriers and panes stay unchanged. |
| `centered` | `true` | Balance automatic grids and paginate the handbook. Set to `false` to show the original slot numbers. Explicit catalog slots and reward grids stay fixed. |

Button overrides and `button` tasks use stable IDs even when the icon moves. The dashboard uses IDs 0 (console), 4 (studio), 16 (configuration) and 8 (operator language) across the first strip. The middle strip holds 10 (Spect), 12 (View) and 14 (NPC). The last strip holds 20 (catalog), 22 (help), 24 (reload) and 26 (workflows). On a fresh three-row catalog the four documentation lessons occupy slots 10, 12, 14 and 16.

| Screen ID | Where it appears |
| --- | --- |
| `home` | Admin dashboard |
| `help` | Admin help |
| `handbook` | Course selector |
| `workflows` | Saved command sequences |
| `modes` | Mode selection |
| `editor` | Lesson editing |
| `catalog` | Player tutorial catalog |
| `access` | Player accessibility |
| `quiz` | Question and answer screen |
| `resume` | Checkpoint prompt |
| `skip` | Skip confirmation |
| `controls` | Session controls |
| `suggestion` | Suggested lesson |
| `categories` | Category list |
| `progress` | Personal progress |
| `rewards` | Reward editor |
| `studio` | Authoring studio |
| `search` | Catalog search |
| `timeline` | Stage ordering |
| `mailbox` | Pending items |
| `languages` | Language choice |
| `list` | List editor |

### Restyle a button

Find the button’s existing slot, counting from zero at the top left. Row two starts at 9. Use one string per slot in the form `slot;material;label;optional lore`. Use `-` to keep the material and `{name}` to include the original name. Valid indices run from 0 to 53 and must be unique within the screen. A design override changes the appearance of an existing button and preserves its handler.

```yaml
home:
  title: '&8Workshop &7· {title}'
  filler: BLACK_STAINED_GLASS_PANE
  buttons:
    - '4;-;&b{name};&7Open the workshop'
```

This example changes Studio tools (ID 4). Reload, reopen the screen and click the button. Reset with `buttons: []` and `filler: inherit`. For global item names, attribute hiding and lore see [language styling](language.md).

---

[← Previous · Rewards and delivery](rewards.md) · [Contents](../index.md) · [Next · Languages and formatting →](language.md)
