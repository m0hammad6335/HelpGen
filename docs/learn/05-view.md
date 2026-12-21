# Keep View captions readable

**HelpGen 1.0.0** · Course · 05 / 12 · [Contents](../index.md)

Give the player room to move while reading the introduction. These settings apply to the lesson's View stages. The other presentations will use their own positioning rules.

```text
/hg view set harbor_walk view.anchor front
/hg view set harbor_walk view.distance 2.5
/hg view set harbor_walk view.height 0.35
/hg view set harbor_walk view.follow-ticks 1
/hg view set harbor_walk view.smart true
/hg view preview harbor_walk
```

Turn left, look up and walk toward a wall. A follow interval of 1 requests a position update each game tick. At 20 ticks per second that is about 50 ms between updates. Network and rendering delays still apply. The global `settings.refresh-ticks` controls refreshing dynamic text separately.

## Choose a frame of reference

| `view.anchor` | Where the caption appears | Useful for |
| --- | --- | --- |
| `front` | Along the player's sight line | Short directions while moving |
| `top-left`, `top-right` | Offset from the sight line by a fraction of the viewing distance | Keeping the crosshair clear |
| `fixed` | At the stage destination with side and height offsets | A sign beside an object |
| `block` | Above the center of the destination block | Marking a workstation |
| `orbit` | Around the player, with rotation set by `view.orbit-speed` | Drawing attention to an announcement |

For a corner caption, open `/hg view editor harbor_walk` and edit the `view` section. Try the following values together. Merge them into the existing section when using YAML.

```yaml
view:
  anchor: top-right
  distance: 2.5
  height: 0.0
  side: 0.0
  scale: 0.7
  follow-ticks: 1
  smart: true
```

## Try a stationary sign

Stand where the sign belongs and run `/hg view loc harbor_walk intro`. Set `view.anchor` to `fixed`, preview and walk away. The sign should stay at the saved pose. An unsaved `here` location resolves from the session origin.

**Checkpoint.** Restore `view.anchor` to `front` before continuing so later View stages follow the learner around the workshop. If only chat appears, check `display.hologram` and the viewer's accessibility settings. Use short captions so the text still fits at your chosen distance.

## Tune a native panel

On a modern server try this profile. Use smooth-ticks 0 to compare immediate position updates with one-tick interpolation. Set block-light and sky-light to -1 to restore environmental lighting. Horizontal and vertical offsets are measured relative to distance. The display lives in the world and responds to field of view and network latency.

```text
/hg view set harbor_walk view.anchor bottom-left
/hg view set harbor_walk view.background-color #151C30
/hg view set harbor_walk view.background-opacity 185
/hg view set harbor_walk view.shadow true
/hg view set harbor_walk view.scale-x 1.1
/hg view set harbor_walk view.block-light 12
/hg view set harbor_walk view.sky-light 15
/hg view set harbor_walk view.smooth-ticks 1
```

---

[← Previous · Arrange stages and captions](04-stages.md) · [Contents](../index.md) · [Next · Direct a Spect camera shot →](06-spect.md)
