package ir.devwebs.helpgen.spigot.menu;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.editor.ConfigEditor;
import ir.devwebs.helpgen.spigot.editor.Editor;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <------------------------------------------------------------------------>
 * | Paged editor with typed value prompts, shortcuts for routes and a      |
 * | copy-only item palette.                                                |
 * >------------------------------------------------------------------------<
 */
public final class MenuManager implements Listener {
    public static final String[] LESSONS = {
        "/hg menu — open the admin dashboard",
        "/hg spect create tour — create a camera tour with an intro",
        "/hg view create hints — create floating text",
        "/hg npc create route — create a walking guide",
        "/hg spect loc tour intro — save your location and look",
        "/hg spect frame tour intro 1 0.5s — fly from here to the next pose",
        "/hg spect text tour intro 1 5s Hello {player} — set a caption",
        "/hg spect set tour steps.intro.motion ARC_UP — change motion",
        "/hg npc add route exit 2 — append a stage",
        "/hg npc wand route intro — left-click route points, sneak to undo",
        "/hg npc swap route intro 2 — swap stage positions",
        "/hg npc reward route — copy 18 items per page, then enable rewards",
        "/hg view set hints view.anchor top-right — follow the camera",
        "/hg config set settings.aliases learn|guide — add player commands",
        "/hg config — edit every setting, including storage and menu",
        "/hg spect preview tour — test without rewards",
        "/tutorial — browse published tutorials",
        "/tutorial stop — restore game mode and location",
        "/hg timeline tour — edit stage order and preview individual stages",
        "/hg template survival starter — build a draft lesson",
        "/hg publish starter — validate and publish a draft",
        "/hg toolbox starter intro — receive the nine editing tools",
        "/hg undo — recover the previous configuration",
        "/tutorial progress — see progress and mailbox",
        "/tutorial access — customize effects and motion",
        "/hg view task hints intro 1 command /tutorial progress — require an exact command",
        "/hg view task hints intro 2 visit @here 2 — capture a destination",
        "/hg view task hints intro 3 open CHEST @target — bind the targeted chest",
        "/hg view task hints intro 4 open ANVIL @target — bind a real anvil",
        "/hg reload — validate and reload every settings file",
        "/hg lang en — choose a server language as OP",
        "/hg config append settings.aliases lessons — add a list entry"
    };

    private final HelpGen plugin;
    private final Map<UUID, Prompt> waiting = new ConcurrentHashMap<>();

