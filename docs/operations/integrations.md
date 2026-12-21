# Optional integrations and local editor

**HelpGen 1.0.0** · Operations · 01 / 4 · [Contents](../index.md)

Begin with one View lesson. Enable the provider for the feature you need, restart the test server, check the provider’s startup log and try a real player session before making the feature mandatory.

## Choose a provider

| Dependency | Feature | Small test |
| --- | --- | --- |
| Citizens | Player-shaped guide using a server entity | Set `npc.type` to PLAYER and `npc.skin` to a known profile. |
| packetevents | Private packet visuals where supported | Enable `settings.private-packets` and compare two viewers. Check hitboxes independently. |
| PlaceholderAPI | External variables and the HelpGen expansion | Read the active lesson while a player is mid-run. |
| Vault and an economy plugin | Currency deposits | Use a disposable account and a small once-only payout. |
| PlayerPoints | Whole-number point deposits | Set `reward.currency` to `playerpoints` and money to 1. |
| WorldGuard | Named regions | Walk across the boundary of a region linked to a test lesson. |
| LuckPerms | Permission management | Check the actual `group.<name>` node for a group condition. |
| ItemsAdder and Oraxen | Custom items in supported actions, equipment and pools | Substitute a real ID for `ia:market:coin 3` or `oraxen:coin 3`. |
| MythicMobs | Custom guide type | Assign an installed mob key to `npc.mythic` and check its behavior. |
| Skript | Start and completion hooks | Try `start helpgen tutorial "mine" for player` or listen for `on helpgen tutorial complete`. |

For Java callbacks and provider-specific extension keys, see [events and extensions](../develop/04-events.md).

## PlaceholderAPI output

| Placeholder | Result for a player |
| --- | --- |
| `%helpgen_active%` | Active lesson ID or an empty string. |
| `%helpgen_stage%` | Current stage ID or an empty string. |
| `%helpgen_progress%` | Progress percentage for the active lesson, or zero. |
| `%helpgen_total%` | Number of registered tutorials. |
| `%helpgen_completed%` | Number of distinct completed tutorials. |
| `%helpgen_completed_mine%` | Completion count for `mine`. Replace the final ID as needed. |
| `%helpgen_rewards_pending%` | Pending mailbox count. |

## Local web editor

Studio offers per-field controls for lesson settings and the selected stage, a key and value filter, numeric limits, choices and reorderable list rows. Only changed fields are submitted. An outdated revision is rejected. Use the separate YAML form to add new structures. Credentials remain file-only. Reload the page after edits elsewhere.

1. From an administrator account run `/hg config set settings.web.enabled true` and then `/hg web`.
2. On the machine running Minecraft open `http://127.0.0.1:8787/`. Use the exact host and the configured port from the command. The editor checks the Host and Origin headers.
3. Copy the session key from the private command response or the trusted server console. Paste it into the editor login. Keep screenshots, logs and support tickets free of keys.
4. Save a small change, confirm it with `/hg config get` and reload the editor before making further changes from another interface.
5. Turn off the listener with `/hg config set settings.web.enabled false`.

The editor runs on the game server’s loopback interface. On a hosted server, your own computer’s loopback address refers to your own machine. Use the GUI or files if you have no local browser on the host. The public documentation site contains only static files.

## Cinema and proxy transfers

Generate `HelpGen-cinema.zip` with `/hg pack 46` for a client using that pack format. Supply a compatible format for other clients. Host the ZIP at a downloadable URL, set `settings.resource-pack`, enable the lesson’s `pack` and set `bars` on a stage. Test both acceptance and refusal.

For a proxy, enable BungeeCord-compatible messaging and `settings.network`. Give every backend a unique `settings.server-name`, the same lesson IDs and access to the shared player store. Put the destination server name in the stage’s `server` field. Test an interrupted transfer with a disposable player before enabling repeatable payouts.

---

[← Previous · Bundled lessons and course map](../reference/examples.md) · [Contents](../index.md) · [Next · Troubleshooting a live server →](troubleshooting.md)
