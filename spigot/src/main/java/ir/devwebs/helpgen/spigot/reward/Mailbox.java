package ir.devwebs.helpgen.spigot.reward;

import ir.devwebs.helpgen.core.reward.RewardPolicy;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.event.RewardClaimEvent;
import ir.devwebs.helpgen.spigot.menu.Menu;
import ir.devwebs.helpgen.spigot.playback.Session;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * <------------------------------------------------------------------------>
 * | Reward pools, persistent choices and overflow share the player's       |
 * | database record.                                                       |
 * >------------------------------------------------------------------------<
 */
public final class Mailbox {
    private final HelpGen plugin;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Mailbox with plugin.                                        |
     * >------------------------------------------------------------------------<
     */
    public Mailbox(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Evaluate cooldown before rolling. A cancelled event never reserves     |
     * | payment.                                                               |
     * >------------------------------------------------------------------------<
     */
    public boolean eligible(Session session) {
        ConfigurationSection t = session.config;
        if (!t.getBoolean("reward.enabled")
                || !session.actions.matches(t.getStringList("reward.conditions"))) return false;
        ConfigurationSection data = plugin.data(session.player.getUniqueId());
        if (data.getBoolean("pending." + session.id)) return false;
        if (!RewardPolicy.available(
                t.getString("reward.period", "once"),
                t.getBoolean("reward.once"),
                data.getBoolean("claimed." + session.id),
                data.getLong("paid." + session.id),
                System.currentTimeMillis())) return false;
        return roll(t.getDouble("reward.chance", 100)) && new RewardClaimEvent(session).allow();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Draw one independent percentage chance for this item or reward.        |
     * >------------------------------------------------------------------------<
     */
    private boolean roll(double chance) {
        return RewardPolicy.roll(chance, ThreadLocalRandom.current());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Pool entries have a percentage followed by a material or provider      |
     * | item.                                                                  |
     * >------------------------------------------------------------------------<
     */
    private List<ItemStack> draw(String id) throws Exception {
        List<ItemStack> result = new ArrayList<>();
        if (id.isEmpty()) return result;
        Schema.require(plugin.settings().isList("pools." + id), "Unknown pool " + id);
        for (String line : plugin.settings().getStringList("pools." + id)) {
            String[] parts = line.split(" ", 2);
            Schema.require(parts.length == 2, "Pool entry: 50 DIAMOND 1");
            if (roll(Double.parseDouble(parts[0]))) result.add(plugin.hooks().item(parts[1]));
        }
        return result;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Deliver every successful pool roll through the overflow-safe inventory |
     * | path.                                                                  |
     * >------------------------------------------------------------------------<
     */
    public void pool(Session session, String name) throws Exception {
        for (ItemStack item : draw(name)) give(session.player, item);
    }

    /**
     * <------------------------------------------------------------------------>
     * | A branch loop cannot farm the same stage within a single run.          |
     * >------------------------------------------------------------------------<
     */
    public void stage(Session session) throws Exception {
        if (!session.paidStages.add(session.stageId())) return;
        pool(session, session.step.getString("reward-pool"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Consume a reserved reward and persist any player-choice group.         |
     * >------------------------------------------------------------------------<
     */
    public void deliver(Session session) throws Exception {
        Player p = session.player;
        ConfigurationSection t = session.config;
        String key = "pending." + session.id;
        if (!plugin.data(p.getUniqueId()).getBoolean(key)) return;
        List<ItemStack> items = draw(t.getString("reward.pool", ""));
        for (String slot : Schema.keys(t, "reward.items")) {
            ItemStack item = RewardManager.item(t, Integer.parseInt(slot));
            if (item != null) items.add(item);
        }
        items =
                RewardPolicy.select(
                        items,
                        t.getInt("reward.pick"),
                        t.getInt("reward.limit"),
                        ThreadLocalRandom.current());
        boolean choice = t.getBoolean("reward.choose") && !items.isEmpty();
        List<ItemStack> awards = new ArrayList<>(items);
        String group = UUID.randomUUID().toString();
        plugin.save(
                p.getUniqueId(),
                record -> {
                    record.set(key, null);
                    if (choice) record.set("choices." + group, awards);
                });
        if (choice) open(p, 0);
        else for (ItemStack item : awards) give(p, item);
        RewardManager.external(plugin, p, t);
        if (t.getBoolean("reward.animation") && !session.reduced("effects"))
            animate(session, awards);
        p.sendMessage(session.format(t.getString("reward.message", "")));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use a temporary, non-pickable item model for the reveal.               |
     * >------------------------------------------------------------------------<
     */
    private void animate(Session session, List<ItemStack> items) {
        Player player = session.player;
        if (!session.reduced("sound"))
            player.playSound(
                    player.getLocation(),
                    Sound.ENTITY_PLAYER_LEVELUP,
                    (float) plugin.settings().getDouble("playback.volume", 1),
                    (float) plugin.settings().getDouble("playback.pitch", 1));
        player.spawnParticle(Particle.END_ROD, player.getEyeLocation(), 30, .6, .6, .6);
        if (items.isEmpty()) return;
        ArmorStand stand =
                player.getWorld()
                        .spawn(
                                player.getLocation().add(player.getLocation().getDirection()),
                                ArmorStand.class);
        stand.setVisible(false);
        stand.setMarker(true);
        stand.setPersistent(false);
        stand.setGravity(false);
        stand.getEquipment().setHelmet(items.get(0));
        for (int i = 1; i <= 20; i++) {
            int frame = i;
            plugin.tasks()
                    .later(
                            player,
                            () -> {
                                if (frame == 20) stand.remove();
                                else stand.setRotation(frame * 18, 0);
                            },
                            i);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Store only leftovers so a partially full stack cannot duplicate items. |
     * >------------------------------------------------------------------------<
     */
    public void give(Player player, ItemStack item) throws Exception {
        Map<Integer, ItemStack> left = player.getInventory().addItem(item.clone());
        if (!left.isEmpty())
            plugin.save(
                    player.getUniqueId(),
                    record -> {
                        for (ItemStack extra : left.values())
                            record.set("mail." + UUID.randomUUID(), extra);
                    });
    }

    /**
     * <------------------------------------------------------------------------>
     * | Count outstanding choice groups, claims and individual overflow        |
     * | stacks.                                                                |
     * >------------------------------------------------------------------------<
     */
    public int pending(UUID id) {
        ConfigurationSection record = plugin.data(id);
        return Schema.keys(record, "mail").size()
                + Schema.keys(record, "choices").size()
                + Schema.keys(record, "pending").size();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Append the mailbox action only to the displayed copy, never to the     |
     * | collected item.                                                        |
     * >------------------------------------------------------------------------<
     */
    private static ItemStack display(ItemStack item, boolean choice) {
        ItemStack copy = item.clone();
        ItemMeta meta = copy.getItemMeta();
        if (meta != null) {
            List<String> lore =
                    meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.add(Lang.text(choice ? "rewards.choose-item" : "rewards.collect-item"));
            meta.setLore(lore);
            copy.setItemMeta(meta);
        }
        return copy;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Choosing a single option consumes its entire group.                    |
     * >------------------------------------------------------------------------<
     */
    public void open(Player p, int page) {
        UUID id = p.getUniqueId();
        ConfigurationSection record = plugin.data(id);
        Menu menu = new Menu("mailbox", Lang.raw("rewards.reward-mailbox"), 54, false);
        int cursor = -45 * page;
        for (String key : Schema.keys(record, "pending")) {
            int slot = cursor++;
            ConfigurationSection lesson =
                    plugin.settings().getConfigurationSection("tutorials." + key);
            if (slot < 0 || slot >= 45 || lesson == null) continue;
            menu.button(
                    slot,
                    Material.CHEST,
                    Lang.raw("rewards.collect") + key,
                    right -> {
                        deliver(
                                new Session(
                                        plugin,
                                        p,
                                        key,
                                        lesson,
                                        plugin.playback().completions(id, key),
                                        false));
                        open(p, 0);
                    });
        }
        for (String key : Schema.keys(record, "choices")) {
            String path = "choices." + key;
            for (Object value : record.getList(path)) {
                int slot = cursor++;
                if (slot < 0 || slot >= 45) continue;
                ItemStack item = (ItemStack) value;
                menu.put(
                        slot,
                        display(item, true),
                        right -> {
                            Schema.require(plugin.data(id).contains(path), "Already collected");
                            plugin.save(id, data -> data.set(path, null));
                            give(p, item);
                            open(p, 0);
                        });
            }
        }
        for (String key : Schema.keys(record, "mail")) {
            int slot = cursor++;
            if (slot < 0 || slot >= 45) continue;
            String path = "mail." + key;
            menu.put(
                    slot,
                    display(record.getItemStack(path), false),
                    right -> {
                        ItemStack item = plugin.data(id).getItemStack(path);
                        Schema.require(item != null, "Already collected");
                        plugin.save(id, data -> data.set(path, null));
                        give(p, item);
                        open(p, 0);
                    });
        }
        if (page > 0)
            menu.button(45, Material.ARROW, Lang.raw("rewards.back"), right -> open(p, page - 1));
        if (cursor > 45)
            menu.button(
                    53, Material.ARROW, Lang.raw("rewards.next-label"), right -> open(p, page + 1));
        menu.button(
                49,
                Material.BOOK,
                Lang.raw("rewards.pick-one-per-choice-group"),
                right -> p.closeInventory());
        menu.open(p);
    }
}
