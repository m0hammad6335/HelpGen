package ir.devwebs.helpgen.ui;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

/** Sky-blue glass navigation menus for the HelpGen command surface. */
public final class HelpGenMenu implements Listener {
    private static final String ADMIN_TITLE = ChatColor.AQUA + "HelpGen  »  Control";
    private static final String HELP_TITLE = ChatColor.AQUA + "HelpGen  »  Guide";
    private final org.bukkit.plugin.Plugin plugin;
    private final Map<UUID, Inventory> openMenus = new HashMap<UUID, Inventory>();
    private final Map<UUID, String> pendingStageCommands = new java.util.concurrent.ConcurrentHashMap<UUID, String>();

    public HelpGenMenu(org.bukkit.plugin.Plugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /** Opens the admin dashboard. Actions are dispatched through documented commands. */
    public void openAdmin(Player player) {
        if (!player.hasPermission("helpgen.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to manage HelpGen.");
            return;
        }
        Inventory menu = Bukkit.createInventory(null, 54, ADMIN_TITLE);
        glassFrame(menu);
        put(menu, 10, Material.BOOK, "Tutorial editor", "Manage scenes, camera frames and rewards.", "/helpgen scene editor main");
        put(menu, 11, Material.NAME_TAG, "Guide editor", "Manage guide stages, NPC appearance and routes.", "/helpgen helper editor main");
        put(menu, 12, Material.COMPASS, "Guides and tutorials", "Open the player-facing usage guide.", "/helpgen help");
        put(menu, 14, Material.REDSTONE_COMPARATOR, "Configuration", "View or change a configuration path.", "/helpgen config");
        put(menu, 15, Material.EMERALD, "Tutorial rewards", "Configure item and economy rewards.", "/helpgen scene reward main");
        put(menu, 16, Material.CHEST, "Reload configuration", "Validate and reload config.yml.", "/helpgen config reload");
        put(menu, 22, Material.ARROW, "Undo last change", "Revert your latest HelpGen edit.", "/helpgen undo");
        put(menu, 19, Material.EMERALD, "Create tutorial", "Click, then type a unique tutorial ID in chat.", "@create:scene");
        put(menu, 20, Material.EMERALD, "Create guide", "Click, then type a unique guide ID in chat.", "@create:helper");
        if (plugin instanceof JavaPlugin) {
            org.bukkit.configuration.file.FileConfiguration config = ((JavaPlugin) plugin).getConfig();
            int tutorialSlot = 28;
            for (String id : config.getConfigurationSection("tutorials").getKeys(false)) {
                if (tutorialSlot > 35) break;
                put(menu, tutorialSlot++, Material.PAPER, "Tutorial: " + id,
                        "Open the tutorial stage editor.", "/helpgen scene editor " + id);
            }
            int guideSlot = 37;
            for (String id : config.getConfigurationSection("guides").getKeys(false)) {
                if (guideSlot > 44) break;
                put(menu, guideSlot++, Material.NAME_TAG, "Guide: " + id,
                        "Open the guide stage editor.", "/helpgen helper editor " + id);
            }
        }
        open(player, menu);
    }

    /** Opens concise player instructions and provides clickable entry points. */
    public void openHelp(Player player, List<String> tutorialIds, List<String> guideIds) {
        Inventory menu = Bukkit.createInventory(null, 54, HELP_TITLE);
        glassFrame(menu);
        put(menu, 10, Material.PAPER, "Tutorials", "Cinematic camera tours. Use /tutorial <name>.", "/tutorial");
        put(menu, 12, Material.BOOK_AND_QUILL, "Guided help", "A personal guide walks you through a feature. Use /help <name>.", "/helpgen:help");
        put(menu, 14, Material.BARRIER, "Leave current guide", "Safely stop an active tutorial or guide.", "/tutorial leave");
        put(menu, 16, Material.CHEST, "Claim pending rewards", "Collect any saved tutorial reward remainder.", "/tutorial claim");
        int slot = 19;
        for (String id : tutorialIds) {
            if (slot >= 35) break;
            put(menu, slot++, Material.EYE_OF_ENDER, "Tour: " + id, "Click to start this cinematic tutorial.", "/tutorial " + id);
        }
        slot = 37;
        for (String id : guideIds) {
            if (slot >= 53) break;
            put(menu, slot++, Material.LEASH, "Guide: " + id, "Click to start a personal guide.", "/helpgen:help " + id);
        }
        open(player, menu);
    }

    /** Opens the stage list for one tutorial or guide. Each entry opens its YAML settings. */
    public void openEditor(Player player, boolean tutorial, String id, List<String> stages) {
        if (!player.hasPermission("helpgen.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to edit HelpGen.");
            return;
        }
        String group = tutorial ? "scene" : "helper";
        String section = tutorial ? "tutorials" : "guides";
        String title = ChatColor.AQUA + (tutorial ? "Tutorial" : "Guide") + " » " + id;
        Inventory menu = Bukkit.createInventory(null, 54, title);
        glassFrame(menu);
        put(menu, 10, Material.COMPASS, "Preview", "Run this experience from its first stage.",
                "/helpgen " + group + " preview " + id);
        put(menu, 12, Material.REDSTONE_COMPARATOR, "Settings", "Browse every setting for this " + section + ".",
                "/helpgen config browse " + section + "." + id);
        put(menu, 14, Material.PAPER, "Add stage", "Click, then type a new stage ID in chat.",
                "@add:" + group + ":" + id + ":" + (stages.size() + 1));
        put(menu, 22, Material.ARROW, "Back to HelpGen", "Return to the main dashboard.", "/helpgen");
        if (!tutorial) {
            String currentMode = plugin instanceof JavaPlugin
                    ? ((JavaPlugin) plugin).getConfig().getString("guides." + id + ".mode", "npc")
                    : "npc";
            String[] modes = {"view", "spect", "npc", "trail"};
            Material[] icons = {Material.EYE_OF_ENDER, Material.ENDER_PEARL, Material.NAME_TAG, Material.BLAZE_POWDER};
            for (int i = 0; i < modes.length; i++) {
                String mode = modes[i];
                put(menu, 15 + i, icons[i], "Mode: " + mode,
                        mode.equalsIgnoreCase(currentMode) ? "Currently selected" : "Click to select this guide mode.",
                        "/helpgen helper npc " + id + " mode " + mode);
            }
        }
        int slot = 28;
        for (String stage : stages) {
            if (slot >= 44) break;
            put(menu, slot++, Material.BOOK, stage, "Open settings for this stage.",
                    "/helpgen config browse " + section + "." + id + ".stages." + stage);
        }
        open(player, menu);
    }

    private void open(Player player, Inventory menu) {
        openMenus.put(player.getUniqueId(), menu);
        player.openInventory(menu);
    }

    private void glassFrame(Inventory menu) {
        ItemStack pane = new ItemStack(Material.STAINED_GLASS_PANE, 1, (short) 3);
        ItemMeta meta = pane.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + " ");
        pane.setItemMeta(meta);
        int size = menu.getSize();
        for (int i = 0; i < size; i++) {
            if (i < 9 || i >= size - 9 || i % 9 == 0 || i % 9 == 8) menu.setItem(i, pane);
        }
    }

