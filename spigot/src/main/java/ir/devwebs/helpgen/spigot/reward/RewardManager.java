package ir.devwebs.helpgen.spigot.reward;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Delivery follows a saved claim. External commands cannot be rolled     |
 * | back safely.                                                           |
 * >------------------------------------------------------------------------<
 */
public final class RewardManager {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the RewardManager utility class.              |
     * >------------------------------------------------------------------------<
     */
    private RewardManager() {}

    /**
     * <------------------------------------------------------------------------>
     * | Validate the material and stack size before constructing a reward.     |
     * >------------------------------------------------------------------------<
     */
    public static ItemStack parse(String spec) {
        String[] parts = spec.trim().split("[ :]+");
        Material material = Material.matchMaterial(parts[0]);
        Schema.require(
                material != null && material.isItem() && !material.isAir(),
                "Invalid item: " + spec);
        int amount = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
        Schema.require(amount > 0 && amount <= material.getMaxStackSize(), "Invalid item amount");
        return new ItemStack(material, amount);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Clone stored items to keep their metadata isolated from inventory      |
     * | changes.                                                               |
     * >------------------------------------------------------------------------<
     */
    public static ItemStack item(ConfigurationSection t, int slot) {
        Object value = t.get("reward.items." + slot);
        if (value == null) return null;
        return value instanceof ItemStack ? ((ItemStack) value).clone() : parse(value.toString());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep money and external commands outside the inventory grant loop.     |
     * >------------------------------------------------------------------------<
     */
    public static void external(HelpGen plugin, Player player, ConfigurationSection t)
            throws Exception {
        double money = t.getDouble("reward.money");
        if (money > 0)
            plugin.hooks().currency(player, t.getString("reward.currency", "vault"), money);
        player.giveExp(t.getInt("reward.xp"));
        String permission = t.getString("reward.permission", "");
        if (!permission.isEmpty()) plugin.hooks().permission(player, permission);
        for (String command : t.getStringList("reward.commands")) {
            String expanded =
                    command.replace("{player}", player.getName())
                            .replace("{uuid}", player.getUniqueId().toString());
            if (!Bukkit.dispatchCommand(
                    Bukkit.getConsoleSender(), expanded.replaceFirst("^/", ""))) {
                throw new IllegalStateException("Unknown reward command: " + command);
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Require an explicit successful response from the active Vault          |
     * | provider.                                                              |
     * >------------------------------------------------------------------------<
     */
    public static void deposit(Player player, double amount) throws Exception {
        Class<?> economy = Class.forName("net.milkbowl.vault.economy.Economy");
        RegisteredServiceProvider<?> registration =
                Bukkit.getServicesManager().getRegistration(economy);
        if (registration == null)
            throw new IllegalStateException("Vault economy provider unavailable");
        Object response =
                economy.getMethod("depositPlayer", OfflinePlayer.class, double.class)
                        .invoke(registration.getProvider(), player, amount);
        if (!Boolean.TRUE.equals(
                response.getClass().getMethod("transactionSuccess").invoke(response))) {
            throw new IllegalStateException("Vault deposit failed");
        }
    }
}
