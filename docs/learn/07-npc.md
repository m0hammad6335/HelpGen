# Lead players with an NPC

**HelpGen 1.0.0** · Course · 07 / 12 · [Contents](../index.md)

Turn two consecutive stages into a walking guide. Choose a flat, loaded area near the player who will test the lesson. Pick one spot for the guide to greet visitors and another beside the workshop.

```text
/hg view set harbor_walk steps.meet.mode npc
/hg view set harbor_walk steps.dock.mode npc
/hg view set harbor_walk npc.type VILLAGER
/hg view set harbor_walk npc.name &6Finley
/hg view set harbor_walk npc.scale 0.8
/hg view set harbor_walk npc.label &6Harbor guide
/hg view set harbor_walk npc.speed 2.5
/hg view set harbor_walk npc.require-click true
/hg view set harbor_walk steps.dock.npc-click false
```

Stand at the greeting point and run `/hg view loc harbor_walk meet`. At the workshop run `/hg view loc harbor_walk dock`. A saved stage pose lets you place the guide precisely. The lesson-level `npc.spawn` supplies a fallback for `here`. Scaling depends on the available entity API.

The player should right-click Finley during the greeting. Leave time for the caption to finish. With several captions, expect a click for each one. The override on `dock` lets the second caption advance automatically.

## Draw the route

Run `/hg view wand harbor_walk meet`. Hold the wand and left-click intermediate blocks in travel order. Sneak-click to undo the last point. Keep the route clear of walls.

The **departure** stage owns these points. Finley leaves `meet`, visits the points, then heads for `dock`. You can also add a point by standing on it and running `/hg view path harbor_walk meet @here`. Use `undo` or `clear` in place of `@here` to remove the last point or the entire path.

## Record your own pace

For a second take, clear the drawn route first. Stand at the greeting point.

```text
/hg view path harbor_walk meet clear
/hg view record harbor_walk start
```

Walk to the workshop, pausing at the doorway. Once you reach the destination, run these commands.

```text
/hg view record harbor_walk stop
/hg view record harbor_walk save dock
/hg view set harbor_walk npc.recorded-speed true
```

Saving replaces the destination stage's frames and location. The recording supplies timed frames for `dock`. Preview from `meet` so you see the entire transition.

**If spawning fails.** `NPC spawn was denied` means the spawned guide failed the validity check. Inspect the spawn point or first recorded frame, test a loaded location close to you and check world restrictions and plugins that cancel spawning. Try `VILLAGER` to isolate entity compatibility.

---

[← Previous · Direct a Spect camera shot](06-spect.md) · [Contents](../index.md) · [Next · Require actions in the right order →](08-tasks.md)
