package ir.devwebs.helpgen.spigot.menu;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.playback.Session;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Player-only navigation, prompts and accessibility. No operator actions |
 * | are exposed here.                                                      |
 * >------------------------------------------------------------------------<
 */
public final class PlayerMenus {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the PlayerMenus utility class.                |
     * >------------------------------------------------------------------------<
     */
    private PlayerMenus() {}

    /**
     * <------------------------------------------------------------------------>
     * | Return false when the input should be handled by the normal playback   |
     * | dispatcher.                                                            |
     * >------------------------------------------------------------------------<
     */
    public static boolean command(HelpGen plugin, Player p, String[] a) throws Exception {
        UUID id = p.getUniqueId();
        Session active = plugin.playback().sessions.get(id);
        String arg = a.length > 1 ? a[1] : "";
        switch (a[0]) {
            case "answer":
                Schema.require(active != null, "No active tutorial");
                active.objectives.answer(Integer.parseInt(arg));
                p.closeInventory();
                break;
            case "rewards":
            case "choose":
                plugin.mail().open(p, 0);
                break;
            case "language":
                Schema.require(
                        plugin.settings().getStringList("settings.languages").contains(arg),
                        "Available: " + plugin.settings().getStringList("settings.languages"));
                plugin.save(id, record -> record.set("language", arg));
                Lang.send(p, "chat.captions", arg);
                break;
            case "speed":
                double speed = Double.parseDouble(arg);
                Schema.require(speed >= .25 && speed <= 4, "0.25–4");
                if (active != null) active.clock.setSpeed(speed);
                plugin.save(id, record -> record.set("speed", speed));
                Lang.send(p, "chat.speed", speed);
                break;
            case "access":
                access(plugin, p);
                break;
            case "party":
                plugin.parties().command(p, a);
                break;
            case "categories":
                categories(plugin, p);
                break;
            case "history":
            case "progress":
            case "category":
            case "search":
                progress(plugin, p, a[0], arg, 0);
                break;
            case "assistant":
                if (arg.equals("dismiss")) plugin.playback().stop(id);
                else {
                    if (active != null && active.mode.equals("npc")) active.visuals.summon();
                    else
                        plugin.playback()
                                .start(
                                        id,
                                        plugin.settings()
                                                .getString("settings.assistant", "docs_player"));
                }
                break;
            default:
                return false;
        }
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Access switches disable individual visual or sound effects for this    |
     * | UUID.                                                                  |
     * >------------------------------------------------------------------------<
     */
    public static void access(HelpGen plugin, Player player) {
        Menu menu = new Menu("access", Lang.raw("players.accessibility"), 27, false);
        int slot = 10;
        for (String option : Arrays.asList("sound", "motion", "shake", "effects")) {
            String key = "access." + option;
            UUID id = player.getUniqueId();
            boolean reduced =
                    plugin.data(id)
                            .getBoolean(
                                    key, plugin.settings().getBoolean("accessibility." + option));
            menu.button(
                    slot++,
                    Material.LEVER,
                    Lang.raw("players." + option)
                            + (reduced ? Lang.raw("players.reduced") : Lang.raw("players.enabled")),
                    right -> {
                        plugin.save(id, data -> data.set(key, !reduced));
                        access(plugin, player);
                    });
        }
        menu.open(player);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Buttons capture the current question so stale clicks cannot answer a   |
     * | later stage.                                                           |
     * >------------------------------------------------------------------------<
     */
    public static void question(HelpGen plugin, Session s, ConfigurationSection step) {
        Menu menu =
                new Menu(
                        "quiz",
                        s.format(step.getString("question", Lang.raw("players.choose"))),
                        54,
                        false);
        List<String> options = step.getStringList("answers");
        s.player.sendMessage(s.format(step.getString("question", "")));
        for (int i = 0; i < Math.min(54, options.size()); i++) {
            int number = i + 1;
            menu.button(
                    i,
                    Material.PAPER,
                    s.format(options.get(i)),
                    right -> {
                        if (s.step != step
                                || plugin.playback().sessions.get(s.player.getUniqueId()) != s)
                            return;
                        s.objectives.answer(number);
                        s.player.closeInventory();
                    });
            Lang.send(s.player, "chat.answer", number, s.format(options.get(i)));
        }
        menu.open(s.player);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Offer a saved cursor or a fresh run.                                   |
     * >------------------------------------------------------------------------<
     */
    public static void resume(HelpGen plugin, Player p, String id) {
        Menu menu = new Menu("resume", Lang.raw("players.continue") + id, 9, false);
        menu.button(
                2,
                Material.CLOCK,
                Lang.raw("players.resume"),
                r -> {
                    p.closeInventory();
                    plugin.playback().launch(p, id, false, true, "");
                });
        menu.button(
                6,
                Material.BOOK,
                Lang.raw("players.restart"),
                r -> {
                    p.closeInventory();
                    plugin.playback().start(p.getUniqueId(), id);
                });
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Ask before abandoning the current stage and its rewards.               |
     * >------------------------------------------------------------------------<
     */
    public static void skip(HelpGen plugin, Session s) {
        Menu menu = new Menu("skip", Lang.raw("players.skip-this-stage"), 9, false);
        menu.button(
                2,
                Material.EMERALD,
                Lang.raw("players.skip"),
                r -> {
                    s.player.closeInventory();
                    plugin.playback().control(s.player, "confirm");
                },
                Lang.raw("players.stage-rewards-are-lost"),
                Lang.raw("players.skipping-the-last-stage-completes-the-lesson"));
        menu.button(
                6,
                Material.BARRIER,
                Lang.raw("players.stay"),
                r -> {
                    s.awaitingSkip = false;
                    s.player.closeInventory();
                });
        menu.open(s.player);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Offer pause, stop and skip controls after interacting with a guide.    |
     * >------------------------------------------------------------------------<
     */
    public static void controls(HelpGen plugin, Session s) {
        Menu menu = new Menu("controls", Lang.raw("players.guide") + s.id, 9, false);
        menu.button(
                2,
                Material.CLOCK,
                s.run.paused() ? Lang.raw("players.resume-label") : Lang.raw("players.pause"),
                r -> {
                    s.player.closeInventory();
                    plugin.playback().control(s.player, s.run.paused() ? "resume" : "pause");
                });
        menu.button(
                4,
                Material.BARRIER,
                Lang.raw("players.stop"),
                r -> {
                    s.player.closeInventory();
                    plugin.playback().control(s.player, "stop");
                });
        menu.button(
                6,
                Material.ARROW,
                Lang.raw("players.next"),
                r -> {
                    s.player.closeInventory();
                    plugin.playback().control(s.player, "next");
                });
        menu.open(s.player);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Let the player open, postpone or suppress a contextual recommendation. |
     * >------------------------------------------------------------------------<
     */
    public static void suggest(HelpGen plugin, Player p, String id) {
        if (!p.isOnline() || plugin.playback().active(p.getUniqueId()).isPresent()) return;
        Menu menu = new Menu("suggestion", Lang.raw("players.need-help") + id, 9, false);
        menu.button(
                1,
                Material.BOOK,
                Lang.raw("players.show-tutorial"),
                r -> {
                    p.closeInventory();
                    plugin.playback().start(p.getUniqueId(), id);
                });
        menu.button(4, Material.CLOCK, Lang.raw("players.later"), r -> p.closeInventory());
        menu.button(
                7,
                Material.BARRIER,
                Lang.raw("players.don-t-ask-again"),
                r -> {
                    plugin.save(p.getUniqueId(), data -> data.set("ignore." + id, true));
                    p.closeInventory();
                });
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Group visible lessons by the configured category name.                 |
     * >------------------------------------------------------------------------<
     */
    private static void categories(HelpGen plugin, Player p) {
        Menu menu = new Menu("categories", Lang.raw("players.categories"), 54, false);
        Set<String> seen = new LinkedHashSet<>();
        for (String id : plugin.playback().tutorials()) {
            String category =
                    plugin.settings().getString("tutorials." + id + ".category", "General");
            if (seen.size() < 54 && seen.add(category))
                menu.button(
                        seen.size() - 1,
                        Material.BOOK,
                        category,
                        r -> progress(plugin, p, "category", category, 0));
        }
        menu.open(p);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Combine durable completion history with a live stage cursor.           |
     * >------------------------------------------------------------------------<
     */
    public static int percent(HelpGen plugin, Player player, String id) {
        return plugin.playback().playback().progress(player.getUniqueId(), id).percent();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Page through visible lessons, history or filtered search results.      |
     * >------------------------------------------------------------------------<
     */
    public static void progress(HelpGen plugin, Player p, String filter, String query, int page) {
        Menu menu = new Menu("progress", Lang.raw("players.tutorials") + filter, 54, false);
        int index = 0;
        for (String id : plugin.playback().tutorials()) {
            ConfigurationSection lesson =
                    plugin.settings().getConfigurationSection("tutorials." + id);
            if (!lesson.getBoolean("enabled")
                    || lesson.getBoolean("draft")
                    || !lesson.getBoolean("menu.visible")) continue;
            ConfigurationSection data = plugin.data(p.getUniqueId());
            int runs = data.getInt("runs." + id);
            if (filter.equals("history") && runs == 0) continue;
            if (filter.equals("category") && !lesson.getString("category").equalsIgnoreCase(query))
                continue;
            if (filter.equals("search") && !id.contains(query.toLowerCase(Locale.ROOT))) continue;
            int slot = index++ - 45 * page;
            if (slot < 0 || slot >= 45) continue;
            int percent = percent(plugin, p, id);
            int filled = Math.min(10, percent / 10);
            String bar =
                    "&a"
                            + "██████████".substring(0, filled)
                            + "&8"
                            + "██████████".substring(filled);
            menu.button(
                    slot,
                    Material.BOOK,
                    id,
                    r -> {
                        p.closeInventory();
                        plugin.playback().start(p.getUniqueId(), id);
                    },
                    bar + " &f" + percent + "%",
                    Lang.raw("players.runs") + runs,
                    Lang.raw("players.last-duration") + data.getInt("duration." + id) / 20.0 + "s",
                    Lang.raw("players.claimed") + data.getBoolean("claimed." + id),
                    runs == 0 ? "" : new Date(data.getLong("finished." + id)).toString());
        }
        if (page > 0)
            menu.button(
                    45,
                    Material.ARROW,
                    Lang.raw("players.back"),
                    r -> progress(plugin, p, filter, query, page - 1));
        if (index > (page + 1) * 45)
            menu.button(
                    53,
                    Material.ARROW,
                    Lang.raw("players.next"),
                    r -> progress(plugin, p, filter, query, page + 1));
        menu.button(47, Material.CHEST, Lang.raw("players.mailbox"), r -> plugin.mail().open(p, 0));
        menu.button(
                49,
                Material.BOOK,
                Lang.raw("players.categories-label"),
                r -> categories(plugin, p));
        menu.button(
                51,
                Material.LEVER,
                Lang.raw("players.accessibility-label"),
                r -> access(plugin, p));
        menu.open(p);
    }
}
