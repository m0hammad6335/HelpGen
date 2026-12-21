package ir.devwebs.helpgen.spigot.engine;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.*;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Shared declarative language for stage entry, outcomes, animation cues  |
 * | and rewards.                                                           |
 * >------------------------------------------------------------------------<
 */
public final class ActionManager {
    private final HelpGen plugin;
    private final Session session;
    private final Player player;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize ActionManager with plugin, session.                         |
     * >------------------------------------------------------------------------<
     */
    public ActionManager(HelpGen plugin, Session session) {
        this.plugin = plugin;
        this.session = session;
        this.player = session.player;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Prefix any predicate with ! to invert it. Unknown extensions fail      |
     * | closed.                                                                |
     * >------------------------------------------------------------------------<
     */
    public boolean matches(List<String> conditions) {
        for (String line : conditions) {
            boolean invert = line.startsWith("!");
            String[] parts = line.substring(invert ? 1 : 0).split(" ", 2);
            String value = parts.length == 2 ? parts[1] : "";
            boolean ok;
            switch (parts[0]) {
                case "permission":
                    ok = player.hasPermission(value);
                    break;
                case "group":
                    ok = plugin.hooks().inGroup(player, value);
                    break;
                case "level":
                    ok = player.getLevel() >= Integer.parseInt(value);
                    break;
                case "runs":
                    ok =
                            plugin.playback().completions(player.getUniqueId(), session.id)
                                    >= Integer.parseInt(value);
                    break;
                case "choice":
                    ok = session.objectives.answer() == Integer.parseInt(value);
                    break;
                case "completed":
                    ok = plugin.playback().completions(player.getUniqueId(), value) > 0;
                    break;
                case "world":
                    ok = player.getWorld().getName().equalsIgnoreCase(value);
                    break;
                case "region":
                    ok = plugin.hooks().inRegion(player, value);
                    break;
                case "item":
                    ItemStack required = plugin.hooks().item(value);
                    ok = player.getInventory().containsAtLeast(required, required.getAmount());
                    break;
                default:
                    ok =
                            plugin.playback()
                                    .extensions
                                    .run(session, "condition", line.substring(invert ? 1 : 0));
            }
            if (ok == invert) return false;
        }
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply authored actions in list order.                                  |
     * >------------------------------------------------------------------------<
     */
    public void run(List<String> list) throws Exception {
        for (String line : list) execute(line);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Previews may animate but never dispatch commands or grant benefits.    |
     * >------------------------------------------------------------------------<
     */
    public void execute(String line) throws Exception {
        if (line == null || line.isEmpty()) return;
        String[] parts = line.split(" ", 2);
        String arg = parts.length == 2 ? parts[1] : "";
        switch (parts[0]) {
            case "sound":
                if (!session.reduced("sound"))
                    player.playSound(
                            player.getLocation(),
                            arg,
                            (float) plugin.settings().getDouble("playback.volume", 1),
                            (float) plugin.settings().getDouble("playback.pitch", 1));
                return;
            case "message":
                player.sendMessage(session.format(arg));
                return;
            case "title":
                player.sendTitle(session.format(arg), "", 5, 40, 5);
                return;
            case "particle":
                if (!session.reduced("effects"))
                    player.spawnParticle(
                            Particle.valueOf(arg),
                            player.getLocation().add(0, 1, 0),
                            15,
                            .4,
                            .4,
                            .4);
                return;
            case "emote":
                session.visuals.emote(arg);
                return;
            case "animation":
                plugin.playback().extensions.run(session, "animation", arg);
                return;
            default:
                break;
        }
        if (session.preview) return;
        switch (parts[0]) {
            case "effect":
                String[] effect = arg.split(" ");
                PotionEffectType type = PotionEffectType.getByName(effect[0]);
                Schema.require(type != null && effect.length == 2, "Expected effect NAME 2s");
                player.addPotionEffect(
                        new PotionEffect(
                                type, ir.devwebs.helpgen.core.Timeline.ticks(effect[1]), 0));
                break;
            case "money":
                plugin.hooks()
                        .currency(
                                player,
                                session.config.getString("reward.currency", "vault"),
                                Double.parseDouble(arg));
                break;
            case "xp":
                player.giveExp(Integer.parseInt(arg));
                break;
            case "item":
                plugin.mail().give(player, plugin.hooks().item(arg));
                break;
            case "permission":
                plugin.hooks().permission(player, arg);
                break;
            case "reward":
                plugin.playback().extensions.run(session, "reward", arg);
                break;
            case "pool":
                plugin.mail().pool(session, arg);
                break;
            case "command":
                Bukkit.dispatchCommand(
                        Bukkit.getConsoleSender(),
                        arg.replaceFirst("^/", "")
                                .replace("{player}", player.getName())
                                .replace("{uuid}", player.getUniqueId().toString()));
                break;
            case "tutorial":
                plugin.tasks()
                        .later(player, () -> plugin.playback().start(player.getUniqueId(), arg), 2);
                break;
            default:
                plugin.playback().extensions.run(session, "action", line);
        }
    }
}
