# Build and test a complete harbor tour

**HelpGen 1.0.0** · Course · 12 / 12 · [Contents](../index.md)

Rebuild the tour independently with one portable file. This version uses a fresh ID, `harbor_lab`, so you can keep your earlier work. It starts with relative positions and accepts any chest and anvil. Bind your own world positions in the second pass.

## 1. Save a working draft

Create `help/view/harbor_lab.yml`. Use the entire block as a new file.

```yaml
mode: view
draft: true
enabled: true
category: Harbor
menu:
  title: '&6Harbor Lab'
  icon: COMPASS
  visible: true
  lore:
    - '&7Meet Finley and inspect the pier.'
    - '&eBring access to a chest and an anvil.'
controls:
  skip: false
  timeout: 0s
display:
  chat: true
  hologram: true
view:
  anchor: front
  distance: 2.5
  height: 0.35
  follow-ticks: 1
camera:
  strict-lock: true
npc:
  type: VILLAGER
  name: '&6Finley'
  label: '&eHarbor guide'
  speed: 2.5
  require-click: true
reward:
  enabled: true
  period: once
  once: true
  xp: 5
  items:
    '1': 'BREAD 2'
  message: '&6Tour complete!/n&fThanks for helping, {player}.'
order: [intro, lookout, meet, dock, workshop, debrief]
steps:
  intro:
    texts:
      '1': {time: 4s, message: '&bWelcome, {player}!'}
      '2': {time: 3s, message: '&fLook toward the workshop.'}
  lookout:
    mode: spect
    loc: here
    camera-lock: 'true'
    allow-look: 'false'
    motion: SMOOTH
    texts:
      '1': {time: 4s, message: '&eRemember the way to the pier.'}
  meet:
    mode: npc
    loc: here
    texts:
      '1': {time: 2s, message: '&fRight-click Finley to continue.'}
  dock:
    mode: npc
    loc: here
    npc-click: 'false'
    texts:
      '1': {time: 3s, message: '&eFind a chest and an anvil.'}
  workshop:
    mode: view
    texts:
      '1': {time: 3s, message: '&bCheck your progress, then inspect the tools.'}
    tasks:
      - 'command /tutorial progress => Type /tutorial progress'
      - 'menu progress => Inspect the progress screen.'
      - 'exit progress => Press Escape to return to the game.'
      - 'open CHEST => Open a chest.'
      - 'close CHEST => Close the chest.'
      - 'open ANVIL => Open an anvil.'
      - 'close ANVIL => Close the anvil.'
  debrief:
    texts:
      '1': {time: 3s, message: '&bOne last question.'}
    question: 'Which station did you open last?'
    answers: [Chest, Anvil]
    correct: 2
    deadline: 30s
    failure: retry
```

## 2. Make the tour belong to your world

Run `/hg reload` and `/hg validate harbor_lab`. Start `/hg view preview harbor_lab` in an open space. Both NPC stages initially resolve to the same place. To see the guide walk, end the preview and capture distinct locations.

| Stand here | Run this command |
| --- | --- |
| Above the pier, facing the entrance | `/hg view frame harbor_lab lookout 1 2.5s` |
| At a second viewpoint facing the workshop | `/hg view loc harbor_lab lookout` |
| Where the guide should greet players | `/hg view loc harbor_lab meet` |
| At the workshop door | `/hg view loc harbor_lab dock` |

For exact stations, repeat [the targeting exercise](08-tasks.md) using `harbor_lab` in commands 4 through 7. Validate and preview again.

## 3. Run acceptance tests

On the test server, run `/hg publish harbor_lab`. Have an ordinary player start `/tutorial harbor_lab` near the greeting point.

| Test | Expected result |
| --- | --- |
| Stop during the camera shot | Original game mode and controls return. |
| Start again and wait beside Finley | The greeting waits for a right-click. |
| Click, then follow | The guide moves to the saved door and the workshop opens after the caption. |
| Open the anvil first | Progress is still required. |
| Complete the sequence and answer Chest | The quiz repeats. |
| Answer Anvil | The session ends and the first eligible completion awards the configured reward. |
| Complete the course again | The same account receives no second payout. |

Inspect `/hg analytics harbor_lab` and return the lab to draft with `/hg draft harbor_lab` if it was only for testing.

**Where to go next.** Use the [command reference](../reference/commands.md) for editing shortcuts, [settings](../reference/settings.md) for server-wide changes and [task rules](../reference/tasks.md) to replace the workshop with a challenge from your own server.

---

[← Previous · Publish, monitor and recover](11-publish.md) · [Contents](../index.md) · [Next · Player commands →](../reference/player.md)
