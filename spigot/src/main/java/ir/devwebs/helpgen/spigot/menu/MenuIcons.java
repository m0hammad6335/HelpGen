package ir.devwebs.helpgen.spigot.menu;

import org.bukkit.Material;

/**
 * <------------------------------------------------------------------------>
 * | Use the same visual cues in the command handbook and studio.           |
 * >------------------------------------------------------------------------<
 */
final class MenuIcons {
    /**
     * <------------------------------------------------------------------------>
     * | Static mapping only.                                                   |
     * >------------------------------------------------------------------------<
     */
    private MenuIcons() {}

    /**
     * <------------------------------------------------------------------------>
     * | Use the command family for the icon and keep custom commands readable  |
     * | as books.                                                              |
     * >------------------------------------------------------------------------<
     */
    static Material command(String command) {
        String[] parts = command.toLowerCase(java.util.Locale.ROOT).split(" +");
        if (parts[0].equals("/tutorial")) return Material.COMPASS;
        if (parts.length < 2) return Material.WRITABLE_BOOK;
        switch (parts[1].equals("lab") && parts.length > 2 ? parts[2] : parts[1]) {
            case "spect":
            case "director":
                return Material.ENDER_EYE;
            case "view":
                return Material.NAME_TAG;
            case "npc":
                return Material.VILLAGER_SPAWN_EGG;
            case "config":
                return Material.COMPARATOR;
            case "reload":
            case "timeline":
            case "history":
                return Material.CLOCK;
            case "menu":
            case "favorite":
                return Material.NETHER_STAR;
            case "undo":
            case "rollback":
                return Material.RED_DYE;
            case "redo":
            case "validate":
                return Material.LIME_DYE;
            case "template":
            case "draft":
                return Material.MAP;
            case "toolbox":
                return Material.CRAFTING_TABLE;
            case "backup":
            case "database":
                return Material.CHEST;
            case "search":
            case "pathpreview":
                return Material.COMPASS;
            case "publish":
                return Material.FIREWORK_ROCKET;
            case "skin":
                return Material.PLAYER_HEAD;
            case "web":
                return Material.END_CRYSTAL;
            case "analytics":
            case "performance":
                return Material.REPEATER;
            case "pack":
            case "import":
            case "export":
                return Material.BARREL;
            case "duplicate":
            case "copy":
            case "paste":
                return Material.PAPER;
            default:
                return Material.WRITABLE_BOOK;
        }
    }
}
