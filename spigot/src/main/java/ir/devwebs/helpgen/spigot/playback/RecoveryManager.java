package ir.devwebs.helpgen.spigot.playback;

import ir.devwebs.helpgen.core.storage.Filesafe;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.camera.Locations;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.platform.TaskScheduler;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.boss.KeyedBossBar;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.io.File;
import java.nio.file.Files;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | A crash journal is written before entering spectate or replacing       |
 * | practice gear.                                                         |
 * >------------------------------------------------------------------------<
 */
public final class RecoveryManager {
    private final HelpGen plugin;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize RecoveryManager with plugin.                                |
     * >------------------------------------------------------------------------<
     */
    public RecoveryManager(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep each recovery journal under its owner’s UUID.                     |
     * >------------------------------------------------------------------------<
     */
    private File file(Player player) {
        return new File(plugin.getDataFolder(), "recovery/" + player.getUniqueId() + ".yml");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Snapshot only disposable inventory for practice. Normal rewards        |
     * | survive recovery.                                                      |
     * >------------------------------------------------------------------------<
     */
    public void capture(Player p, boolean practice) throws Exception {
        if (!practice && !plugin.settings().getBoolean("settings.recovery")) return;
        File file = file(p);
        Schema.require(!file.exists(), "A pending session must be restored first");
        YamlConfiguration backup = new YamlConfiguration();
        backup.set("mode", p.getGameMode().name());
        backup.set("position", Locations.pack(p.getLocation()));
        backup.set("flight", p.getAllowFlight());
        backup.set("flying", p.isFlying());
        backup.set("walk", (double) p.getWalkSpeed());
        backup.set("effects", new ArrayList<>(p.getActivePotionEffects()));
        List<String> bars = new ArrayList<>();
        Bukkit.getBossBars()
                .forEachRemaining(
                        b -> {
                            if (b.getPlayers().contains(p)) bars.add(b.getKey().toString());
                        });
        backup.set("bars", bars);
        if (practice) {
            backup.set("inventory", Arrays.asList(p.getInventory().getContents()));
            backup.set("level", p.getLevel());
            backup.set("xp", (double) p.getExp());
        }
        Filesafe.save(file.toPath(), backup.saveToString());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restore before auto-start so the old snapshot cannot overwrite the     |
     * | next session.                                                          |
     * >------------------------------------------------------------------------<
     */
    public void restore(Player p) {
        File file = file(p);
        if (!file.isFile()) return;
        try {
            YamlConfiguration backup = new YamlConfiguration();
            backup.load(file);
            Location origin = Locations.read(backup.getString("position"), p.getLocation());
            p.setGameMode(GameMode.valueOf(backup.getString("mode")));
            p.setAllowFlight(backup.getBoolean("flight"));
            if (p.getAllowFlight()) p.setFlying(backup.getBoolean("flying"));
            p.setWalkSpeed((float) backup.getDouble("walk"));
            if (backup.contains("inventory")) {
                p.getInventory().setContents(backup.getList("inventory").toArray(new ItemStack[0]));
                p.setLevel(backup.getInt("level"));
                p.setExp((float) backup.getDouble("xp"));
            }
            for (PotionEffect effect : p.getActivePotionEffects())
                p.removePotionEffect(effect.getType());
            for (Object effect : backup.getList("effects"))
                p.addPotionEffect((PotionEffect) effect);
            for (String value : backup.getStringList("bars")) {
                NamespacedKey key = NamespacedKey.fromString(value);
                KeyedBossBar bar = key == null ? null : Bukkit.getBossBar(key);
                if (bar != null) bar.addPlayer(p);
            }
            Schema.require(TaskScheduler.teleport(p, origin), "Recovery teleport was rejected");
            clear(p);
        } catch (Exception error) {
            plugin.getLogger().severe(Lang.log("recovery", p.getName(), error));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Remove the journal only after restoration is complete.                 |
     * >------------------------------------------------------------------------<
     */
    public void clear(Player p) throws java.io.IOException {
        Files.deleteIfExists(file(p).toPath());
    }
}
