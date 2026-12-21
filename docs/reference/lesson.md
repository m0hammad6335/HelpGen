# Lesson settings

**HelpGen 1.0.0** · Reference · 05 / 14 · [Contents](../index.md)

One lesson lives in `help/<mode>/<id>.yml`. The table paths are relative to `tutorials.<id>`. Change a lesson with `/hg view set mine view.height 0.35` or `/hg config set tutorials.mine.view.height 0.35`. Edit the equivalent nested field in the file and reload if you prefer YAML.

## Structure

| Field | How to supply it |
| --- | --- |
| `mode` | `view`, `spect` or `npc`. Match the folder. |
| `order` | List every stage ID once. Omit in a source file to infer written order. |
| `steps.<id>` | One [stage](stage.md) with text, tasks and an optional route. |
| `menu.title` | Formatted catalog name. Give each lesson a distinct title. |
| `menu.slot` | Zero-based catalog position from 0 to 10,000. Collisions move later entries forward. |
| `reward` | [Completion settings and item slots](rewards.md). |

The compact library format uses `stages`. See [examples](examples.md) before converting a file.

## How to read the defaults

One value applies to all three modes. Three values appear in **View / Spect / NPC** order. Edit [defaults/view.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/defaults/view.yml), [defaults/spect.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/defaults/spect.yml) or [defaults/npc.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/defaults/npc.yml) to seed future lessons. Explicit lesson values take precedence. Cross-mode stages may need their own [camera overrides](stage.md).

## Access and lifecycle

| Key | Default · View / Spect / NPC | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Accept normal starts. |
| `permission` | `''` | Required permission node. Empty leaves the lesson unrestricted by this field. |
| `requires` | `''` | One previously completed lesson ID. |
| `cooldown` | `0s` | Minimum repeat interval in seconds. Zero disables it. |
| `commands` | `[]` | List of direct aliases without a leading slash. |
| `category` | `General` | Player catalog category. |
| `draft` | `false` | Keep work in progress out of normal playback. |
| `revision` | `1` | Integer version counter used in editing. |
| `resume` | `true` | Allow continuation from a checkpoint. |
| `conditions` | `[]` | All [conditions](actions.md) must pass. |
| `actions.start` | `[]` | List of actions when the run begins. |
| `actions.complete` | `[]` | List of actions on successful completion. |
| `actions.stop` | `[]` | List of actions on stop. |
| `recommend` | `''` | Exact event description for a contextual suggestion. See [events](tasks.md). |
| `region` | `''` | WorldGuard region ID for entry-based starts. |
| `practice` | `false` | Run with practice inventory safeguards. |
| `practice-items` | `["IRON_PICKAXE 1","STONE 32"]` | List of material and quantity pairs for practice. |
| `party` | `false` | Allow shared party participation. |
| `pack` | `false` | Request the configured resource pack. |

## menu

| Key | Default · View / Spect / NPC | Meaning |
| --- | --- | --- |
| `menu.visible` | `true` | Include this entry in the player catalog. |
| `menu.icon` | `COMPASS` / `COMPASS` / `VILLAGER_SPAWN_EGG` | Item material supported by the server. |
| `menu.lore` | `["&7{mode} • {total} steps","&7Completions: {runs}","&eClick to start"]` | List of formatted description lines. |

## controls

| Key | Default · View / Spect / NPC | Meaning |
| --- | --- | --- |
| `controls.skip` | `false` | Allow the player to skip ahead. |
| `controls.pause` | `true` | Allow pause and resume. |
| `controls.sneak-stop` | `false` | Stop when the viewer sneaks. |
| `controls.timeout` | `600s` | Running-time limit in seconds. Zero disables it. Paused time is excluded. |
| `controls.confirm-skip` | `true` | Ask for confirmation before skipping. |
| `controls.speed` | `1` | Playback multiplier, 0.25–4. |

## camera

A strict stationary shot needs lock enabled and look disabled. Only Spect enters spectator mode. See [camera setup](../learn/06-spect.md).

