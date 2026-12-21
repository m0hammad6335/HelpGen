# Direct a Spect camera shot

**HelpGen 1.0.0** · Course · 06 / 12 · [Contents](../index.md)

The route needs one overhead view of the workshop. Override the presentation of `lookout`. Keep using `/hg view` to edit the file because the lesson's base mode stays `view`.

```text
/hg view set harbor_walk steps.lookout.mode spect
/hg view set harbor_walk steps.lookout.camera-lock true
/hg view set harbor_walk steps.lookout.allow-look false
/hg view set harbor_walk camera.strict-lock true
/hg view set harbor_walk steps.lookout.motion SMOOTH
```

## Frame the shot

1. Stand on a safe raised platform overlooking the pier. Aim at the entrance. Run `/hg view frame harbor_walk lookout 1 2.5s`.
2. Move to a second viewpoint near the workshop. Aim at the roof and run `/hg view loc harbor_walk lookout`. Both commands capture position, yaw and pitch.
3. Run `/hg pathpreview harbor_walk lookout` to inspect the route.
4. Start `/hg view preview harbor_walk`. During the introduction, run `/hg director jump lookout` or wait for the cut.

At normal speed, the camera travels from frame 1 to the saved destination over 2.5 seconds. The five-second caption starts on arrival. On leaving Spect for a different presentation, check that you regain control at the original location.

## Add a turning point

Stand midway along the shot and run `/hg view frame harbor_walk lookout 2 1.5s`. The duration on each frame belongs to the leg **leaving** that frame.

| Leg | Duration |
| --- | --- |
| Frame 1 → frame 2 | 2.5 seconds |
| Frame 2 → destination | 1.5 seconds |

Delete frame 2 with `/hg view frame harbor_walk lookout 2 0s`. Remaining frame numbers close up automatically. Keep frame numbers consecutive when adding points.

## Test a locked shot

For a still camera remove the remaining frame with `/hg view frame harbor_walk lookout 1 0s`. With position locked, free look disabled and no moving track or dynamic camera effect, strict lock can attach the spectator to a stationary camera target. A moving shot uses a different control path.

**Checkpoint.** Move the mouse during a still preview, then leave with `/tutorial stop`. Verify game mode, movement and view control. To keep the glide in the finished tour, capture frame 1 again from your first viewpoint.

---

[← Previous · Keep View captions readable](05-view.md) · [Contents](../index.md) · [Next · Lead players with an NPC →](07-npc.md)
