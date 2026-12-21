# Require actions in the right order

**HelpGen 1.0.0** · Course · 08 / 12 · [Contents](../index.md)

In the workshop, players must check their progress, open a particular chest and inspect an anvil. Use a View stage so the learner can interact normally with the world. Place a single chest and an anvil nearby and confirm that a regular player can use both.

## Require a complete menu visit

```text
/hg view text harbor_walk workshop 1 3s &eCheck your progress, then inspect the tools.
/hg view task harbor_walk workshop 1 command /tutorial progress => Type /tutorial progress
/hg view task harbor_walk workshop 2 menu progress => Inspect the progress screen.
/hg view task harbor_walk workshop 3 exit progress => Press Escape to return to the pier.
```

Each entry has a matching rule and a hint separated by `=>`. Typing the command, opening the screen and returning to gameplay are distinct events. Visiting the screen through a different route first leaves the command requirement pending.

## Bind two real blocks

Aim at the chest within targeting range and run both commands without moving the crosshair.

```text
/hg view task harbor_walk workshop 4 open CHEST @target => Open the chest beside the pier.
/hg view task harbor_walk workshop 5 close CHEST @target => Close the chest.
```

Aim at the anvil and finish the sequence.

```text
/hg view task harbor_walk workshop 6 open ANVIL @target => Inspect the anvil.
/hg view task harbor_walk workshop 7 close ANVIL @target => Close the anvil.
```

The editor resolves `@target` when you write the task. Rebind both entries if you move a workstation. In YAML the stored rules under `steps.workshop.tasks` look like this pair, using example coordinates.

```yaml
tasks:
  - 'open CHEST @ world 120 64 -30 => Open the pier chest.'
  - 'close CHEST @ world 120 64 -30 => Close the pier chest.'
```

## Test the failure cases

- Open the chest first. The progress command should still be required.
- Type `/tutorial progress` and leave the screen open. The next block task should wait until you exit.
- Open a different chest. The bound chest should still be required.
- Finish all seven actions. Allow the caption to finish and check that `debrief` begins.

Use a normal run for the final test because preview controls can bypass gates. To remove an entry, use `/hg view task harbor_walk workshop 7 clear`. Re-add it for the course.

**Extension.** For staff training, `applied` checks successful HelpGen edits. A `button` rule can require a particular menu slot. Compare the opening exercises in `docs_view` and consult the [task reference](../reference/tasks.md) for additional events.

---

[← Previous · Lead players with an NPC](07-npc.md) · [Contents](../index.md) · [Next · Ask a question and route the answer →](09-branching.md)