| Key | Default · View / Spect / NPC | Meaning |
| --- | --- | --- |
| `camera.strict-lock` | `true` | Use a spectator target for eligible stationary locked shots. |
| `camera.lock` | `false` / `true` / `false` | Constrain player movement. |
| `camera.allow-look` | `true` / `false` / `true` | Allow manual camera rotation. |
| `camera.hide-scoreboard` | `false` / `true` / `false` | Temporarily replace the spectator’s scoreboard. |
| `camera.hide-bossbars` | `false` / `true` / `false` | Attempt to hide existing boss bars during playback. |
| `camera.return` | `false` / `true` / `false` | Restore player location after the session. |

## display

Boss bars and titles flatten line breaks. Check [formatting](language.md) before combining channels.

| Key | Default · View / Spect / NPC | Meaning |
| --- | --- | --- |
| `display.bossbar` | `false` / `true` / `false` | Show text in a boss bar. |
| `display.color` | `BLUE` | BLUE, GREEN, PINK, PURPLE, RED, WHITE or YELLOW. |
| `display.style` | `SOLID` | SOLID, SEGMENTED_6, SEGMENTED_10, SEGMENTED_12 or SEGMENTED_20. |
| `display.title` | `false` | Use the caption as a title. |
| `display.subtitle` | `&7{step} / {total}` | Formatted second line of the title. |
| `display.chat` | `false` | Send the caption in chat. |
| `display.actionbar` | `false` | Show a line above the hotbar. |
| `display.hologram` | `true` / `false` / `true` | Render the floating label. |
| `display.sound` | `''` | Sound key such as `minecraft:block.note_block.pling` or empty. |

## view

Fixed and block anchors use a destination. Front, corners and orbit track the viewer. Keep follow-ticks at 1 for the fastest server-side updates. Display options depend on server support. See [floating text](../learn/05-view.md).

| Key | Default · View / Spect / NPC | Meaning |
| --- | --- | --- |
| `view.follow-ticks` | `1` | 1–100 server ticks between position updates. |
| `view.anchor` | `front` / `front` / `fixed` | front, left, right, top, bottom, top-left, top-right, bottom-left, bottom-right, fixed, block, orbit. |
| `view.distance` | `2` | Forward offset in blocks, −1,000 to 1,000. |
| `view.height` | `0` | Vertical offset, −1,000 to 1,000. |
| `view.side` | `0` | Lateral offset, −1,000 to 1,000. |
| `view.spacing` | `0.27` | Line spacing in blocks, 0.05–5. |
| `view.orbit-speed` | `25` | Degrees per second, −1,000 to 1,000. |
| `view.scale` | `1` | Display scale, 0.1–16. |
| `view.icon` | `''` | Material for an extra icon. Empty disables it. |
| `view.opacity` | `255` | Alpha from 0 to 255. |
| `view.fade-distance` | `0` | Distance in blocks, 0–10,000. Zero disables fading. |
| `view.animation` | `none` | none, type, fade, blink, scroll or rainbow. |
| `view.smart` | `true` | Adjust placement for obstructions. |
| `view.interactive` | `false` | Allow interaction with the displayed label. |
| `view.layers` | `[]` | List of `x y z message` offsets. Each coordinate accepts −1,000 to 1,000. |
| `view.billboard` | `CENTER` | FIXED, VERTICAL, HORIZONTAL or CENTER. |
| `view.background` | `true` | Use the default text display background. |
| `view.modern` | `true` | Prefer modern display entities on supported servers. |

### Native TextDisplay settings

Use a modern server and `view.modern: true`. Packet-only armor stands and legacy renderers do not provide native panel styling. Use `view.follow-ticks: 1` with `smooth-ticks: 1` to interpolate successive updates, or 0 for instant movement. Set a custom color to apply background alpha. Disable `background` to remove the panel.

