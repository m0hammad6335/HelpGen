package ir.devwebs.helpgen.spigot.objective;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.editor.Editor;
import ir.devwebs.helpgen.spigot.playback.Session;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <------------------------------------------------------------------------>
 * | Invite-only teams. Objective credit is shared only at the same lesson  |
 * | and stage.                                                             |
 * >------------------------------------------------------------------------<
 */
public final class PartyManager {
    private final HelpGen plugin;
    private final Map<UUID, UUID> teams = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> invites = new ConcurrentHashMap<>();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize PartyManager with plugin.                                   |
     * >------------------------------------------------------------------------<
     */
    public PartyManager(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Handle invitations, membership and synchronized lesson starts.         |
     * >------------------------------------------------------------------------<
     */
    public void command(Player player, String[] args) {
        UUID id = player.getUniqueId();
        Schema.require(
                args.length > 1, "/tutorial party invite <player> | accept | leave | start <id>");
        switch (args[1]) {
            case "invite":
                Player target = Bukkit.getPlayerExact(Editor.join(args, 2));
                Schema.require(target != null && !player.equals(target), "Player unavailable");
                teams.putIfAbsent(id, id);
                invites.put(target.getUniqueId(), teams.get(id));
                Lang.send(target, "chat.invite", player.getName());
                break;
            case "accept":
                UUID leader = invites.remove(id);
                Schema.require(leader != null && teams.containsKey(leader), "No pending invite");
                teams.put(id, leader);
                break;
            case "leave":
                leave(id);
                break;
            case "start":
                String lesson = Editor.join(args, 2);
                Schema.require(
                        id.equals(teams.get(id))
                                && plugin.settings().getBoolean("tutorials." + lesson + ".party"),
                        "Leader / co-op lesson required");
                teams.forEach(
                        (member, owner) -> {
                            Player p = Bukkit.getPlayer(member);
                            if (owner.equals(id) && p != null)
                                plugin.tasks()
                                        .later(p, () -> plugin.playback().start(member, lesson), 1);
                        });
                break;
            default:
                throw new IllegalArgumentException("Invalid party command");
        }
        Lang.send(player, "chat.party", args[1]);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply shared progress only to matching stages in the same team.        |
     * >------------------------------------------------------------------------<
     */
    public void credit(Session source, int amount) {
        UUID team = teams.get(source.player.getUniqueId());
        if (team == null || !source.config.getBoolean("party")) return;
        for (Session other : plugin.playback().sessions.values()) {
            if (other != source
                    && team.equals(teams.get(other.player.getUniqueId()))
                    && source.id.equals(other.id)
                    && source.stageId().equals(other.stageId())) other.objectives.share(amount);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Remove stale membership and invitations when the team leader leaves.   |
     * >------------------------------------------------------------------------<
     */
    public void leave(UUID id) {
        teams.remove(id);
        teams.values().removeIf(id::equals);
        invites.remove(id);
        invites.values().removeIf(id::equals);
    }
}
