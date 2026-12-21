# Ask a question and route the answer

**HelpGen 1.0.0** · Course · 09 / 12 · [Contents](../index.md)

Use `debrief` to check whether the learner remembers the workshop. The last station was the anvil. Make answer 2 correct, allow 30 seconds for a response and repeat the question after a mistake.

```text
/hg view set harbor_walk steps.debrief.answers Chest|Anvil
/hg view set harbor_walk steps.debrief.question Which station did you open last?
/hg view set harbor_walk steps.debrief.correct 2
/hg view set harbor_walk steps.debrief.failure retry
/hg view set harbor_walk steps.debrief.deadline 30s
```

List entries use a vertical bar in the command editor. In a native lesson file the same fields belong inside `steps.debrief`.

```yaml
question: 'Which station did you open last?'
answers: [Chest, Anvil]
correct: 2
failure: retry
deadline: 30s
```

## Test both outcomes

Preview and jump to `debrief`. Choose the chest. The question should repeat. Choose the anvil on your next attempt and verify that the tour ends. You can also use `/tutorial answer 2` during an active question.

The response timer runs while the stage waits for a response. Use `0s` for an untimed check. Set `failure` to `stop` to end the session on failure or to a stage ID such as `workshop` to repeat the practical exercise.

## Optional lab — offer a choice

Keep the graded quiz in Harbor Walk. Make a separate draft for a choice where either answer is valid.

```text
/hg duplicate harbor_walk route_lab
/hg view add route_lab review 7
/hg view add route_lab finish 8
/hg view text route_lab review 1 4s &eYou used a chest, then an anvil.
/hg view text route_lab finish 1 3s &aThanks for visiting!
/hg view set route_lab steps.review.next debrief
/hg view set route_lab steps.debrief.correct 0
/hg view set route_lab steps.debrief.deadline 0s
/hg view set route_lab steps.debrief.question Would you like a reminder?
/hg view set route_lab steps.debrief.answers Review|Finish
/hg view set route_lab steps.debrief.branches review|finish
```

A `correct` value of 0 accepts either choice. Answer 1 leads to `review`, whose `next` returns to `debrief`. Answer 2 goes to `finish`, the final stage. Create destinations before referring to them.

**Checkpoint.** Start `/hg view preview route_lab` and jump to `debrief`. Choose Review twice and Finish once. Every deliberate loop needs a route out. See the [stage reference](../reference/stage.md) for additional routing fields.

---

[← Previous · Require actions in the right order](08-tasks.md) · [Contents](../index.md) · [Next · Reward the first completion →](10-rewards.md)