| Key | Default | Behavior |
| --- | --- | --- |
| `view.background-color` | `default` | Use default for the client panel or a quoted hex color such as '#181D2B'. |
| `view.background-opacity` | `96` | Alpha from 0 to 255 for a custom background color. |
| `view.block-light` | `-1` | Block light from 0 to 15. Use -1 to sample the world. |
| `view.sky-light` | `-1` | Sky light from 0 to 15. Use -1 to sample the world. |
| `view.shadow` | `true` | Draw a shadow behind the caption glyphs. |
| `view.see-through` | `false` | Allow the label to show through solid blocks. |
| `view.alignment` | `CENTER` | Align wrapped lines with LEFT, CENTER or RIGHT. |
| `view.line-width` | `240` | Wrap text at this pixel width, from 1 to 4096. |
| `view.scale-x` | `1` | Multiply horizontal scale by 0.1 to 16. |
| `view.scale-y` | `1` | Multiply vertical scale by 0.1 to 16. |
| `view.smooth-ticks` | `1` | Client movement interpolation from 0 (instant) to 59 ticks. |
| `view.horizontal-offset` | `0.65` | Left and right anchor spacing as a fraction of distance, 0 to 5. |
| `view.vertical-offset` | `0.38` | Top and bottom anchor spacing as a fraction of distance, 0 to 5. |
| `view.yaw` | `0` | Horizontal rotation in degrees (-360 to 360) for fixed billboards. |
| `view.pitch` | `0` | Vertical rotation in degrees (-360 to 360) for fixed billboards. |

## npc

[npc/skins.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/npc/skins.yml) maps `default` to `m0hammad1`. Set `npc.skin: default` to use that alias. For a fixed spawn, stand at the starting point and run `/hg npc set guide npc.spawn @here`. See [recording a route](../learn/07-npc.md).

| Key | Default · View / Spect / NPC | Meaning |
| --- | --- | --- |
| `npc.spawn` | `here` | `here` or a fixed pose used for NPC destinations set to here. |
| `npc.label` | `''` | Extra formatted label above the guide when holograms are visible. |
| `npc.require-click` | `false` | Require the owner to click the guide for each caption. |
| `npc.recorded-speed` | `true` | Keep original route timing when playback speed changes. |
| `npc.type` | `WARDEN` | Spawnable living Bukkit entity type, or PLAYER with a supported provider. |
| `npc.name` | `&bGuide` | Formatted guide name. |
| `npc.skin` | `m0hammad1` | Profile name or key in `npc/skins.yml` for player actors. |
| `npc.scale` | `0.7` | Actor size, 0.0625–16 with scale support. |
| `npc.glow` | `false` | Show the glowing outline. |
| `npc.silent` | `true` | Mute guide sounds. |
| `npc.face-player` | `true` | Orient the guide toward its viewer. |
| `npc.speed` | `3` | Travel speed from 0.1 to 100 blocks per second. |
| `npc.text-height` | `0.38` | Label offset above the entity, −50 to 50 blocks. |
| `npc.pathfind` | `false` | Request server pathfinding when available. |
| `npc.wait-distance` | `0` | Pause for a distant viewer, 0–10,000 blocks. Zero disables the check. |
| `npc.return-distance` | `0` | Distance policy for returning to the viewer, 0–10,000 blocks. Zero disables it. |
| `npc.personality` | `friendly` | friendly, military, funny, serious or mysterious. |
| `npc.helmet` | `''` | Equipment material for this slot. Empty leaves it unused. |
| `npc.chestplate` | `''` | Equipment material for this slot. Empty leaves it unused. |
| `npc.leggings` | `''` | Equipment material for this slot. Empty leaves it unused. |
| `npc.boots` | `''` | Equipment material for this slot. Empty leaves it unused. |
| `npc.hand` | `''` | Equipment material for this slot. Empty leaves it unused. |
| `npc.offhand` | `''` | Equipment material for this slot. Empty leaves it unused. |
| `npc.emote` | `none` | none, wave, point, offhand, sneak, sit or sleep. Support varies by actor. |
| `npc.mythic` | `''` | Optional MythicMobs identifier. |
| `npc.companions` | `[]` | List of `TYPE Name` companion specifications. |

---

[← Previous · Configuration map](settings.md) · [Contents](../index.md) · [Next · Stages, frames and captions →](stage.md)