    public interface Prompt {
        /**
         * <------------------------------------------------------------------------>
         * | Accept using value in Prompt.                                          |
         * >------------------------------------------------------------------------<
         */
        void accept(String value) throws Exception;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize MenuManager with plugin.                                    |
     * >------------------------------------------------------------------------<
     */
    public MenuManager(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Open the main administration dashboard.                                |
     * >------------------------------------------------------------------------<
     */
    public void home(Player p) {
        Menu menu = new Menu("home", Lang.raw("home.title"), 45, true);
        menu.button(
                4,
                Material.NETHER_STAR,
                Lang.raw("home.studio-tools"),
                r -> new StudioMenu(plugin).open(p),
                Lang.raw("style.home-studio"));
        if (p.isOp())
            menu.button(
                    8,
                    Material.WRITABLE_BOOK,
                    Lang.raw("home.language"),
                    r -> language(p, 0),
                    Lang.raw(
                            "home.languageLore", plugin.settings().getString("settings.language")));
        menu.button(
                0,
                Material.COMMAND_BLOCK,
                Lang.raw("home.run"),
                r ->
                        ask(
                                p,
                                Lang.raw("prompts.command"),
                                v -> plugin.commands().executeLine(p, v, false)),
                Lang.raw("home.runLore"));
        menu.button(
                10,
                Material.ENDER_EYE,
                Lang.raw("home.spect"),
                r -> mode(p, "spect", 0),
                Lang.raw("home.camera-tours"));
        menu.button(
                12,
                Material.NAME_TAG,
                Lang.raw("home.view"),
                r -> mode(p, "view", 0),
                Lang.raw("home.floating-lessons"));
        menu.button(
                14,
                Material.VILLAGER_SPAWN_EGG,
                Lang.raw("home.npc"),
                r -> mode(p, "npc", 0),
                Lang.raw("home.guided-routes"));
        menu.button(
                16,
                Material.COMPARATOR,
                Lang.raw("home.settings"),
                r -> browse(p, "", 0),
                Lang.raw("style.home-settings"));
        menu.button(
                20,
                Material.CHEST,
                Lang.raw("home.player-menu"),
                right -> {
                    if (right) browse(p, "menu", 0);
                    else catalog(p, 0);
                },
                Lang.raw("home.right-click-to-edit-layout"));
        menu.button(
                26,
                Material.REPEATER,
                Lang.raw("home.workflows"),
                r -> workflows(p, 0),
                Lang.raw("style.home-workflows"));
        menu.button(
                22,
                Material.BOOK,
                Lang.raw("home.help"),
                r -> help(p),
                Lang.raw("style.home-help"));
        menu.button(
                24,
                Material.CLOCK,
                Lang.raw("home.reload"),
                r -> {
                    plugin.reloadSettings();
                    home(p);
                    Lang.send(p, "chat.reloaded");
                },
                Lang.raw("style.home-reload"));
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Suggest sample commands in chat instead of executing them from the     |
     * | handbook.                                                              |
     * >------------------------------------------------------------------------<
     */
    public void help(Player p) {
        help(p, 0);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep command IDs global across pages and reserve navigation slots only |
     * | when free.                                                             |
     * >------------------------------------------------------------------------<
     */
    private void help(Player p, int page) {
        Menu menu =
                new Menu(
                        "help",
                        Lang.config(plugin.settings(), "handbook.help-title", "handbook.help"),
                        54,
                        true);
        List<String> commands = plugin.settings().getStringList("handbook.commands");
        int limit = commands.size() <= 45 && menu.centered() ? 21 : 54;
        for (int i = page * limit; i < Math.min(commands.size(), (page + 1) * limit); i++) {
            String[] lesson = commands.get(i).split(" — ", 2);
            menu.button(
                    i,
                    MenuIcons.command(lesson[0]),
                    "&b" + lesson[0],
                    right -> {
                        p.closeInventory();
                        net.md_5.bungee.api.chat.TextComponent link =
                                new net.md_5.bungee.api.chat.TextComponent(lesson[0]);
                        link.setClickEvent(
                                new net.md_5.bungee.api.chat.ClickEvent(
                                        net.md_5.bungee.api.chat.ClickEvent.Action.SUGGEST_COMMAND,
                                        lesson[0]));
                        p.spigot().sendMessage(link);
                    },
                    "&7" + Lang.handbook(i, lesson[0], lesson[1]),
                    Lang.raw("home.click-for-a-chat-suggestion"));
        }
        if (page > 0)
            menu.button(
                    45,
                    Material.ARROW,
                    Lang.raw("home.previous-label"),
                    r -> help(p, page - 1),
                    Lang.raw("style.previous"));
        if ((page + 1) * limit < commands.size())
            menu.button(
                    51,
                    Material.PAPER,
                    Lang.raw("home.next-label"),
                    r -> help(p, page + 1),
                    Lang.raw("style.next"));
        if (commands.size() < 54)
            menu.button(53, Material.ARROW, Lang.raw("home.back"), r -> home(p));
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Switch between the three fully editable courses using one public entry |
     * | point.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public void handbook(Player player) {
        if (!player.hasPermission("helpgen.admin")) {
            player.closeInventory();
            plugin.playback()
                    .start(
                            player.getUniqueId(),
                            plugin.settings().getString("handbook.player-lesson", "docs_player"));
            return;
        }
        ConfigurationSection options = plugin.settings().getConfigurationSection("handbook");
        Menu menu =
                new Menu(
                        "handbook",
                        Lang.config(plugin.settings(), "handbook.title", "handbook.title"),
                        27,
                        false);
        for (String mode : ir.devwebs.helpgen.spigot.config.Defaults.MODES) {
            String key = mode + ".";
            String id = options.getString(key + "lesson");
            menu.button(
                    options.getInt(key + "slot"),
                    Material.matchMaterial(options.getString(key + "icon")),
                    Lang.config(plugin.settings(), "handbook." + key + "name", "handbook." + mode),
                    right -> {
                        player.closeInventory();
                        plugin.playback().start(player.getUniqueId(), id);
                    },
                    Lang.config(plugin.settings(), "handbook.description", "handbook.description"),
                    "&7/tutorial use " + mode);
        }
        menu.open(player);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Workflows reuse the same permission-checked dispatcher as individual   |
     * | commands.                                                              |
     * >------------------------------------------------------------------------<
     */
    public void workflows(Player p, int page) {
        Menu menu = new Menu("workflows", Lang.raw("home.helpgen-workflows"), 54, true);
        List<String> ids = new ArrayList<>(Schema.keys(plugin.settings(), "workflows"));
        for (int i = page * 45; i < Math.min(ids.size(), page * 45 + 45); i++) {
            String id = ids.get(i);
            menu.button(
                    i % 45,
                    Material.PAPER,
                    "&b" + id,
                    right -> {
                        if (right) browse(p, "workflows", 0);
                        else {
                            p.closeInventory();
                            run(p, "workflow " + id);
                        }
                    },
                    Lang.raw("home.click-to-run-right-click-to-edit"));
        }
        menu.button(
                49,
                Material.EMERALD,
                Lang.raw("home.new-workflow"),
                r ->
                        ask(
                                p,
                                Lang.raw("prompts.name-command-command"),
                                line -> {
                                    String[] pair = line.split(" ", 2);
                                    Schema.require(
                                            pair.length == 2,
                                            Lang.raw("prompts.name-command-command"));
                                    Schema.identifier(pair[0]);
                                    Schema.require(
                                            !plugin.settings().contains("workflows." + pair[0]),
                                            "Already exists");
                                    plugin.edit(
                                            copy ->
                                                    Editor.set(
                                                            copy,
                                                            "workflows." + pair[0],
                                                            pair[1],
                                                            p));
                                    workflows(p, 0);
                                }));
        if (page > 0)
            menu.button(45, Material.ARROW, Lang.raw("home.previous"), r -> workflows(p, page - 1));
        if ((page + 1) * 45 < ids.size())
            menu.button(53, Material.ARROW, Lang.raw("home.next"), r -> workflows(p, page + 1));
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Open one page of lessons available to this viewer.                     |
     * >------------------------------------------------------------------------<
     */
    public void catalog(Player p, int page) {
        new CatalogMenu(plugin).catalog(p, page);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Filter the lesson index by renderer and expose a separate preview      |
     * | click.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public void mode(Player p, String mode, int page) {
        Menu menu = new Menu("modes", Lang.raw("home.helpgen") + mode, 54, true);
        int index = 0;
        for (String id : plugin.playback().tutorials()) {
            String path = "tutorials." + id;
            if (!mode.equals(plugin.settings().getString(path + ".mode"))) continue;
            int slot = index++ - page * 45;
            if (slot < 0 || slot >= 45) continue;
            menu.button(
                    slot,
                    Material.BOOK,
                    "&b" + id,
                    right -> {
                        if (right) {
                            p.closeInventory();
                            plugin.playback().begin(p, id, true);
                        } else browse(p, path, 0);
                    },
                    Lang.raw("home.click-to-edit-right-click-to-preview"));
        }
        menu.button(45, Material.ARROW, Lang.raw("home.back"), r -> home(p));
        if (page > 0)
            menu.button(
                    46,
                    Material.PAPER,
                    Lang.raw("home.previous-label"),
                    r -> mode(p, mode, page - 1));
        if (index > (page + 1) * 45)
            menu.button(
                    53, Material.PAPER, Lang.raw("home.next-label"), r -> mode(p, mode, page + 1));
        menu.button(
                49,
                Material.EMERALD,
                Lang.raw("home.create"),
                r ->
                        ask(
                                p,
                                Lang.raw("prompts.tutorial-name"),
                                value -> {
                                    run(p, mode + " create " + value);
                                    browse(p, "tutorials." + value, 0);
                                }));
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Show only installed language packs and recheck operator status before  |
     * | activation.                                                            |
     * >------------------------------------------------------------------------<
     */
    public void language(Player p, int page) {
        Schema.require(p.isOp(), "Operator required");
        Menu menu = new Menu("languages", Lang.raw("prompts.language"), 54, true);
        List<String> packs = plugin.configs().languages().available();
        for (int i = page * 45; i < Math.min(packs.size(), (page + 1) * 45); i++) {
            String id = packs.get(i);
            menu.button(
                    i % 45,
                    id.equals(plugin.settings().getString("settings.language"))
                            ? Material.EMERALD
                            : Material.BOOK,
                    id,
                    r -> {
                        plugin.commands().admin(p, new String[] {"lang", id});
                        home(p);
                    },
                    Lang.raw("style.language"));
        }
        menu.button(45, Material.ARROW, Lang.raw("editor.back"), r -> home(p));
        if (page > 0)
            menu.button(
                    46, Material.PAPER, Lang.raw("editor.previous"), r -> language(p, page - 1));
        if ((page + 1) * 45 < packs.size())
            menu.button(53, Material.PAPER, Lang.raw("editor.next"), r -> language(p, page + 1));
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Walk the live configuration tree and choose controls according to each |
     * | leaf type.                                                             |
     * >------------------------------------------------------------------------<
     */
    public void browse(Player p, String path, int page) {
        ConfigurationSection section =
                path.isEmpty()
                        ? plugin.settings()
                        : plugin.settings().getConfigurationSection(path);
        if (section == null) {
            home(p);
            return;
        }
        Menu menu =
                new Menu(
                        "editor",
                        "&3"
                                + (path.isEmpty()
                                        ? Lang.raw("editor.configuration")
                                        : section.getName()),
                        54,
                        true);
        List<String> keys = new ArrayList<>(section.getKeys(false));
        for (int i = page * 45; i < Math.min(keys.size(), (page + 1) * 45); i++) {
            String key = keys.get(i);
            String at = path.isEmpty() ? key : path + "." + key;
            Object old = section.get(key);
            if (old instanceof ConfigurationSection) {
                menu.button(
                        i % 45,
                        Material.CHEST,
                        "&b" + key,
                        r -> {
                            if (at.endsWith(".reward.items")) rewards(p, path.split("\\.")[1]);
                            else browse(p, at, 0);
                        },
                        Lang.raw("editor.open-section"));
            } else {
                String value = key.equals("password") ? "••••" : String.valueOf(old);
                menu.button(
                        i % 45,
                        old instanceof Boolean ? Material.LEVER : Material.PAPER,
                        "&e" + key,
                        right -> {
                            if (at.equals("settings.language")) {
                                language(p, 0);
                                return;
                            }
                            if (right && old instanceof List) {
                                new ListMenu(plugin, p, at, page).open(0);
                                return;
                            }
                            Prompt update =
                                    input -> {
                                        plugin.edit(
                                                copy ->
                                                        ConfigEditor.edit(
                                                                copy, "set", at, input, p));
                                        ir.devwebs.helpgen.spigot.command.CommandFeedback.setting(
                                                plugin, p, at);
                                        browse(p, path, page);
                                    };
                            if (old instanceof Boolean)
                                update.accept(String.valueOf(!(Boolean) old));
                            else if (right && (key.equals("loc") || at.endsWith(".npc.spawn")))
                                update.accept("@here");
                            else ask(p, at + Lang.raw("prompts.list-a-b-empty-or"), update);
                        },
                        "&f" + value,
                        ir.devwebs.helpgen.spigot.config.FieldGuide.hint(plugin.settings(), at),
                        old instanceof List
                                ? Lang.raw("editor.list")
                                : (key.equals("loc") || at.endsWith(".npc.spawn"))
                                        ? Lang.raw("editor.right-click-use-current-pose")
                                        : Lang.raw("editor.click-to-edit"));
            }
        }
        int split = path.lastIndexOf('.');
        menu.button(
                45,
                Material.ARROW,
                Lang.raw("editor.back-label"),
                r -> {
                    if (path.isEmpty()) home(p);
                    else browse(p, split < 0 ? "" : path.substring(0, split), 0);
                });
        if (page > 0)
            menu.button(
                    46,
                    Material.PAPER,
                    Lang.raw("editor.previous-label"),
                    r -> browse(p, path, page - 1));
        if (keys.size() > (page + 1) * 45)
            menu.button(
                    53,
                    Material.PAPER,
                    Lang.raw("editor.next-label"),
                    r -> browse(p, path, page + 1));
        if (path.startsWith("tutorials.")) shortcuts(menu, p, path);
        String dynamic =
                path.matches("tutorials\\.[^.]+\\.steps\\.[^.]+\\.texts\\.\\d+")
                        ? path + ".lang"
                        : path;
        if (ConfigEditor.dynamic(dynamic + ".test")) {
            menu.button(
                    48,
                    Material.EMERALD,
                    Lang.raw("editor.newKey"),
                    r ->
                            ask(
                                    p,
                                    Lang.raw("prompts.add"),
                                    v -> {
                                        String[] pair = v.split(" +", 2);
                                        Schema.require(
                                                pair.length == 2
                                                        && ConfigEditor.dynamic(
                                                                dynamic + "." + pair[0]),
                                                "Invalid key");
                                        plugin.edit(
                                                tree ->
                                                        ConfigEditor.edit(
                                                                tree,
                                                                "set",
                                                                dynamic + "." + pair[0],
                                                                pair[1],
                                                                p));
                                        browse(p, path, page);
                                    }));
            menu.button(
                    50,
                    Material.BARRIER,
                    Lang.raw("editor.deleteKey"),
                    r ->
                            ask(
                                    p,
                                    Lang.raw("prompts.remove"),
                                    v -> {
                                        plugin.edit(
                                                tree ->
                                                        ConfigEditor.edit(
                                                                tree,
                                                                "unset",
                                                                dynamic + "." + v,
                                                                "",
                                                                p));
                                        browse(p, path, 0);
                                    }));
        }
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Offer contextual editing tools only at a lesson or stage root.         |
     * >------------------------------------------------------------------------<
     */
    private void shortcuts(Menu menu, Player p, String path) {
        String[] parts = path.split("\\.");
        String id = parts[1];
        String root = "tutorials." + id;
        String mode = plugin.settings().getString(root + ".mode");
        if (parts.length == 2 || path.equals(root + ".steps")) {
            menu.button(
                    47,
                    Material.EMERALD,
                    Lang.raw("editor.add-stage"),
                    r ->
                            ask(
                                    p,
                                    Lang.raw("prompts.stage-name"),
                                    value -> {
                                        run(p, mode + " add " + id + " " + value);
                                        browse(p, root + ".steps." + value, 0);
                                    }));
            menu.button(
                    48,
                    Material.ENDER_EYE,
                    Lang.raw("editor.preview"),
                    r -> {
                        p.closeInventory();
                        plugin.playback().begin(p, id, true);
                    });
            menu.button(49, Material.GOLD_INGOT, Lang.raw("editor.rewards"), r -> rewards(p, id));
            menu.button(
                    50,
                    Material.CLOCK,
                    Lang.raw("editor.timeline"),
                    r -> TimelineMenu.open(plugin, p, id, 0));
            menu.button(
                    51,
                    Material.BARRIER,
                    Lang.raw("editor.delete-tutorial"),
                    r ->
                            ask(
                                    p,
                                    Lang.raw("prompts.delete", id),
                                    value -> {
                                        Schema.require(value.equals(id), "Cancelled");
                                        run(p, mode + " delete " + id);
                                        mode(p, mode, 0);
                                    }));
        } else if (parts.length == 4 && parts[2].equals("steps")) {
            String stage = parts[3];
            String suffix = " " + id + " " + stage + " ";
            String[] actions = {"frame", "text", "swap", "path"};
            String[] prompts = {
                Lang.raw("prompts.index-and-time-1-0-5s-0s"),
                Lang.raw("prompts.index-time-message-1-3s-hello-0s"),
                Lang.raw("editor.swap-with-stage-number"),
                Lang.raw("prompts.route")
            };
            for (int i = 0; i < actions.length; i++) {
                String action = actions[i];
                String prompt = prompts[i];
                menu.button(
                        47 + i,
                        Material.WRITABLE_BOOK,
                        "&b" + action,
                        r ->
                                ask(
                                        p,
                                        prompt,
                                        value -> {
                                            run(p, mode + " " + action + suffix + value);
                                            browse(p, path, 0);
                                        }),
                        "&7" + prompt);
            }
            menu.button(
                    46,
                    Material.COMPARATOR,
                    Lang.raw("editor.ordered-task"),
                    r ->
                            ask(
                                    p,
                                    Lang.raw("prompts.index-and-rule-1-open-chest-target"),
                                    v -> {
                                        run(p, mode + " task" + suffix + v);
                                        browse(p, path, 0);
                                    }));
            menu.button(
                    51,
                    Material.BLAZE_ROD,
                    Lang.raw("editor.route-wand"),
                    r -> run(p, mode + " wand" + suffix));
            menu.button(
                    52,
                    Material.BARRIER,
                    Lang.raw("editor.remove-stage"),
                    r ->
                            ask(
                                    p,
                                    Lang.raw("prompts.delete", stage),
                                    value -> {
                                        Schema.require(value.equals(stage), "Cancelled");
                                        run(p, mode + " remove" + suffix);
                                        browse(p, root, 0);
                                    }));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Start the item palette on the first page.                              |
     * >------------------------------------------------------------------------<
     */
    public void rewards(Player p, String id) {
        new RewardMenu(plugin).rewards(p, id, 0);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Dispatch an inventory action through the same administrative           |
     * | permission checks.                                                     |
     * >------------------------------------------------------------------------<
     */
    private void run(Player p, String command) throws Exception {
        plugin.commands().admin(p, command.trim().split(" +"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Close the inventory and expire the single-use chat prompt after sixty  |
     * | seconds.                                                               |
     * >------------------------------------------------------------------------<
     */
    public void ask(Player p, String prompt, Prompt handler) {
        p.closeInventory();
        waiting.put(p.getUniqueId(), handler);
        Lang.send(
                p,
                "chat.input",
                Lang.style(prompt),
                plugin.settings().getString("editor.cancel-word"));
        plugin.tasks()
                .later(
                        p,
                        () -> waiting.remove(p.getUniqueId(), handler),
                        plugin.settings().getInt("editor.prompt-ticks"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Capture prompt input on the chat thread and schedule the edit on the   |
     * | owner thread.                                                          |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void input(AsyncPlayerChatEvent event) {
        Player p = event.getPlayer();
        Prompt prompt = waiting.remove(p.getUniqueId());
        if (prompt == null) return;
        event.setCancelled(true);
        String value = event.getMessage();
        plugin.tasks()
                .later(
                        p,
                        () -> {
                            if (!p.isOnline() || !p.hasPermission("helpgen.admin")) return;
                            try {
                                if (value.equalsIgnoreCase(
                                        plugin.settings().getString("editor.cancel-word"))) home(p);
                                else prompt.accept(value);
                            } catch (Exception error) {
                                Lang.error(p, error);
                            }
                        },
                        1);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Cancel item transfers and verify the same menu is still open on the    |
     * | next tick.                                                             |
     * >------------------------------------------------------------------------<
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void click(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof Menu)) return;
        if (event.isCancelled()
                && event.getWhoClicked().getGameMode() != org.bukkit.GameMode.SPECTATOR) return;
        event.setCancelled(true);
        if (!event.isLeftClick() && !event.isRightClick()) return;
        Menu menu = (Menu) top.getHolder();
        Player p = (Player) event.getWhoClicked();
        int raw = event.getRawSlot();
        int slot = menu.logicalSlot(raw);
        boolean right = event.isRightClick();
        ItemStack item = event.getCurrentItem() == null ? null : event.getCurrentItem().clone();
        plugin.tasks()
                .later(
                        p,
                        () -> {
                            if (!p.isOnline()
                                    || p.getOpenInventory().getTopInventory().getHolder() != menu)
                                return;
                            if (menu.admin && !p.hasPermission("helpgen.admin")) return;
                            try {
                                if (menu.rewardId != null
                                        && raw >= top.getSize()
                                        && item != null
                                        && !item.getType().isAir()) {
                                    String path = "tutorials." + menu.rewardId + ".reward.items.";
                                    plugin.edit(
                                            copy -> {
                                                Schema.require(
                                                        copy.contains("tutorials." + menu.rewardId),
                                                        "Tutorial removed");
                                                for (int i = 1 + 18 * menu.rewardPage;
                                                        i <= 18 * (menu.rewardPage + 1);
                                                        i++) {
                                                    if (!copy.contains(path + i)) {
                                                        copy.set(path + i, item);
                                                        return;
                                                    }
                                                }
                                                throw new IllegalArgumentException(
                                                        "This page is full");
                                            });
                                    new RewardMenu(plugin)
                                            .rewards(p, menu.rewardId, menu.rewardPage);
                                } else if (menu.actions.containsKey(slot)) {
                                    plugin.interactions().button(p, menu, slot);
                                    menu.actions.get(slot).run(right);
                                }
                            } catch (Exception failure) {
                                Lang.error(p, failure);
                            }
                        },
                        1);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep real inventory items out of virtual menu slots.                   |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Discard any unfinished chat prompt when its owner disconnects.         |
     * >------------------------------------------------------------------------<
     */
    @EventHandler
    public void quit(PlayerQuitEvent event) {
        waiting.remove(event.getPlayer().getUniqueId());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Close only inventory windows owned by this plugin.                     |
     * >------------------------------------------------------------------------<
     */
    public void closeAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu)
                p.closeInventory();
        }
        waiting.clear();
    }
}