    private void put(Inventory menu, int slot, Material material, String title, String lore, String command) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + title);
        meta.setLore(Arrays.asList(ChatColor.GRAY + lore, ChatColor.DARK_AQUA + "Click to open"));
        item.setItemMeta(meta);
        menu.setItem(slot, item);
        commands.put(item, command);
    }

    private final Map<ItemStack, String> commands = new java.util.IdentityHashMap<ItemStack, String>();

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        Inventory expected = openMenus.get(player.getUniqueId());
        if (expected == null || !expected.equals(event.getView().getTopInventory())) return;
        event.setCancelled(true);
        int raw = event.getRawSlot();
        if (raw < 0 || raw >= expected.getSize()) return;
        ItemStack item = expected.getItem(raw);
        String command = item == null ? null : commands.get(item);
        if (command != null) {
            player.closeInventory();
            if (command.startsWith("@create:")) {
                pendingStageCommands.put(player.getUniqueId(), "helpgen " + command.substring("@create:".length()) + " create __ID__");
                player.sendMessage(ChatColor.AQUA + "Type the new ID in chat, or type cancel.");
            } else if (command.startsWith("@add:")) {
                String[] parts = command.split(":");
                String createCommand = parts[1].equals("scene")
                        ? "helpgen scene add " + parts[2] + " "
                        : "helpgen helper add " + parts[2] + " ";
                if (parts[1].equals("helper")) createCommand += "__STAGE__ " + parts[3];
                else createCommand += "__STAGE__";
                pendingStageCommands.put(player.getUniqueId(), createCommand);
                player.sendMessage(ChatColor.AQUA + "Type the new stage ID in chat, or type cancel.");
            } else {
                player.performCommand(command.substring(1));
            }
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        final String template = pendingStageCommands.remove(event.getPlayer().getUniqueId());
        if (template == null) return;
        event.setCancelled(true);
        final Player player = event.getPlayer();
        final String stage = event.getMessage().trim();
        Bukkit.getScheduler().runTask(plugin, new Runnable() {
            @Override public void run() {
                if (!stage.equalsIgnoreCase("cancel") && stage.matches("[A-Za-z0-9_-]{1,48}")) {
                    player.performCommand(template.replace("__STAGE__", stage).replace("__ID__",stage));
                } else if (!stage.equalsIgnoreCase("cancel")) {
                    player.sendMessage(ChatColor.RED + "Stage IDs may contain letters, numbers, _ and - only.");
                }
            }
        });
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (openMenus.get(event.getWhoClicked().getUniqueId()) == event.getView().getTopInventory()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        Inventory menu = openMenus.get(event.getPlayer().getUniqueId());
        if (menu == event.getView().getTopInventory()) openMenus.remove(event.getPlayer().getUniqueId());
    }
}
