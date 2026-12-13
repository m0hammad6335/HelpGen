package ir.devwebs.helpgen.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

/** A sky-blue, recursive configuration browser with chat-based value editing. */
public final class ConfigMenu implements Listener {
    private final Plugin plugin;
    private final Map<UUID, Inventory> open = new HashMap<UUID, Inventory>();
    private final Map<UUID, List<String>> actions = new HashMap<UUID, List<String>>();
    private final Map<UUID, String> editing = new java.util.concurrent.ConcurrentHashMap<UUID, String>();

    public ConfigMenu(Plugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void show(Player player, String path) {
        show(player, path, 0);
    }

    private void show(Player player, String path, int page) {
        if (!player.hasPermission("helpgen.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to edit HelpGen.");
            return;
        }
        ConfigurationSection section = path.isEmpty()
                ? plugin.getConfig() : plugin.getConfig().getConfigurationSection(path);
        if (section == null) {
            player.sendMessage(ChatColor.RED + "Unknown configuration section: " + path);
            return;
        }
        Inventory menu = Bukkit.createInventory(null, 54,
                ChatColor.AQUA + "HelpGen Config: " + (path.isEmpty() ? "root" : path));
        List<String> menuActions = new ArrayList<String>();
        for (int slot = 0; slot < menu.getSize(); slot++) {
            if (slot < 9 || slot >= menu.getSize() - 9 || slot % 9 == 0 || slot % 9 == 8) {
                menu.setItem(slot, item(Material.STAINED_GLASS_PANE, " ", ""));
            }
        }
        List<String> children = new ArrayList<String>(section.getKeys(false));
        int start = page * 28;
        int end = Math.min(children.size(), start + 28);
        int slot = 10;
        for (int childIndex = start; childIndex < end; childIndex++) {
            String child = children.get(childIndex);
            String childPath = path.isEmpty() ? child : path + "." + child;
            ConfigurationSection nested = plugin.getConfig().getConfigurationSection(childPath);
            boolean branch = nested != null;
            String value = branch ? "Open settings" : String.valueOf(plugin.getConfig().get(childPath));
            menu.setItem(slot, item(branch ? Material.BOOK : Material.PAPER,
                    (branch ? ChatColor.AQUA : ChatColor.WHITE) + child,
                    ChatColor.GRAY + value));
            menuActions.add(slot + ":" + (branch ? "open:" : "edit:") + childPath);
            slot++;
            if (slot % 9 == 8) slot += 2;
        }
        if (!path.isEmpty()) {
            menu.setItem(45, item(Material.ARROW, ChatColor.YELLOW + "Back", ChatColor.GRAY + "Open parent section"));
            menuActions.add("45:open:" + parent(path));
        }
        if (page > 0) {
            menu.setItem(47, item(Material.ARROW, ChatColor.YELLOW + "Previous page", ""));
            menuActions.add("47:page:" + path + "|" + (page - 1));
        }
        menu.setItem(49, item(Material.PAPER, ChatColor.AQUA.toString() + "Page " + (page + 1),
                ChatColor.GRAY.toString() + children.size() + " settings in this section"));
        if (end < children.size()) {
            menu.setItem(51, item(Material.ARROW, ChatColor.YELLOW + "Next page", ""));
            menuActions.add("51:page:" + path + "|" + (page + 1));
        }
        menu.setItem(53, item(Material.BARRIER, ChatColor.RED + "Close", ""));
        open.put(player.getUniqueId(), menu);
        actions.put(player.getUniqueId(), menuActions);
        player.openInventory(menu);
    }

    private ItemStack item(Material type, String title, String lore) {
        ItemStack stack = new ItemStack(type);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(title);
        List<String> lines = new ArrayList<String>();
        lines.add(lore);
        if (type != Material.STAINED_GLASS_PANE) lines.add(ChatColor.DARK_AQUA + "Click to edit or open");
        meta.setLore(lines);
        stack.setItemMeta(meta);
        return stack;
    }

    private String parent(String path) {
        int dot = path.lastIndexOf('.');
        return dot < 0 ? "" : path.substring(0, dot);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        Inventory menu = open.get(player.getUniqueId());
        if (menu == null || !menu.equals(event.getView().getTopInventory())) return;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 53) {
            player.closeInventory();
            return;
        }
        for (String action : actions.get(player.getUniqueId())) {
            String[] parts = action.split(":", 3);
            if (Integer.parseInt(parts[0]) != slot) continue;
            player.closeInventory();
            if (parts[1].equals("open")) show(player, parts.length == 3 ? parts[2] : "");
            else if (parts[1].equals("page")) {
                String[] pageParts=parts[2].split("\\|",2);
                show(player,pageParts[0],Integer.parseInt(pageParts[1]));
            }
            else {
                String path = parts[2];
                editing.put(player.getUniqueId(), path);
                player.sendMessage(ChatColor.AQUA + "Enter a new value for " + path + ". Type cancel to stop.");
                player.sendMessage(ChatColor.GRAY + "Current value: " + plugin.getConfig().get(path));
            }
            return;
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        Inventory menu = open.get(event.getWhoClicked().getUniqueId());
        if (menu != null && menu.equals(event.getView().getTopInventory())) event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        Inventory menu = open.get(event.getPlayer().getUniqueId());
        if (menu != null && menu.equals(event.getView().getTopInventory())) {
            open.remove(event.getPlayer().getUniqueId());
            actions.remove(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        final String path = editing.remove(event.getPlayer().getUniqueId());
        if (path == null) return;
        event.setCancelled(true);
        final Player player = event.getPlayer();
        final String value = event.getMessage();
        Bukkit.getScheduler().runTask(plugin, new Runnable() {
            @Override public void run() {
                if (!value.equalsIgnoreCase("cancel")) {
                    Object current=plugin.getConfig().get(path);
                    String serialized=current instanceof String
                            ? "'" + value.replace("'", "''") + "'"
                            : value;
                    player.performCommand("helpgen config set " + path + " " + serialized);
                }
                show(player, parent(path));
            }
        });
    }
}
