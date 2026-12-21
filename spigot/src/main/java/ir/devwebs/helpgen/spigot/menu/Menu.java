package ir.devwebs.helpgen.spigot.menu;

import ir.devwebs.helpgen.spigot.text.Lang;
import ir.devwebs.helpgen.spigot.text.MessageManager;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Inventory identity and click bindings stay together. Titles are        |
 * | cosmetic.                                                              |
 * >------------------------------------------------------------------------<
 */
public final class Menu implements InventoryHolder {
    @FunctionalInterface
    public interface Action {
        /**
         * <------------------------------------------------------------------------>
         * | Run using right in Action.                                             |
         * >------------------------------------------------------------------------<
         */
        void run(boolean right) throws Exception;
    }

    private final Inventory inventory;

    /**
     * <------------------------------------------------------------------------>
     * | Stable task identifier shared by all translations and pages of this    |
     * | screen.                                                                |
     * >------------------------------------------------------------------------<
     */
    public final String key;

    private final MenuDesign design;
    private MenuLayout layout;

    /**
     * <------------------------------------------------------------------------>
     * | Let the handbook retain the original one-page layout when centering is |
     * | disabled.                                                              |
     * >------------------------------------------------------------------------<
     */
    boolean centered() {
        return design.centered;
    }

    private static final java.lang.reflect.Method GLINT = glintMethod();

    /**
     * <------------------------------------------------------------------------>
     * | Use native glint on modern servers and a hidden enchantment on legacy  |
     * | Spigot.                                                                |
     * >------------------------------------------------------------------------<
     */
    private static java.lang.reflect.Method glintMethod() {
        try {
            return ItemMeta.class.getMethod("setEnchantmentGlintOverride", Boolean.class);
        } catch (NoSuchMethodException unavailable) {
            return null;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply shine to generated icons only. Never enchant copied reward       |
     * | stacks.                                                                |
     * >------------------------------------------------------------------------<
     */
    private static void shine(ItemMeta meta) {
        try {
            if (GLINT != null) {
                GLINT.invoke(meta, true);
                return;
            }
        } catch (ReflectiveOperationException unavailable) {
            meta.addEnchant(org.bukkit.enchantments.Enchantment.DURABILITY, 1, true);
            return;
        }
        meta.addEnchant(org.bukkit.enchantments.Enchantment.DURABILITY, 1, true);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve a click after rearranging the display without changing action  |
     * | IDs.                                                                   |
     * >------------------------------------------------------------------------<
     */
    int logicalSlot(int visible) {
        return layout.logical(visible);
    }

    public final Map<Integer, Action> actions = new HashMap<>();
    public final boolean admin;
    public String rewardId;
    public int rewardPage;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Menu with key, title, size, admin.                          |
     * >------------------------------------------------------------------------<
     */
    public Menu(String key, String title, int size, boolean admin) {
        this.key = key;
        design = new MenuDesign(key);
        title = design.title(title);
        this.admin = admin;
        String colored = Lang.text("style.title", Lang.style(title));
        inventory =
                Bukkit.createInventory(
                        this, size, colored.substring(0, Math.min(32, colored.length())));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use the inventory holder identity to distinguish this page from player |
     * | containers.                                                            |
     * >------------------------------------------------------------------------<
     */
    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Build a decorative pane without attributes.                            |
     * >------------------------------------------------------------------------<
     */
    private ItemStack pane(Material fill) {
        ItemStack pane = new ItemStack(fill);
        ItemMeta meta = pane.getItemMeta();
        meta.setDisplayName(Lang.text("style.filler"));
        meta.addItemFlags(ItemFlag.values());
        pane.setItemMeta(meta);
        return pane;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Render the layout once so reopening an inventory never shifts its      |
     * | icons twice.                                                           |
     * >------------------------------------------------------------------------<
     */
    public void open(Player p) {
        if (layout == null) {
            int size = inventory.getSize();
            ItemStack[] icons = inventory.getContents();
            layout = new MenuLayout(key, size, actions.keySet(), design.centered);
            ItemStack accent = pane(design.filler());
            ItemStack base = pane(design.background);
            for (int i = 0; i < size; i++) {
                int id = layout.logical(i);
                inventory.setItem(
                        i, id >= 0 ? icons[id] : MenuLayout.accent(i, size) ? accent : base);
            }
        }
        if (p.openInventory(inventory) == null)
            throw new IllegalStateException("Menu open cancelled");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Bind an item and its action to the same raw slot.                      |
     * >------------------------------------------------------------------------<
     */
    public void put(int slot, ItemStack item, Action action) {
        /*
         * <------------------------------------------------------------------------>
         * | Only the displayed clone receives flags. Retain the actual reward's    |
         * | metadata.                                                              |
         * >------------------------------------------------------------------------<
         */
        ItemStack display = item.clone();
        ItemMeta meta = display.getItemMeta();
        if (meta != null) {
            meta.addItemFlags(ItemFlag.values());
            if (!meta.hasLore()) meta.setLore(Collections.singletonList(Lang.text("style.reward")));
            display.setItemMeta(meta);
        }
        inventory.setItem(slot, display);
        actions.put(slot, action);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Build a colored title and multiline lore before registering a click    |
     * | action.                                                                |
     * >------------------------------------------------------------------------<
     */
    public void button(
            int slot, Material material, String name, Action action, String... description) {
        String[] custom = design.button(slot);
        if (custom != null) {
            if (!custom[1].equals("-")) material = Material.matchMaterial(custom[1]);
            name = custom[2].replace("{name}", name);
            if (custom.length > 3) description = new String[] {custom[3]};
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (design.glint && material != Material.BARRIER && material != Material.ARROW) shine(meta);
        String bold = name.replaceFirst("(?i)^([&§][a-f0-9])(?![&§]l)", "$1&l");
        meta.setDisplayName(Lang.text("style.name", Lang.style(bold)));
        List<String> lore = new ArrayList<>();
        for (String line : description) {
            for (String part : MessageManager.color(line).split("\\n", -1))
                lore.add(part.isEmpty() ? "" : Lang.text("style.lore", Lang.style(part)));
        }
        if (lore.isEmpty() || lore.stream().allMatch(String::isEmpty)) {
            lore.clear();
            String hint =
                    material == Material.LEVER
                            ? "switch"
                            : material == Material.CHEST
                                    ? "open"
                                    : material == Material.ARROW
                                            ? "back"
                                            : admin ? "edit" : "action";
            lore.add(Lang.text("style." + hint));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        put(slot, item, action);
    }
}
