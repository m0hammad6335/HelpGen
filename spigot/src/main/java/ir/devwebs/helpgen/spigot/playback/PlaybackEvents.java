package ir.devwebs.helpgen.spigot.playback;

import ir.devwebs.helpgen.core.Timeline;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.event.NpcInteractEvent;
import ir.devwebs.helpgen.spigot.menu.PlayerMenus;

import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Restrict interactions only for the session owner and the guide's       |
 * | entities.                                                              |
 * >------------------------------------------------------------------------<
 */
public final class PlaybackEvents implements Listener {
    private final HelpGen plugin;
    private final Map<UUID, Session> sessions;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize PlaybackEvents with plugin.                                 |
     * >------------------------------------------------------------------------<
     */
    public PlaybackEvents(HelpGen plugin) {
        this.plugin = plugin;
        sessions = plugin.playback().sessions;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Load on the async login thread to avoid a remote query from the first  |
     * | gameplay tick.                                                         |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void preLogin(AsyncPlayerPreLoginEvent event) {
        plugin.data(event.getUniqueId());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Evict prefetched records when another plugin denies login.             |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void loginResult(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED)
            plugin.forget(event.getUniqueId());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restore crash state and offer a saved cursor before starting any       |
     * | welcome lesson.                                                        |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void join(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        plugin.recovery().restore(p);
        for (Session session : sessions.values()) session.visuals.hideFrom(p);
        if (plugin.network().receive(p)) return;
        if (plugin.playback().offerResume(p)) return;
        if (p.hasPlayedBefore() && plugin.settings().getBoolean("settings.first-join-only")) return;
        String join = plugin.settings().getString("settings.join", "");
        if (!join.isEmpty())
            plugin.tasks()
                    .later(
                            p,
                            () -> {
                                if (p.isOnline()
                                        && !plugin.data(p.getUniqueId()).getBoolean("opt-out"))
                                    plugin.playback().begin(p, join, false);
                            },
                            Timeline.ticks(
                                    plugin.settings().getString("settings.join-delay", "2s")));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Checkpoint playback before releasing party membership, recordings and  |
     * | cache state.                                                           |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void quit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        plugin.playback().checkpoint(id);
        plugin.playback().stop(id);
        plugin.parties().leave(id);
        plugin.recording().cancel(id);
        plugin.forget(id);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Death using event in PlaybackEvents.                                   |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void death(PlayerDeathEvent event) {
        plugin.playback().stop(event.getEntity().getUniqueId());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply the current stage's lock to ordinary movement packets.           |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void move(PlayerMoveEvent event) {
        Session session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null && event.getTo() != null && !(event instanceof PlayerTeleportEvent)) {
            event.setTo(session.constrain(event.getTo()));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Allow internal camera moves while suppressing unauthorized spectator   |
     * | navigation.                                                            |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(ignoreCancelled = true)
    public void teleport(PlayerTeleportEvent event) {
        Session session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null
                && session.cameraLock()
                && event.getCause() != PlayerTeleportEvent.TeleportCause.PLUGIN) {
            event.setCancelled(true);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Respect the lesson's optional sneak-to-exit behavior.                  |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void sneak(PlayerToggleSneakEvent event) {
        Session session = sessions.get(event.getPlayer().getUniqueId());
        if (event.isSneaking()
                && session != null
                && session.config.getBoolean("controls.sneak-stop")) {
            plugin.playback().stop(event.getPlayer().getUniqueId());
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Record right clicks for stages that wait for confirmation.             |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void click(PlayerInteractEvent event) {
        Session session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null
                && !session.mode.equals("npc")
                && event.getAction().name().startsWith("RIGHT_CLICK")) session.clicked = true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Forward owner interactions to the active guide controls.               |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void entityClick(PlayerInteractEntityEvent event) {
        for (Session session : sessions.values()) {
            if (session.visuals.owns(event.getRightClicked())
                    || (session.player.equals(event.getPlayer()) && session.mode.equals("spect"))) {
                event.setCancelled(true);
                if (session.player.equals(event.getPlayer())
                        && new NpcInteractEvent(session).allow()) {
                    if (session.mode.equals("npc")) {
                        if (!session.visuals.isGuide(event.getRightClicked())
                                || session.confirmGuide()) return;
                    } else session.clicked = true;
                    if (session.config.getBoolean("view.interactive"))
                        PlayerMenus.controls(plugin, session);
                }
            }
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep temporary actors from taking or causing damage.                   |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void damage(EntityDamageEvent event) {
        for (Session session : sessions.values()) {
            if (session.visuals.owns(event.getEntity())) event.setCancelled(true);
            if (event instanceof EntityDamageByEntityEvent
                    && session.visuals.owns(((EntityDamageByEntityEvent) event).getDamager())) {
                event.setCancelled(true);
            }
        }
    }
}
