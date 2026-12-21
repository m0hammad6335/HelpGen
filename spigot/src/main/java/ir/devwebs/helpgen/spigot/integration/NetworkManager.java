package ir.devwebs.helpgen.spigot.integration;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.playback.Session;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.*;
import java.util.UUID;

/**
 * <------------------------------------------------------------------------>
 * | Transfer a stage cursor through shared storage before requesting a     |
 * | proxy connection.                                                      |
 * >------------------------------------------------------------------------<
 */
public final class NetworkManager {
    private final HelpGen plugin;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize NetworkManager with plugin.                                 |
     * >------------------------------------------------------------------------<
     */
    public NetworkManager(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Register the outgoing proxy messaging channel only.                    |
     * >------------------------------------------------------------------------<
     */
    public void register() {
        Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, "BungeeCord");
    }

    /**
     * <------------------------------------------------------------------------>
     * | The destination alone consumes the marker, preventing proxy loops on   |
     * | re-entry.                                                              |
     * >------------------------------------------------------------------------<
     */
    public void transfer(Session session, String server) throws Exception {
        if (!plugin.settings().getBoolean("settings.network")
                || server.equals(plugin.settings().getString("settings.server-name"))) return;
        Player player = session.player;
        UUID id = player.getUniqueId();
        session.run.pause(true);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeUTF("Connect");
            out.writeUTF(server);
        }
        plugin.records()
                .update(
                        id,
                        record -> {
                            session.checkpoint(record);
                            record.set("transfer.server", server);
                            record.set("transfer.at", System.currentTimeMillis());
                        },
                        () -> {
                            if (player.isOnline()
                                    && plugin.playback().sessions.get(id) == session) {
                                plugin.playback().stop(id);
                                player.sendPluginMessage(plugin, "BungeeCord", bytes.toByteArray());
                            }
                        });
    }

    /**
     * <------------------------------------------------------------------------>
     * | Claim an incoming tutorial handoff for this server.                    |
     * >------------------------------------------------------------------------<
     */
    public boolean receive(Player player) {
        UUID id = player.getUniqueId();
        if (!plugin.settings().getBoolean("settings.network")) return false;
        String server = plugin.data(id).getString("transfer.server", "");
        if (server.isEmpty() || !server.equals(plugin.settings().getString("settings.server-name")))
            return false;
        if (System.currentTimeMillis() - plugin.data(id).getLong("transfer.at") > 120000)
            return false;
        String lesson = plugin.data(id).getString("resume.id", "");
        plugin.tasks()
                .later(
                        player,
                        () -> {
                            try {
                                plugin.save(id, record -> record.set("transfer", null));
                                plugin.playback().launch(player, lesson, false, true, "");
                            } catch (Exception failure) {
                                plugin.getLogger().warning(Lang.log("network", failure));
                            }
                        },
                        10);
        return true;
    }
}
