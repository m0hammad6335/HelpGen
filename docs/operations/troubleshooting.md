# Troubleshooting a live server

**HelpGen 1.0.0** · Operations · 02 / 4 · [Contents](../index.md)

Collect the exact build, server version, lesson ID, stage ID, first error and a minimal reproduction. Remove web keys, database credentials and player data before sharing a report. Work on a backup when changing storage or payouts.

## A reload rejects my file

1. Check indentation, duplicate keys and quoted strings. Locate the first error in the console.
2. Compare the edited section to the [file map](../reference/settings.md). A split file contains the section body. A second wrapper such as `menu:` around `menus/tutorial.yml` changes the path.
3. Check that stage IDs are unique, every branch resolves and frame and caption indexes are consecutive. Time values need the lowercase `s`.
4. Run `/hg reload`, then `/hg validate`. Read one changed value and start a fresh run.

## NPC spawn was denied

For a native guide, the plugin calls the world's spawn method and checks `isValid()` on the returned entity. This message means the check failed. It does not identify which rule or plugin intervened.

- Test near the player in a loaded, permitted area. Check the first frame and stage destination as well as `npc.spawn`. Old absolute coordinates can point at a different world or a remote chunk.
- Try a simple guide with no custom mob provider on a test server.

```text
/hg npc create guide_probe
/hg npc set guide_probe npc.type VILLAGER
/hg npc set guide_probe npc.spawn @here
/hg npc loc guide_probe intro
/hg npc preview guide_probe
```

- If the probe succeeds, compare its location, region, type, route and actor provider to the failing lesson. Inspect server and protection-plugin logs for cancelled spawns. Keep production protections in place.
- For a player model, verify [Citizens or the packet setup](integrations.md). A missing skin and a failed entity spawn have different causes.

## A stage never advances

Check the first unmet [task](../reference/tasks.md). Open and close are separate observations. Command, screen and exit can be three independent requirements. Use the target inventory in the correct world. Test for a waiting caption click, a radius gate, a quiz or a retry loop. A locked camera can make a visit requirement impossible.

## The display moves incorrectly

For View, start with `front` and `view.follow-ticks: 1`. A fixed or block anchor stays put. Test at normal server tick rate. For Spect, check the stage overrides, motion effects and tracking. A stationary strict shot needs lock on and look off. Test the actual client because interpolation and latency affect the result.

## A lesson is missing

Check `settings.enabled`, the lesson’s `enabled`, `draft`, `menu.visible`, permissions, prerequisites and conditions. Check later catalog pages and the configured slot. On upgrades, read the current `handbook.<mode>.lesson` before assuming the course ID.

## A reward is missing

Check preview status, eligibility, cooldown window, chance, previous claims and `/tutorial rewards`. Look for a failed provider operation before manually granting anything. A partial external delivery may already have succeeded. See [delivery rules](../reference/rewards.md).

## The docs work but the editor is unreachable

Use [local editor setup](integrations.md). Check the configured port, running instance and current session key. GitHub Pages serves the handbook independently of your Minecraft process.

---

[← Previous · Optional integrations and local editor](integrations.md) · [Contents](../index.md) · [Next · HelpGen feature guide →](features.md)
