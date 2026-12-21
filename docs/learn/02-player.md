# Take a lesson as a player

**HelpGen 1.0.0** · Course · 02 / 12 · [Contents](../index.md)

Start where a new player starts. The `helpgen.use` permission defaults to everyone. Staff commands require `helpgen.admin`, which defaults to operators. Use an ordinary account for this exercise or open `/tutorial docs_player` directly as an operator.

## Follow the handbook

1. Run `/tutorial use` as a player. The first prompt asks you to open the catalog.
2. Type `/tutorial`. Inspect the lesson cards, then press Escape to return to the game. Starting another lesson from a card can interrupt the exercise.
3. Follow the prompts through the progress screen, settings and mailbox. If the prompt stays on screen, read the current objective. Opening and leaving a menu are separate actions.

With admin access, run `/tutorial use view` to learn the authoring tools. First type `/hg menu`, inspect the home screen and close it. When the course asks for a particular settings button, open the menu again and click that button. Jumping straight to the destination by command misses the click.

The operator course also has `/tutorial use npc` and `/tutorial use spect` variants. Keep a chest and an anvil nearby for the practical tasks. On an upgraded installation, check `menus/handbook.yml` for the active course IDs.

## Learn the controls

| Goal | Command |
| --- | --- |
| Browse by category | `/tutorial categories` |
| Start a particular lesson | `/tutorial docs_player` |
| Pause and continue when allowed | `/tutorial pause`, then `/tutorial resume` |
| Review accessibility settings | `/tutorial access` |
| Review your progress and past runs | `/tutorial progress`, `/tutorial history` |
| Open your rewards mailbox | `/tutorial rewards` |
| Leave a session | `/tutorial stop` |

## Compare three presentations

Use `/tutorial docs view`, `/tutorial docs spect` or `/tutorial docs npc` as an operator. Stop between attempts. The opening dashboard exercise uses View so you can move freely. Other stages switch to a camera or a guide.

**Checkpoint.** Explain why opening the correct menu too early can leave a lesson waiting. You will build that same check in [ordered tasks](08-tasks.md).

---

[← Previous · Install HelpGen 1.0.0](01-install.md) · [Contents](../index.md) · [Next · Create your first draft →](03-first-lesson.md)
