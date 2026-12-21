# Rewards and delivery

**HelpGen 1.0.0** · Reference · 09 / 14 · [Contents](../index.md)

Enable rewards explicitly. Money uses Vault plus an economy provider. Item slots accept strings like `DIAMOND 2` or serialized Bukkit items copied in the editor. Overflow is saved for `/tutorial rewards`. Reward commands run as console with {player} and {uuid} substitutions. A once-only claim is saved before delivery. If an external provider fails, check the logged UUID and tutorial and reconcile the partial delivery manually. A preview never pays out.

## Completion fields

Use the following keys inside a lesson. For example, `/hg view set mine reward.xp 15` changes the XP amount. Check the [reward lesson](../learn/10-rewards.md) for a preview and a real claim test.

| Path | Default | Value and effect |
| --- | --- | --- |
| `reward.enabled` | `false` | Turn on completion rewards. |
| `reward.once` | `true` | Single-use flag. Keep it aligned with period. |
| `reward.money` | `0` | 0–1,000,000,000 currency units. |
| `reward.xp` | `0` | 0–1,000,000 experience points. |
| `reward.message` | `&aReward received!/n&7Thanks, {player}.` | Claim notice. Use `/n` for line breaks. |
| `reward.commands` | `[]` | List of console commands. Omit the leading slash. |
| `reward.pool` | `''` | Name of a weighted item pool. |
| `reward.pick` | `0` | Random sample size from 0 to 10,000. Zero keeps all successful items. |
| `reward.choose` | `false` | Offer the viewer one item from the group. |
| `reward.period` | `once` | once, always, daily or weekly. Set once to false for repeats. |
| `reward.conditions` | `[]` | List of [predicates](actions.md) for eligibility. |
| `reward.animation` | `false` | Play the reward effect when allowed. |
| `reward.currency` | `vault` | vault, playerpoints or a trusted console command using `{player}` and `{amount}`. PlayerPoints needs whole numbers. |
| `reward.limit` | `0` | Stack cap from 0 to 2,147,483,647. Zero is uncapped. |
| `reward.chance` | `100` | Overall chance from 0 to 100 percent. |
| `reward.permission` | `''` | Optional permission node for receiving the reward. |

## Item slots and pools

`reward.items.<n>` starts at 1. The item editor groups slots in pages of 18. Use the GUI for items with custom metadata. A simple lesson fragment looks like this.

```yaml
reward:
  enabled: true
  once: true
  period: once
  items:
    '1': 'BREAD 4'
  pool: starter
  xp: 15
```

The shipped [rewards/pools.yml](https://github.com/m0hammad6335/HelpGen/blob/1.0.0/spigot/src/main/resources/rewards/pools.yml) defines `pools.starter`.

```yaml
starter:
  - '100 DIAMOND 1'
  - '60 GOLD_INGOT 3'
```

Pools contain strings such as `60 GOLD_INGOT 3`. Each entry rolls independently. `reward.pick` randomly samples successful entries plus configured items. `reward.limit` caps the number of stacks. Zero disables each limit. `reward.choose` lets the viewer choose a single item from a group. The daily and weekly periods use elapsed 24-hour and 168-hour windows. For single-use rewards set period to once and once to true. A plugin cannot atomically transact with an external economy or command provider.

With the example above, a qualifying player receives bread, a diamond and XP, plus a 60% chance of three gold ingots. Use `steps.<id>.reward-pool` for a stage payout. Check branches and retries before attaching value to an intermediate step.

---

[← Previous · Conditions and actions](actions.md) · [Contents](../index.md) · [Next · Catalog and menu design →](menus.md)
