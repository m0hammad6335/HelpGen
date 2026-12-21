# Arrange stages and captions

**HelpGen 1.0.0** · Course · 04 / 12 · [Contents](../index.md)

A **lesson** owns the catalog card and completion policy. A **stage** is one stop along the route. Each stage can play several **captions** before it advances. Add the rest of the route to your existing draft.

```text
/hg view add harbor_walk lookout 2
/hg view add harbor_walk meet 3
/hg view add harbor_walk dock 4
/hg view add harbor_walk workshop 5
/hg view add harbor_walk debrief 6
```

Positions start at 1. Position 1 already contains `intro`. Use consecutive positions and unique names. These names will also identify destinations in branches and the preview director.

## Pace the introduction

```text
/hg view text harbor_walk intro 1 4s &bWelcome, {player}!
/hg view text harbor_walk intro 2 3s &fFirst, find the harbor from above.
/hg view text harbor_walk lookout 1 5s &eThe workshop sits beside the pier.
/hg view text harbor_walk meet 1 5s &fRight-click your guide to leave.
/hg view text harbor_walk dock 1 4s &fFollow me to the workbench.
/hg view text harbor_walk workshop 1 5s &eReady to try the tools?
/hg view text harbor_walk debrief 1 4s &bTime for a quick check.
```

The first command replaces caption 1. The second appends caption 2. To remove the second line, use `/hg view text harbor_walk intro 2 0s`. Later entries move up to close the gap. Restore it before proceeding.

## Inspect the timeline

Run `/hg timeline harbor_walk`. The first page holds five stage books. Use the paper in the bottom-right slot to find `debrief` on page two. Back on page one, left-click two books to swap their positions, then repeat to undo the swap. Right-click a book to inspect its fields.

If your expanded file has an `order` list, make sure it matches your intended sequence.

```yaml
order: [intro, lookout, meet, dock, workshop, debrief]
```

**Checkpoint.** Preview the lesson. At normal speed the first two captions should take about seven seconds together. All stages still use the base View presentation. The next three chapters change how different parts of the same lesson play.

---

[← Previous · Create your first draft](03-first-lesson.md) · [Contents](../index.md) · [Next · Keep View captions readable →](05-view.md)
