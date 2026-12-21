# Publish, monitor and recover

**HelpGen 1.0.0** · Course · 11 / 12 · [Contents](../index.md)

Run the release rehearsal on a test server first. Keep a record of the lesson ID, the backup number and any coordinates specific to that world.

## Prepare a restore point

```text
/hg backup
/hg history harbor_walk
/hg validate harbor_walk
/hg view preview harbor_walk
```

Record the newest backup number. Watch one complete preview without jumping. Confirm that the real guide can reach the workshop, both target blocks are accessible and the quiz has a valid exit. Validation checks configuration and locations. A walk through the world reveals obstructions and permission problems.

## Give the lesson a public entry point

Check that your chosen shortcut is available on the server. Add it once, without the leading slash in its value.

```text
/hg view command harbor_walk harborwalk
/hg publish harbor_walk
```

Publication validates the lesson, clears `draft` and increments `revision`. With the lesson enabled and `menu.visible` true, try the catalog as a regular player. Test `/tutorial harbor_walk` and the shortcut `/harborwalk` in separate runs. If an account cannot start, check `permission`, `requires`, `conditions` and `cooldown`.

## Observe a normal run

Use `/hg analytics harbor_walk` after a player tries the lesson. Compare the report before and after a successful run. Check `/hg performance` while players are active. Ask a tester to repeat the route using only the on-screen hints. If learners stall at the workshop, confirm that both open and close tasks point to the current blocks.

## Recover or move a lesson

| Situation | Action |
| --- | --- |
| Take a lesson out of public circulation | `/hg draft harbor_walk` |
| Try a change privately | `/hg duplicate harbor_walk harbor_v2` |
| Save a portable snapshot | `/hg export harbor_walk` writes `exports/harbor_walk.yml` |
| Read that snapshot under a new ID | `/hg import harbor_walk harbor_copy` |
| Restore a previous configuration | Read `/hg history harbor_walk`, then use `/hg rollback harbor_walk <backup-number>` |

Use the numeric backup identifier from history. The lesson's `revision` counts publications separately. Check the restored publication state, validate again and replay the affected stages. A configuration rollback cannot retract items already delivered.

Duplicates and imported lessons start as drafts with cleared command aliases. Exports wrap the saved data in `value`. Use the import command for that format and review world names, coordinates and reward commands before publishing.

---

[← Previous · Reward the first completion](10-rewards.md) · [Contents](../index.md) · [Next · Build and test a complete harbor tour →](12-capstone.md)
