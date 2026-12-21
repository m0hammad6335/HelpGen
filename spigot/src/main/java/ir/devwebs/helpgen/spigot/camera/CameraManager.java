package ir.devwebs.helpgen.spigot.camera;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.playback.Session;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.potion.*;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | CameraManager transforms, optional resource-pack bars and reversible   |
 * | scene effects.                                                         |
 * >------------------------------------------------------------------------<
 */
public final class CameraManager {
    private final Session session;
    private final Player player;
    private final Map<PotionEffectType, PotionEffect> replaced = new HashMap<>();
    private final HelpGen plugin;
    private ConfigurationSection step;
    private Location center;
    private int age;
    private boolean bars;
    private Entity tracked;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize CameraManager with plugin, session.                         |
     * >------------------------------------------------------------------------<
     */
    public CameraManager(HelpGen plugin, Session session) {
        this.plugin = plugin;
        this.session = session;
        player = session.player;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Remember effects being overridden, including a missing previous        |
     * | effect.                                                                |
     * >------------------------------------------------------------------------<
     */
    private void effect(PotionEffectType type, int duration, int level) {
        if (!replaced.containsKey(type)) replaced.put(type, player.getPotionEffect(type));
        player.addPotionEffect(new PotionEffect(type, duration, level, false, false, false), true);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply the camera settings for the next destination.                    |
     * >------------------------------------------------------------------------<
     */
    public void enter(ConfigurationSection step, Location goal) {
        reset();
        age = 0;
        this.step = step;
        center = goal;
        String target = step.getString("track", "");
        tracked = null;
        if (target.startsWith("player ")) tracked = Bukkit.getPlayerExact(target.substring(7));
        if (target.startsWith("entity "))
            tracked = Bukkit.getEntity(UUID.fromString(target.substring(7)));
        if (target.startsWith("mob ")) {
            for (Entity entity : goal.getWorld().getNearbyEntities(goal, 32, 32, 32)) {
                if (entity.getType().name().equalsIgnoreCase(target.substring(4))) {
                    tracked = entity;
                    break;
                }
            }
        }
        if (session.reduced("effects")) return;
        bars = step.getBoolean("bars");
        if (bars)
            player.sendTitle(plugin.settings().getString("settings.bar-glyph"), "", 5, 72000, 5);
        String transition = step.getString("transition", "none").toLowerCase(Locale.ROOT);
        if (session.config.getBoolean("pack")
                && !transition.equals("none")
                && !transition.equals("darkness")) {
            int fadeIn = transition.equals("fade-out") ? 16 : 0;
            int fadeOut = transition.equals("fade-in") ? 16 : 5;
            player.sendTitle(
                    transition.equals("flash") ? "\uE003" : "\uE002", "", fadeIn, 2, fadeOut);
            if (bars)
                plugin.tasks()
                        .later(
                                player,
                                () -> {
                                    if (this.step == step && bars)
                                        player.sendTitle(
                                                plugin.settings().getString("settings.bar-glyph"),
                                                "",
                                                0,
                                                72000,
                                                5);
                                },
                                fadeIn + fadeOut + 2);
            return;
        }
        switch (transition) {
            case "flash":
                player.sendTitle("§f█", "", 0, 2, 8);
                break;
            case "fade-in":
                effect(PotionEffectType.BLINDNESS, 20, 1);
                break;
            case "fade-out":
                effect(PotionEffectType.BLINDNESS, 40, 2);
                break;
            case "darkness":
                PotionEffectType type = PotionEffectType.getByName("DARKNESS");
                effect(type == null ? PotionEffectType.BLINDNESS : type, 45, 0);
                break;
            default:
                break;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Apply orbit before tracking to keep the target centered.               |
     * >------------------------------------------------------------------------<
     */
    public Location pose(Location source, boolean travelling) {
        age++;
        Location at = source.clone();
        if (session.reduced("motion")) return center.clone();
        double radius = step.getDouble("orbit");
        if (!travelling && radius != 0) {
            double angle = Math.toRadians(age * step.getDouble("orbit-speed") / 20);
            at =
                    center.clone()
                            .add(
                                    radius * Math.cos(angle),
                                    step.getDouble("orbit-height"),
                                    radius * Math.sin(angle));
        }
        Location focus = radius == 0 ? null : center;
        String target = step.getString("track", "");
        if (target.equals("destination")) focus = center;
        if (target.equals("npc")) focus = session.guideFocus();
        if (target.startsWith("loc ")) focus = Locations.read(target.substring(4), center);
        if (tracked != null && tracked.isValid())
            focus =
                    tracked instanceof LivingEntity
                            ? ((LivingEntity) tracked).getEyeLocation()
                            : tracked.getLocation();
        if (focus != null
                && at.getWorld() == focus.getWorld()
                && at.distanceSquared(focus) > .001) {
            at.setDirection(focus.toVector().subtract(at.toVector()));
        }
        if (!session.reduced("shake")) {
            double shake = step.getDouble("shake");
            at.add(Math.sin(age * 2.5) * shake, Math.sin(age * 3.8) * shake, 0);
        }
        int zoom = step.getInt("zoom");
        if (zoom > 0 && age <= 20 && age % 2 == 0)
            effect(PotionEffectType.SLOW, 72000, (int) Math.ceil(zoom * age / 20d) - 1);
        return at;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Avoid additional teleports for a stationary camera without effects.    |
     * >------------------------------------------------------------------------<
     */
    public boolean dynamic() {
        return step.getDouble("orbit") != 0
                || step.getDouble("shake") != 0
                || !step.getString("track", "").isEmpty()
                || step.getInt("zoom") > 0 && age < 20;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Remove temporary overlays and restore any effects the scene replaced.  |
     * >------------------------------------------------------------------------<
     */
    public void reset() {
        for (Map.Entry<PotionEffectType, PotionEffect> previous : replaced.entrySet()) {
            player.removePotionEffect(previous.getKey());
            if (previous.getValue() != null) player.addPotionEffect(previous.getValue());
        }
        replaced.clear();
        if (bars) player.resetTitle();
        bars = false;
    }
}
