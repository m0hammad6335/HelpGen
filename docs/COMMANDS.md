# Commands and permissions

## Player commands

| Command | Description |
| --- | --- |
| `/tutorial` | Start the configured default tutorial. |
| `/tutorial <name>` | Start a named tutorial. |
| `/tutorial leave` | Stop the active tutorial and restore saved player state. |
| `/tutorial claim` | Collect rewards that could not fit in the inventory or were not paid. |
| `/help` | Follow the configured behavior for an empty help command. |
| `/help <guide>` | Start a named guide. |
| `/help leave` | Stop the active guide. |

## Administrator commands

The active command tree is available in-game through `/helpgen help` and tab completion. Core forms are:

```text
/helpgen
/helpgen help
/helpgen config
/helpgen config browse <path>
/helpgen config get <path>
/helpgen config set <path> <value>
/helpgen config reload
/helpgen scene editor [tutorial]
/helpgen scene create <tutorial>
/helpgen scene delete <tutorial> confirm
/helpgen scene add <tutorial> <stage>
/helpgen scene remove <tutorial> <stage>
/helpgen scene edit <tutorial> <stage> loc
/helpgen scene edit <tutorial> <stage> locframe <number> <seconds>
/helpgen scene edit <tutorial> <stage> text <number> <seconds> <message...>
/helpgen helper editor [guide]
/helpgen helper create <guide>
/helpgen helper delete <guide> confirm
/helpgen helper add <guide> <stage> <number>
/helpgen helper remove <guide> <stage> [number]
/helpgen helper edit <guide> <stage> loc
/helpgen helper edit <guide> <stage> wand
/helpgen helper npc <guide> mode <view|spect|npc|trail>
/helpgen helper npc <guide> type <entity|list>
/helpgen helper npc <guide> scale <0.1-10>
/helpgen helper npc <guide> name <text...>
/helpgen helper npc <guide> pose <pose>
/helpgen helper npc <guide> option <option> <value>
/helpgen helper npc <guide> position <anchor|facing|x|y|z|forward|side|yaw|pitch> <value>
/helpgen helper npc <guide> view <forward|side|up> <value>
/helpgen helper info <guide> [stage]
/helpgen scene reward <tutorial>
```

The exact options evolve with the installed build. Use `/helpgen help` and tab completion to see commands accepted by that version.

NPC presentation is stored under `guides.<guide>.npc`. Position anchors are `stage`, `player`, `front`, and `side`. Facing can follow the player, the stage, or fixed yaw/pitch. Unsupported cosmetic properties are skipped on older server APIs.

Pose values use Bukkit pose names such as `standing`, `sneaking`, `sleeping`, `swimming`, `fall_flying`, `spin_attack`, `long_jumping`, and `dying`. A server/entity that does not support a pose safely keeps its normal pose.

Guide modes and camera options are documented in the Persian usage guide. `/helpgen config browse <path>` opens a selected section of the recursive settings GUI. From the editor menu, choose a stage to open its settings, preview it, or add another stage by entering its ID in chat.

## Permissions

| Permission | Default | Purpose |
| --- | --- | --- |
| `helpgen.admin` | Operators | Open admin screens and change plugin settings. |
| `helpgen.tutorial` | Everyone | Start tutorials and claim tutorial rewards. |
| `helpgen.help` | Everyone | Start personal guides. |

The server's command permission check applies to each declared command. Assign permissions with your server's permissions plugin if operators need to grant separate access to administrators and players.
