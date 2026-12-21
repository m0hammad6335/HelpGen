package ir.devwebs.helpgen.spigot.objective;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.menu.Menu;
import ir.devwebs.helpgen.spigot.menu.PlayerMenus;
import ir.devwebs.helpgen.spigot.playback.Session;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Map gameplay events to objective counters. Only successful actions     |
 * | earn credit.                                                           |
 * >------------------------------------------------------------------------<
 */
public final class Interactions implements Listener {
    private final HelpGen plugin;
    private final Map<String, Integer> attempts = new HashMap<>();
    private final Set<String> suggested = new HashSet<>();
    private final Map<UUID, Object> pendingExits = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Interactions with plugin.                                   |
     * >------------------------------------------------------------------------<
     */
    public Interactions(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve the active tutorial for the player who triggered an event.     |
     * >------------------------------------------------------------------------<
     */
    private Session session(Player p) {
        return plugin.playback().sessions.get(p.getUniqueId());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Forward a gameplay event to the active objective or a relevant         |
     * | suggestion.                                                            |
     * >------------------------------------------------------------------------<
     */
    private void signal(Player p, String kind, String value, int amount) {
        signal(p, kind, value, amount, null);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Supply real block coordinates for location-bound tasks.                |
     * >------------------------------------------------------------------------<
     */
    private void signal(Player p, String kind, String value, int amount, Location at) {
        Session active = session(p);
        if (active != null) active.objectives.credit(kind, value, amount, at);
        else recommend(p, kind + " " + value);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Offer the matching lesson once per connection and let the player opt   |
     * | out.                                                                   |
     * >------------------------------------------------------------------------<
     */
    public void recommend(Player p, String input) {
        if (!plugin.settings().getBoolean("settings.suggestions") || session(p) != null) return;
        for (String id : plugin.playback().tutorials()) {
            String path = "tutorials." + id;
            if (!plugin.settings().getString(path + ".recommend", "").equalsIgnoreCase(input))
                continue;
            if (plugin.data(p.getUniqueId()).getBoolean("ignore." + id)
                    || plugin.playback().completions(p.getUniqueId(), id) > 0) continue;
            if (suggested.add(p.getUniqueId() + ":" + id))
                plugin.tasks().later(p, () -> PlayerMenus.suggest(plugin, p, id), 2);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Practice blocks are restored later, so their original drops must stay  |
     * | out of the economy.                                                    |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void suppressPracticeDrops(BlockBreakEvent event) {
        Session owner = session(event.getPlayer());
        if (owner == null || owner.practice == null) return;
        if (event.getBlock().getState() instanceof org.bukkit.inventory.InventoryHolder) {
            event.setCancelled(true);
            return;
        }
        event.setDropItems(false);
        event.setExpToDrop(0);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep the original block for practice rollback before awarding break    |
     * | credit.                                                                |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void broken(BlockBreakEvent e) {
        Session active = session(e.getPlayer());
        if (active != null && active.practice != null)
            active.practice.remember(e.getBlock().getState());
        signal(
                e.getPlayer(),
                "break",
                e.getBlock().getType().name(),
                1,
                e.getBlock().getLocation());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Remember replaced block state for reversible practice placement.       |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void place(BlockPlaceEvent e) {
        Session active = session(e.getPlayer());
        if (active != null && active.practice != null)
            active.practice.remember(e.getBlockReplacedState());
        signal(
                e.getPlayer(),
                "place",
                e.getBlock().getType().name(),
                1,
                e.getBlock().getLocation());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Block inventory transfers and world drops while using disposable       |
     * | practice gear.                                                         |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void transfer(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getView().getTopInventory().getHolder() instanceof Menu) return;
        Session active = session((Player) event.getWhoClicked());
        if (active == null || active.practice == null) return;
        InventoryType type = event.getView().getTopInventory().getType();
        if (type != InventoryType.CRAFTING
                && type != InventoryType.WORKBENCH
                && type != InventoryType.CREATIVE) event.setCancelled(true);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Prevent a practice inventory from leaking items across inventories.    |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void drag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Session active = session((Player) event.getWhoClicked());
        if (active != null && active.practice != null) event.setCancelled(true);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Prevent temporary practice items from being thrown into the world.     |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void drop(PlayerDropItemEvent event) {
        Session active = session(event.getPlayer());
        if (active != null && active.practice != null) event.setCancelled(true);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep the disposable loadout out of the death drops.                    |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void death(PlayerDeathEvent event) {
        Session active = session(event.getEntity());
        if (active != null && active.practice != null) {
            event.setKeepInventory(true);
            event.getDrops().clear();
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Credit the actual killer instead of nearby spectators.                 |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void kill(EntityDeathEvent e) {
        Player p = e.getEntity().getKiller();
        if (p != null) signal(p, "kill", e.getEntityType().name(), 1, e.getEntity().getLocation());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Separate HelpGen menus from containers, even when both use chest       |
     * | inventory windows.                                                     |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void open(InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player)) return;
        Player player = (Player) e.getPlayer();
        pendingExits.remove(player.getUniqueId());
        if (e.getInventory().getHolder() instanceof Menu) {
            Menu menu = (Menu) e.getInventory().getHolder();
            if (!menu.admin || player.hasPermission("helpgen.admin"))
                signal(player, "menu", menu.key, 1);
        } else
            signal(
                    player,
                    "open",
                    e.getInventory().getType().name(),
                    1,
                    e.getInventory().getLocation());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Defer until the next tick to distinguish an actual exit from replacing |
     * | a window.                                                              |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void close(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) return;
        Player player = (Player) event.getPlayer();
        Session active = session(player);
        if (active == null
                || active.run.paused()
                || active.objectives.tasks == null
                || !plugin.isEnabled()) return;
        TaskManager expected = active.objectives.tasks;
        Menu menu =
                event.getInventory().getHolder() instanceof Menu
                        ? (Menu) event.getInventory().getHolder()
                        : null;
        String kind = menu == null ? "close" : "exit";
        String target = menu == null ? event.getInventory().getType().name() : menu.key;
        Location point = menu == null ? event.getInventory().getLocation() : null;
        int position = expected.cursor();
        UUID id = player.getUniqueId();
        Object pending = new Object();
        pendingExits.put(id, pending);
        plugin.tasks()
                .later(
                        player,
                        () -> {
                            if (!pendingExits.remove(id, pending)
                                    || !player.isOnline()
                                    || player.isDead()
                                    || session(player) != active
                                    || active.objectives.tasks != expected
                                    || position != expected.cursor()) return;
                            InventoryType top =
                                    player.getOpenInventory().getTopInventory().getType();
                            if (top == InventoryType.CRAFTING || top == InventoryType.CREATIVE)
                                active.objectives.credit(kind, target, 1, point);
                        },
                        1);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Dispatch only registered actions after the menu's identity and         |
     * | permissions were verified.                                             |
     * >------------------------------------------------------------------------<
     */
    public void button(Player player, Menu menu, int slot) {
        if (menu.actions.containsKey(slot)
                && player.getOpenInventory().getTopInventory().getHolder() == menu)
            signal(player, "button", menu.key + " " + slot, 1);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Record a successfully handled administrative command separately from a |
     * | typed command.                                                         |
     * >------------------------------------------------------------------------<
     */
    public void applied(Player player, String label, String[] args) {
        Session active = session(player);
        if (active != null)
            active.objectives.credit("applied", label + " " + String.join(" ", args), 1);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Credit the recipe output after other handlers accept the craft.        |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void craft(CraftItemEvent e) {
        ItemStack result = e.getRecipe().getResult();
        if (e.getWhoClicked() instanceof Player)
            signal(
                    (Player) e.getWhoClicked(),
                    "craft",
                    result.getType().name(),
                    result.getAmount());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Count the amount actually removed from the dropped stack.              |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void pickup(EntityPickupItemEvent e) {
        ItemStack item = e.getItem().getItemStack();
        int count = item.getAmount() - e.getRemaining();
        if (count > 0 && e.getEntity() instanceof Player)
            signal(
                    (Player) e.getEntity(),
                    "pickup",
                    item.getType().name(),
                    count,
                    e.getItem().getLocation());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use the primary command token for objective matching.                  |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void command(PlayerCommandPreprocessEvent e) {
        String cmd = e.getMessage().substring(1).split(" ")[0].toLowerCase(Locale.ROOT);
        if (!e.isCancelled()) {
            Session active = session(e.getPlayer());
            if (active != null) {
                String line = e.getMessage();
                String marker = " " + Lang.hint("enter");
                if ((cmd.equals("hg") || cmd.equals("helpgen") || cmd.equals("tutorial"))
                        && line.endsWith(marker))
                    line = line.substring(0, line.length() - marker.length());
                active.objectives.credit("command", line, 1);
            } else recommend(e.getPlayer(), "command " + cmd);
        } else failed(e.getPlayer(), "command " + cmd);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Track accepted and denied block clicks separately.                     |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void interact(PlayerInteractEvent e) {
        if (e.getClickedBlock() == null || !e.getAction().name().startsWith("RIGHT")) return;
        String material = e.getClickedBlock().getType().name();
        if (e.useInteractedBlock() == Event.Result.DENY) failed(e.getPlayer(), "click " + material);
        else if (e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND)
            signal(e.getPlayer(), "click", material, 1, e.getClickedBlock().getLocation());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Suggest assistance after the configured number of denied interactions. |
     * >------------------------------------------------------------------------<
     */
    private void failed(Player player, String kind) {
        String key = player.getUniqueId() + ":" + kind;
        if (attempts.merge(key, 1, Integer::sum)
                >= plugin.settings().getInt("settings.failed-attempts")) {
            recommend(player, "failed " + kind);
            attempts.remove(key);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Evaluate region triggers only after the player changes blocks.         |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(ignoreCancelled = true)
    public void region(PlayerMoveEvent e) {
        if (e.getTo() == null
                || e.getFrom().getBlock().equals(e.getTo().getBlock())
                || session(e.getPlayer()) != null) return;
        Player player = e.getPlayer();
        for (String id : plugin.playback().tutorials()) {
            String region = plugin.settings().getString("tutorials." + id + ".region", "");
            if (region.isEmpty() || !plugin.hooks().inRegion(player, region)) continue;
            if (suggested.add(player.getUniqueId() + ":region:" + id))
                plugin.tasks()
                        .later(player, () -> plugin.playback().start(player.getUniqueId(), id), 1);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Discard short-lived recommendation counters and prompts.               |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void leave(PlayerQuitEvent e) {
        pendingExits.remove(e.getPlayer().getUniqueId());
        String key = e.getPlayer().getUniqueId() + ":";
        attempts.keySet().removeIf(k -> k.startsWith(key));
        suggested.removeIf(k -> k.startsWith(key));
    }
}
