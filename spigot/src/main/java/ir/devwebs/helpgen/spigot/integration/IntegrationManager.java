package ir.devwebs.helpgen.spigot.integration;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.platform.Versions;
import ir.devwebs.helpgen.spigot.reward.RewardManager;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.*;

/**
 * <------------------------------------------------------------------------>
 * | Resolve optional providers lazily so uninstalled plugins do not        |
 * | prevent startup.                                                       |
 * >------------------------------------------------------------------------<
 */
public final class IntegrationManager {
    private final HelpGen plugin;
    private Runnable unregister;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize IntegrationManager with plugin.                             |
     * >------------------------------------------------------------------------<
     */
    public IntegrationManager(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Enable optional providers only when their plugins are loaded.          |
     * >------------------------------------------------------------------------<
     */
    public void register() {
        if (enabled("PlaceholderAPI")) {
            Expansion expansion = new Expansion(plugin);
            if (expansion.register()) unregister = expansion::unregister;
        }
        if (enabled("Skript")) {
            try {
                ScriptBridge.register();
            } catch (RuntimeException | LinkageError failure) {
                plugin.getLogger().warning(Lang.log("skript", failure));
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Release the registered placeholder expansion.                          |
     * >------------------------------------------------------------------------<
     */
    public void close() {
        if (unregister != null) unregister.run();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check availability before accessing an optional plugin.                |
     * >------------------------------------------------------------------------<
     */
    private boolean enabled(String name) {
        return Bukkit.getPluginManager().isPluginEnabled(name);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Require a compatible display protocol and an explicit packet opt-in.   |
     * >------------------------------------------------------------------------<
     */
    public boolean packets() {
        return plugin.settings().getBoolean("settings.private-packets")
                && enabled("packetevents")
                && Versions.MODERN;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Create the viewer-only model behind the optional provider boundary.    |
     * >------------------------------------------------------------------------<
     */
    public VirtualEntity virtual(Player p, Location loc, String type, String skin, boolean label) {
        return new Packets(p, loc, type, skin, label);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Test either a WorldGuard region or an inclusive                        |
     * | world,x1,y1,z1,x2,y2,z2 box.                                           |
     * >------------------------------------------------------------------------<
     */
    public boolean inRegion(Player p, String region) {
        if (region.contains(",")) {
            String[] parts = region.split(",");
            if (parts.length != 7 || !p.getWorld().getName().equals(parts[0])) return false;
            Location at = p.getLocation();
            double[] point = {at.getX(), at.getY(), at.getZ()};
            for (int i = 0; i < 3; i++) {
                double a = Double.parseDouble(parts[i + 1]), b = Double.parseDouble(parts[i + 4]);
                if (point[i] < Math.min(a, b) || point[i] > Math.max(a, b)) return false;
            }
            return true;
        }
        if (!enabled("WorldGuard")) return false;
        try {
            Class<?> adapter = Class.forName("com.sk89q.worldedit.bukkit.BukkitAdapter");
            Object at = adapter.getMethod("adapt", Location.class).invoke(null, p.getLocation());
            Class<?> api = Class.forName("com.sk89q.worldguard.WorldGuard");
            Object platform =
                    api.getMethod("getPlatform").invoke(api.getMethod("getInstance").invoke(null));
            Object container = platform.getClass().getMethod("getRegionContainer").invoke(platform);
            Object query = container.getClass().getMethod("createQuery").invoke(container);
            Object set =
                    query.getClass()
                            .getMethod("getApplicableRegions", at.getClass())
                            .invoke(query, at);
            for (Object entry : (Iterable<?>) set) {
                if (region.equalsIgnoreCase(
                        String.valueOf(entry.getClass().getMethod("getId").invoke(entry))))
                    return true;
            }
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("WorldGuard adapter failed", error);
        }
        return false;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve group membership through the server permission bridge.         |
     * >------------------------------------------------------------------------<
     */
    public boolean inGroup(Player player, String name) {
        return player.hasPermission("group." + name);
    }

    /**
     * <------------------------------------------------------------------------>
     * | LuckPerms handles both permanent nodes and optional duration           |
     * | arguments.                                                             |
     * >------------------------------------------------------------------------<
     */
    public void permission(Player p, String value) {
        Schema.require(enabled("LuckPerms"), "Install LuckPerms for permission rewards");
        String[] parts = value.split(" ", 2);
        String action =
                parts.length == 1
                        ? "set " + parts[0] + " true"
                        : "settemp " + parts[0] + " true " + parts[1];
        Schema.require(
                Bukkit.dispatchCommand(
                        Bukkit.getConsoleSender(),
                        "lp user " + p.getUniqueId() + " permission " + action),
                "LuckPerms unavailable");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Support optional stack counts after identifiers without splitting      |
     * | their namespace.                                                       |
     * >------------------------------------------------------------------------<
     */
    public ItemStack item(String spec) {
        String[] parts = spec.trim().split("\\s+", 2);
        String id = parts[0];
        boolean ia = id.startsWith("ia:");
        if (!ia && !id.startsWith("oraxen:")) return RewardManager.parse(spec);
        String provider = ia ? "ItemsAdder" : "Oraxen";
        Schema.require(enabled(provider), provider + " unavailable");
        try {
            ItemStack prototype;
            if (ia) {
                Class<?> api = Class.forName("dev.lone.itemsadder.api.CustomStack");
                Object entry =
                        api.getMethod("getInstance", String.class).invoke(null, id.substring(3));
                Schema.require(entry != null, "Invalid item: " + id);
                prototype = (ItemStack) api.getMethod("getItemStack").invoke(entry);
            } else {
                Class<?> api = Class.forName("io.th0rgal.oraxen.api.OraxenItems");
                Object builder =
                        api.getMethod("getItemById", String.class).invoke(null, id.substring(7));
                Schema.require(builder != null, "Invalid item: " + id);
                prototype = (ItemStack) builder.getClass().getMethod("build").invoke(builder);
            }
            Schema.require(
                    prototype != null && !prototype.getType().isAir(), "Invalid item: " + id);
            return sizedCopy(
                    prototype,
                    parts.length == 2 ? Integer.parseInt(parts[1]) : prototype.getAmount());
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(provider + " item lookup failed: " + id, error);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep reusable provider stacks unchanged while honoring authored        |
     * | quantities.                                                            |
     * >------------------------------------------------------------------------<
     */
    static ItemStack sizedCopy(ItemStack prototype, int count) {
        Schema.require(count > 0 && count <= prototype.getMaxStackSize(), "Invalid item amount");
        ItemStack result = prototype.clone();
        result.setAmount(count);
        return result;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Spawn the explicitly configured custom guide model.                    |
     * >------------------------------------------------------------------------<
     */
    public LivingEntity mythic(String id, Location at) throws Exception {
        Class<?> api = Class.forName("io.lumine.mythic.bukkit.MythicBukkit");
        Object helper = api.getMethod("getAPIHelper").invoke(api.getMethod("inst").invoke(null));
        return (LivingEntity)
                helper.getClass()
                        .getMethod("spawnMythicMob", String.class, Location.class)
                        .invoke(helper, id, at);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Route deposits to Vault, PlayerPoints or a configured console          |
     * | provider.                                                              |
     * >------------------------------------------------------------------------<
     */
    public void currency(Player p, String type, double amount) throws Exception {
        Schema.require(Double.isFinite(amount) && amount > 0, "Invalid reward amount");
        if (type.equalsIgnoreCase("vault")) RewardManager.deposit(p, amount);
        else if (type.equalsIgnoreCase("playerpoints")) {
            Schema.require(
                    amount == Math.floor(amount) && amount <= Integer.MAX_VALUE,
                    "PlayerPoints requires whole points");
            Class<?> provider = Class.forName("org.black_ixx.playerpoints.PlayerPoints");
            Object api =
                    provider.getMethod("getAPI")
                            .invoke(provider.getMethod("getInstance").invoke(null));
            Object success =
                    api.getClass()
                            .getMethod("give", java.util.UUID.class, int.class)
                            .invoke(api, p.getUniqueId(), (int) amount);
            Schema.require(!Boolean.FALSE.equals(success), "Points deposit rejected");
        } else {
            String command =
                    type.replaceFirst("^/", "")
                            .replace("{player}", p.getName())
                            .replace("{amount}", Double.toString(amount));
            Schema.require(
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command),
                    "Currency command failed");
        }
    }
}
