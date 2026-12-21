package ir.devwebs.helpgen.spigot.platform;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * <------------------------------------------------------------------------>
 * | Reflective boundary keeps region scheduling optional on legacy Spigot. |
 * >------------------------------------------------------------------------<
 */
public final class TaskScheduler {
    public static final boolean FOLIA =
            present("io.papermc.paper.threadedregions.RegionizedServer");
    private final HelpGen plugin;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize TaskScheduler with plugin.                                  |
     * >------------------------------------------------------------------------<
     */
    public TaskScheduler(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Probe an optional runtime capability without linking the class on old  |
     * | servers.                                                               |
     * >------------------------------------------------------------------------<
     */
    public static boolean present(String type) {
        try {
            Class.forName(type);
            return true;
        } catch (ClassNotFoundException | LinkageError missing) {
            return false;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Schedule against the player on Folia or the normal server scheduler on |
     * | Spigot.                                                                |
     * >------------------------------------------------------------------------<
     */
    public void later(Player player, Runnable job, long delay) {
        if (!FOLIA) {
            Bukkit.getScheduler().runTaskLater(plugin, job, Math.max(1, delay));
            return;
        }
        try {
            if (player == null) {
                Object scheduler = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
                Class<?> schedulerApi =
                        Bukkit.class.getMethod("getGlobalRegionScheduler").getReturnType();
                if (delay <= 1) {
                    schedulerApi
                            .getMethod("execute", Plugin.class, Runnable.class)
                            .invoke(scheduler, plugin, job);
                } else {
                    Consumer<Object> action = task -> job.run();
                    schedulerApi
                            .getMethod("runDelayed", Plugin.class, Consumer.class, long.class)
                            .invoke(scheduler, plugin, action, delay);
                }
                return;
            }
            Object scheduler = Entity.class.getMethod("getScheduler").invoke(player);
            Entity.class
                    .getMethod("getScheduler")
                    .getReturnType()
                    .getMethod("execute", Plugin.class, Runnable.class, Runnable.class, long.class)
                    .invoke(scheduler, plugin, job, null, Math.max(1, delay));
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return a cancellation handle for the owner-bound repeating task.       |
     * >------------------------------------------------------------------------<
     */
    public Runnable timer(Player player, Runnable job, long period) {
        if (!FOLIA) return Bukkit.getScheduler().runTaskTimer(plugin, job, 1, period)::cancel;
        try {
            Object scheduler = Entity.class.getMethod("getScheduler").invoke(player);
            Method rate =
                    Entity.class
                            .getMethod("getScheduler")
                            .getReturnType()
                            .getMethod(
                                    "runAtFixedRate",
                                    Plugin.class,
                                    Consumer.class,
                                    Runnable.class,
                                    long.class,
                                    long.class);
            Consumer<Object> action = task -> job.run();
            Object handle = rate.invoke(scheduler, plugin, action, null, 1L, period);
            return () -> {
                if (handle == null) return;
                try {
                    rate.getReturnType().getMethod("cancel").invoke(handle);
                } catch (ReflectiveOperationException error) {
                    plugin.getLogger().warning(Lang.log("scheduler", error));
                }
            };
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use asynchronous teleportation on region-threaded servers.             |
     * >------------------------------------------------------------------------<
     */
    public static boolean teleport(Entity entity, Location destination) {
        if (!FOLIA) return entity.teleport(destination);
        try {
            Entity.class.getMethod("teleportAsync", Location.class).invoke(entity, destination);
            return true;
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }
}
