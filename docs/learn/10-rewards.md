# Reward the first completion

**HelpGen 1.0.0** · Course · 10 / 12 · [Contents](../index.md)

Give a learner two loaves and five experience points after the final check. Use a predictable reward for testing. Enable delivery last so a partially edited setup stays inactive.

```text
/hg view reward harbor_walk items.1 BREAD 2
/hg view reward harbor_walk xp 5
/hg view reward harbor_walk once true
/hg view reward harbor_walk period once
/hg view reward harbor_walk message &6Harbor Walk complete!/n&fEnjoy the bread, {player}.
/hg view reward harbor_walk enabled true
```

The message uses `/n` for a line break. The equivalent top-level section in `help/view/harbor_walk.yml` is shown below.

```yaml
reward:
  enabled: true
  once: true
  period: once
  xp: 5
  items:
    '1': 'BREAD 2'
  message: '&6Harbor Walk complete!/n&fEnjoy the bread, {player}.'
```

## Inspect the item

Run `/hg view reward harbor_walk`. The reward inventory displays 18 stacks per page. Check the bread quantity. You can copy a stack from your inventory and right-click a saved reward to remove it. To preserve custom metadata, hold the item and use `items.1 hand` in place of `items.1 BREAD 2`. Use `items.1 clear` to empty the slot.

## Decide when a reward can repeat

| `reward.period` | Eligibility after a successful claim |
| --- | --- |
| `once` | One claim when `once: true`. With `once: false` a later completion can pay again. |
| `daily` | After 24 hours |
| `weekly` | After seven days |
| `always` | Each eligible completion |

The lesson `cooldown` controls when the player can start again. The reward period independently controls when the player can earn again.

If you add more rewards, `chance` is the payout percentage from 0 to 100. A positive `pick` randomly selects up to that many stacks. A positive `limit` caps the result. Zero leaves each restriction off.

**Checkpoint.** Preview the ending and confirm that no built-in payout occurs. For the real check after publication, record the test account's bread count and experience before and after two full runs. Expect one award. If there is no inventory space, inspect `/tutorial rewards` for pending items.

---

[← Previous · Ask a question and route the answer](09-branching.md) · [Contents](../index.md) · [Next · Publish, monitor and recover →](11-publish.md)
