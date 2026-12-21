# Bundled lessons and course map

**HelpGen 1.0.0** · Reference · 14 / 14 · [Contents](../index.md)

## Start a documentation course

Fresh installations ship only the documentation curriculum. A regular player gets an eight-stage introduction. Administrators need `helpgen.admin` and room to walk, a chest and an anvil. The three presentations share the same 59 chapters and all three authoring labs. Each chapter checks observed actions, confirmed edits, guide clicks or a quiz.

| Command | Source | Purpose |
| --- | --- | --- |
| `/tutorial docs view` | [help/view/docs_view.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/help/view/docs_view.yml) | Operator course with view presentation |
| `/tutorial docs spect` | [help/spect/docs_spect.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/help/spect/docs_spect.yml) | Operator course with spect presentation |
| `/tutorial docs npc` | [help/npc/docs_npc.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/help/npc/docs_npc.yml) | Operator course with npc presentation |
| `/tutorial docs_player` | [help/view/docs_player.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/help/view/docs_player.yml) | Player controls and rewards |

The original `/tutorial use` entry point remains available. [library.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/library.yml) declares unique IDs. [help/course.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/help/course.yml) supplies the shared curriculum, expanded into editable files under `plugins/HelpGen/help/` on installation. Existing custom lessons and handbook routes are preserved. Inspect `menus/handbook.yml` for suffixed IDs if a name was occupied.

## What you build

Run `/hg lab view`, `/hg lab spect` or `/hg lab npc` to prepare a two-stage draft reserved for your account. The same owner can reopen it while it remains a draft. The command refuses to overwrite an unrelated lesson. After the course, replace `<author>` with your normalized lowercase player name. Test one draft at a time.

`/hg view preview lab_view_<author>` checks the panel and chest sequence. `/hg spect preview lab_spect_<author>` checks travel and restoration. `/hg npc preview lab_npc_<author>` checks the greeting, path, arrival and reward policy. Never publish until the physical route and rewards are tested.

## Chapter checks

| No. | Stage | First required action or question |
| --- | --- | --- |
| 1 | `dashboard` | `command /hg menu` |
| 2 | `settings` | `command /hg menu` |
| 3 | `commands` | `command /hg help` |
| 4 | `catalog` | `command /tutorial` |
| 5 | `controls` | `A required chest is unopened` |
| 6 | `studio` | `command /hg menu` |
| 7 | `drafts` | `Keep a lesson unpublished` |
| 8 | `create` | `command /hg view` |
| 9 | `stages` | `command /hg timeline {name}` |
| 10 | `captions` | `Half a second in a caption` |
| 11 | `view` | `applied /hg config get presets.view.view` |
| 12 | `view_tools` | `A sign over a block` |
| 13 | `camera` | `applied /hg config get presets.spect.camera` |
| 14 | `frames` | `Where does the last frame end?` |
| 15 | `cinema` | `Inspect a route with particles` |
| 16 | `guide_click` | `Right-click the guide for every caption` |
| 17 | `actors` | `applied /hg config get presets.npc.npc` |
| 18 | `recording` | `Keep the guide near its viewer` |
| 19 | `commands_lab` | `command /tutorial history` |
| 20 | `chest` | `open CHEST` |
| 21 | `anvil` | `open ANVIL` |
| 22 | `targets` | `Bind a task to one chest` |
| 23 | `menu_rules` | `Require a Settings button click` |
| 24 | `questions` | `Repeat a failed question` |
| 25 | `events` | `applied /hg config get presets.stage.actions` |
| 26 | `rewards` | `command /hg timeline {name}` |
| 27 | `pools` | `command /tutorial rewards` |
| 28 | `files` | `applied /hg config get menu.filler` |
| 29 | `lists` | `applied /hg config get settings.aliases` |
| 30 | `language` | `applied /hg config get settings.language` |
| 31 | `workflows` | `command /hg menu` |
| 32 | `editing` | `applied /hg search view.follow-ticks` |
| 33 | `release` | `applied /hg validate {name}` |
| 34 | `storage` | `applied /hg config get storage.type` |
| 35 | `services` | `Where should a web token go?` |
| 36 | `extensions` | `Credit a location-bound task` |
| 37 | `teams` | `Share a party objective` |
| 38 | `reports` | `applied /hg analytics {name}` |
| 39 | `workshop_quiz` | `Which pair completes the lab?` |
| 40 | `view_lab` | `applied /hg lab view` |
| 41 | `panel` | `applied /hg view set lab_view_{author} view.anchor top-left` |
| 42 | `palette` | `applied /hg view set lab_view_{author} view.background true` |
| 43 | `typography` | `applied /hg view set lab_view_{author} view.scale 0.7` |
| 44 | `workbench` | `applied /hg view text lab_view_{author} intro 1 4s Open a chest and close it.` |
| 45 | `view_validate` | `applied /hg view info lab_view_{author} intro` |
| 46 | `spect_lab` | `applied /hg lab spect` |
| 47 | `cinema_pose` | `applied /hg spect frame lab_spect_{author} intro 1 3s` |
| 48 | `cinema_landing` | `applied /hg spect loc lab_spect_{author} intro` |
| 49 | `cinema_lock` | `applied /hg spect set lab_spect_{author} camera.lock true` |
| 50 | `cinema_finish` | `applied /hg spect loc lab_spect_{author} finish` |
| 51 | `spect_validate` | `applied /hg spect info lab_spect_{author} intro` |
| 52 | `npc_lab` | `applied /hg lab npc` |
| 53 | `mentor` | `applied /hg npc set lab_npc_{author} npc.type VILLAGER` |
| 54 | `route_start` | `applied /hg npc path lab_npc_{author} intro clear` |
| 55 | `route_end` | `applied /hg npc loc lab_npc_{author} finish` |
| 56 | `mentor_prize` | `applied /hg npc set lab_npc_{author} reward.enabled true` |
| 57 | `npc_validate` | `applied /hg npc info lab_npc_{author} intro` |
| 58 | `final_review` | `applied /hg list` |
| 59 | `finish` | `Which sequence safely opens a lesson?` |

## Compact lesson format

Use title, summary and icon for the card, options for overrides and stages for an ordered sequence of lines. See the [complete expanded project](../learn/12-capstone.md) for all main sections.

**Expanded** lessons use `menu`, `order` and `steps`. Use this format to edit [every lesson setting](lesson.md) directly. **Compact** lessons use `title`, `icon`, `summary`, lesson-level `options` and an ordered `stages` map. Each stage has a list of `lines`, a `duration` per line (default `4s`) and optional stage-level `options`. The library builder turns lines into sequential captions. `course: true` appends the bundled operator course. Use unique stage IDs.

```yaml
title: '&bFirst visit'
icon: BOOK
summary: 'Check the catalog.'
options:
  draft: true
stages:
  welcome:
    duration: 3s
    lines:
      - '&fWelcome, {player}!'
    options:
      tasks:
        - 'command /tutorial progress'
```

The installer expands markers in compact options relative to the first world’s spawn block. `{spawn}` is the origin. Offsets in X, Y, Z order are `{chest}` (2, 0, 0), `{anvil}` (3, 0, 0), `{above}` (0, 9, 0), `{east}` (8, 5, 0) and `{west}` (−8, 5, 0). Check the actual blocks at those coordinates. A marker supplies coordinates only.

---

[← Previous · Player data and migration](storage.md) · [Contents](../index.md) · [Next · Optional integrations and local editor →](../operations/integrations.md)
