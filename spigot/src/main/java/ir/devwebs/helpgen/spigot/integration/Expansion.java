package ir.devwebs.helpgen.spigot.integration;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.menu.PlayerMenus;
import ir.devwebs.helpgen.spigot.playback.Session;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;

import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * <------------------------------------------------------------------------>
 * | Exposes only data for the player whose placeholders are being          |
 * | resolved.                                                              |
 * >------------------------------------------------------------------------<
 */
public final class Expansion extends PlaceholderExpansion {
    private final HelpGen plugin;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Expansion with plugin.                                      |
     * >------------------------------------------------------------------------<
     */
    public Expansion(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve get identifier for expansion.                                  |
     * >------------------------------------------------------------------------<
     */
    @Override
    public String getIdentifier() {
        return "helpgen";
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve get author for expansion.                                      |
     * >------------------------------------------------------------------------<
     */
    @Override
    public String getAuthor() {
        return "m0hammad6335";
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve get version for expansion.                                     |
     * >------------------------------------------------------------------------<
     */
    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the persist for this expansion.                                 |
     * >------------------------------------------------------------------------<
     */
    @Override
    public boolean persist() {
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve built-in player and tutorial placeholders for the requesting   |
     * | viewer.                                                                |
     * >------------------------------------------------------------------------<
     */
    @Override
    public String onPlaceholderRequest(Player player, String key) {
        if (player == null) return "";
        UUID id = player.getUniqueId();
        Session active = plugin.playback().sessions.get(id);
        switch (key) {
            case "active":
                return active == null ? "" : active.id;
            case "stage":
                return active == null ? "" : active.stageId();
            case "progress":
                return active == null
                        ? "0"
                        : String.valueOf(PlayerMenus.percent(plugin, player, active.id));
            case "total":
                return String.valueOf(plugin.playback().tutorials().size());
            case "completed":
                return String.valueOf(
                        plugin.playback().tutorials().stream()
                                .filter(t -> plugin.playback().completions(id, t) > 0)
                                .count());
            case "rewards_pending":
                return String.valueOf(plugin.mail().pending(id));
            default:
                if (key.startsWith("completed_"))
                    return String.valueOf(plugin.playback().completions(id, key.substring(10)));
                return null;
        }
    }
}
