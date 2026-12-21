# Create your first draft

**HelpGen 1.0.0** · Course · 03 / 12 · [Contents](../index.md)

Build a private lesson with one timed caption. Use the ID `harbor_walk` throughout the course. IDs are shared across modes. Choose up to 40 lowercase letters, digits, underscores or hyphens and keep the ID stable when changing the display name.

## Start with a file

Check that the ID is unused. Create `help/view/harbor_walk.yml` with the following content.

```yaml
mode: view
draft: true
category: Harbor
menu:
  title: '&6Harbor Walk'
  icon: COMPASS
controls:
  skip: false
  timeout: 0s
display:
  chat: true
  hologram: true
steps:
  intro:
    texts:
      '1':
        time: 5s
        message: '&bWelcome, {player}! Look toward the docks.'
```

Save with spaces for indentation. Quoting the text protects the leading color code. The key `'1'` identifies the first caption, `5s` is its duration and `{player}` expands for the viewer. A zero session timeout gives learners time to complete future exercises.

```text
/hg reload
/hg validate harbor_walk
/hg view preview harbor_walk
```

Look for your name in chat and in front of you. The preview should finish after the caption. A normal player should have no public card for this draft.

## Change one setting three ways

| Method | Set the viewing distance |
| --- | --- |
| Lesson command | `/hg view set harbor_walk view.distance 2.5` |
| Configuration editor | Run `/hg config` and navigate through `tutorials → harbor_walk → view → distance`. Click the value and enter `2.5` in chat. |
| File | Add `view: {distance: 2.5}` at the top level, or edit the existing `view` section. Save and run `/hg reload`. |

Read back with `/hg config get tutorials.harbor_walk.view.distance`. Use one editor at a time. Reopen the file after in-game edits because HelpGen may write a fully expanded lesson, including default values and explicit ordering.

Many bundled examples use the compact `stages`, `lines` and `options` format. This course uses native `steps` and `texts`. Keep one format per file. See the [lesson reference](../reference/lesson.md).

**Extra practice.** On a test server, try `/hg view create sandbox`, then `/hg draft sandbox` and `/hg view editor sandbox`. The create command supplies an introduction. Setting draft immediately keeps the exercise out of the public catalog during editing.

---

[← Previous · Take a lesson as a player](02-player.md) · [Contents](../index.md) · [Next · Arrange stages and captions →](04-stages.md)
