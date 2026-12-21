package ir.devwebs.helpgen.spigot.npc;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.display.DisplayManager;
import ir.devwebs.helpgen.spigot.integration.VirtualEntity;
import ir.devwebs.helpgen.spigot.platform.TaskScheduler;
import ir.devwebs.helpgen.spigot.platform.Versions;
import ir.devwebs.helpgen.spigot.text.Lang;
import ir.devwebs.helpgen.spigot.text.MessageManager;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

import java.lang.reflect.Method;
import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Per-session entities, including compatibility hooks for Citizens and   |
 * | modern scale attributes.                                               |
 * >------------------------------------------------------------------------<
 */
public final class NpcManager {
    private final HelpGen plugin;
    private final Player owner;
    private final ConfigurationSection config;
    private final DisplayManager labels;
    private final Actors actors;
    private final boolean clickable;
    private VirtualEntity virtual;
    private Entity interactionTarget;
    private Location current;
    private LivingEntity guide;
    private Object citizen;
    private Class<?> citizenApi;
    private static final Method HIDE = hideMethod();

    /**
     * <------------------------------------------------------------------------>
     * | Initialize NpcManager with plugin, owner, config.                      |
     * >------------------------------------------------------------------------<
     */
    public NpcManager(HelpGen plugin, Player owner, ConfigurationSection config) {
        this.plugin = plugin;
        this.owner = owner;
        this.config = config;
        this.clickable = requiresInteraction(config);
        this.labels = new DisplayManager(plugin, owner, config);
        this.actors = new Actors(plugin, owner, config);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Detect per-viewer hiding once on servers supporting it.                |
     * >------------------------------------------------------------------------<
     */
    private static Method hideMethod() {
        try {
            return Player.class.getMethod("hideEntity", Plugin.class, Entity.class);
        } catch (NoSuchMethodException legacy) {
            return null;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Conceal this session's guide, companions and labels from a different   |
     * | viewer.                                                                |
     * >------------------------------------------------------------------------<
     */
    public void hideFrom(Player viewer) {
        if (viewer.equals(owner) || HIDE == null) return;
        try {
            if (guide != null) HIDE.invoke(viewer, plugin, guide);
            if (interactionTarget != null) HIDE.invoke(viewer, plugin, interactionTarget);
            labels.hide(viewer);
            actors.hide(viewer);
        } catch (Exception error) {
            throw new IllegalStateException("Cannot hide tutorial entities", error);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Spawn once and move the same NPC throughout the route.                 |
     * >------------------------------------------------------------------------<
     */
    public void move(Location position) throws Exception {
        Location target = position.clone();
        if (config.getBoolean("npc.face-player") && owner.getWorld() == target.getWorld()) {
            Vector direction = owner.getLocation().toVector().subtract(target.toVector());
            if (direction.lengthSquared() > 0.001) target.setDirection(direction);
        }
        current = target;
        actors.move(target);
        String displayName =
                MessageManager.color(
                        Lang.style(config.getString("npc.name", "Guide"))
                                .replace("{player}", owner.getName()));
        if (plugin.hooks().packets() && config.getString("npc.mythic", "").isEmpty()) {
            if (virtual == null) {
                virtual =
                        plugin.hooks()
                                .virtual(
                                        owner, target, config.getString("npc.type"), skin(), false);
                virtual.text(displayName);
            }
            virtual.move(target);
            if (clickable) moveInteractionTarget(target);
            return;
        }
        if (guide == null) {
            String type = config.getString("npc.type", "WARDEN");
            String name = displayName;
            if (!config.getString("npc.mythic", "").isEmpty())
                guide = plugin.hooks().mythic(config.getString("npc.mythic"), target);
            else if (type.equals("PLAYER")) spawnCitizen(target, name);
            else {
                EntityType entity;
                try {
                    entity = EntityType.valueOf(type);
                } catch (IllegalArgumentException older) {
                    entity = EntityType.VILLAGER;
                }
                /*
                 * <------------------------------------------------------------------------>
                 * | Peaceful worlds remove hostile entities on the following tick.         |
                 * >------------------------------------------------------------------------<
                 */
                if (target.getWorld().getDifficulty() == Difficulty.PEACEFUL
                        && entity.getEntityClass() != null
                        && Monster.class.isAssignableFrom(entity.getEntityClass())) {
                    entity = EntityType.VILLAGER;
                }
                guide = (LivingEntity) target.getWorld().spawnEntity(target, entity);
                Schema.require(guide.isValid(), "NPC spawn was denied");
                guide.setAI(false);
                guide.setCustomName(name);
                guide.setCustomNameVisible(!name.isEmpty());
            }
            guide.setPersistent(false);
            guide.setGravity(false);
            guide.setInvulnerable(true);
            guide.setSilent(config.getBoolean("npc.silent"));
            guide.setGlowing(config.getBoolean("npc.glow"));
            guide.setCollidable(false);
            if (!(guide instanceof Player)) guide.setRemoveWhenFarAway(false);
            scale(guide, config.getDouble("npc.scale"));
            actors.equip(guide);
            emote(config.getString("npc.emote"));
            for (Player viewer : Bukkit.getOnlinePlayers()) hideFrom(viewer);
        } else {
            if (!guide.isValid() || !TaskScheduler.teleport(guide, target))
                throw new IllegalStateException("NPC unavailable");
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Create a temporary Citizens player and apply its skin before spawning. |
     * >------------------------------------------------------------------------<
     */
    private void spawnCitizen(Location target, String name) throws Exception {
        Schema.require(
                Bukkit.getPluginManager().isPluginEnabled("Citizens"), "PLAYER requires Citizens");
        Class<?> api = Class.forName("net.citizensnpcs.api.CitizensAPI");
        Class<?> registry = Class.forName("net.citizensnpcs.api.npc.NPCRegistry");
        citizenApi = Class.forName("net.citizensnpcs.api.npc.NPC");
        Object npcs = api.getMethod("getTemporaryNPCRegistry").invoke(null);
        citizen =
                registry.getMethod("createNPC", EntityType.class, String.class)
                        .invoke(npcs, EntityType.PLAYER, name);
        Class<?> skin = Class.forName("net.citizensnpcs.trait.SkinTrait");
        Object trait = citizenApi.getMethod("getOrAddTrait", Class.class).invoke(citizen, skin);
        skin.getMethod("setSkinName", String.class).invoke(trait, skin());
        citizenApi.getMethod("spawn", Location.class).invoke(citizen, target);
        guide = (LivingEntity) citizenApi.getMethod("getEntity").invoke(citizen);
        Schema.require(guide != null, "Citizens spawn failed");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Prefer native entity scaling and use an ageable model on older         |
     * | versions.                                                              |
     * >------------------------------------------------------------------------<
     */
    private static void scale(LivingEntity entity, double amount) {
        for (String name : Arrays.asList("SCALE", "GENERIC_SCALE")) {
            try {
                Attribute key = (Attribute) Attribute.class.getField(name).get(null);
                AttributeInstance attribute = entity.getAttribute(key);
                if (attribute != null) attribute.setBaseValue(amount);
                return;
            } catch (ReflectiveOperationException ignored) {
                /*
                 * <------------------------------------------------------------------------>
                 * | Older servers have no scale attribute.                                 |
                 * >------------------------------------------------------------------------<
                 */
            }
        }
        if (entity instanceof Ageable && amount < 0.8) ((Ageable) entity).setBaby();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Aim at the viewer's eye position when the guide is stationary.         |
     * >------------------------------------------------------------------------<
     */
    public void facePlayer() {
        if (guide == null) return;
        Schema.require(guide.isValid(), "NPC was removed");
        if (!config.getBoolean("npc.face-player") || owner.getWorld() != guide.getWorld()) return;
        Location position = guide.getLocation();
        Vector direction =
                owner.getEyeLocation().toVector().subtract(guide.getEyeLocation().toVector());
        if (direction.lengthSquared() < 0.001) return;
        position.setDirection(direction);
        if (guide instanceof Player) guide.teleport(position);
        else guide.setRotation(position.getYaw(), position.getPitch());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve a library alias before treating the value as a username.       |
     * >------------------------------------------------------------------------<
     */
    private String skin() {
        String key = config.getString("npc.skin", "");
        return plugin.settings().getString("skins." + key, key);
    }

    /**
     * <------------------------------------------------------------------------>
     * | A packet-only actor has no Bukkit entity. Pair it with a private       |
     * | interaction target.                                                    |
     * >------------------------------------------------------------------------<
     */
    private void moveInteractionTarget(Location at) throws Exception {
        if (interactionTarget == null) {
            interactionTarget = Versions.display(at, "INTERACTION");
            Class<?> type = Class.forName("org.bukkit.entity.Interaction");
            type.getMethod("setInteractionWidth", float.class).invoke(interactionTarget, 1.0f);
            type.getMethod("setInteractionHeight", float.class).invoke(interactionTarget, 2.1f);
            for (Player viewer : Bukkit.getOnlinePlayers()) hideFrom(viewer);
        } else if (!TaskScheduler.teleport(interactionTarget, at)) {
            throw new IllegalStateException("NPC unavailable");
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Only the primary model or its packet interaction target can confirm a  |
     * | guide prompt.                                                          |
     * >------------------------------------------------------------------------<
     */
    public boolean isGuide(Entity entity) {
        return entity != null && (entity.equals(guide) || entity.equals(interactionTarget));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Inspect click policy once per session, including per-stage overrides.  |
     * >------------------------------------------------------------------------<
     */
    static boolean requiresInteraction(ConfigurationSection config) {
        if (config.getBoolean("npc.require-click") || config.getBoolean("view.interactive"))
            return true;
        for (String stage : config.getStringList("order")) {
            String base = "steps." + stage + ".";
            if (config.getBoolean(base + "wait-click")
                    || "true".equals(config.getString(base + "npc-click"))) return true;
        }
        return false;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Include all visual helpers when filtering damage and non-owner         |
     * | interactions.                                                          |
     * >------------------------------------------------------------------------<
     */
    public boolean owns(Entity entity) {
        return isGuide(entity) || labels.owns(entity) || actors.owns(entity);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return a defensive copy of the most recent guide position.             |
     * >------------------------------------------------------------------------<
     */
    public Location position() {
        return current == null ? null : current.clone();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Attach the label to the active guide or use the configured view        |
     * | anchor.                                                                |
     * >------------------------------------------------------------------------<
     */
    public void show(String text, Location destination, int age) throws Exception {
        if (!config.getBoolean("display.hologram")) return;
        Location head = position();
        if (head != null)
            head.add(
                    0,
                    (guide == null ? 2 : guide.getHeight()) + config.getDouble("npc.text-height"),
                    0);
        labels.render(text, destination, head, age);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Forward gestures only to a spawned living guide.                       |
     * >------------------------------------------------------------------------<
     */
    public void emote(String animation) {
        if (guide != null) actors.emote(guide, animation);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Position the guide two blocks ahead on the horizontal plane.           |
     * >------------------------------------------------------------------------<
     */
    public void summon() throws Exception {
        Location location = owner.getLocation();
        location.setPitch(0);
        move(location.add(location.getDirection().multiply(2)));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Pause the route while the player catches up. Recall a lost guide       |
     * | without advancing the cursor.                                          |
     * >------------------------------------------------------------------------<
     */
    public boolean waitForPlayer(Location last) throws Exception {
        if (current == null || last == null) return false;
        double wait = config.getDouble("npc.wait-distance");
        double recall = config.getDouble("npc.return-distance");
        double distance =
                owner.getWorld() == last.getWorld()
                        ? owner.getLocation().distance(last)
                        : Double.MAX_VALUE;
        if (recall > 0 && distance > recall) {
            if (current.getWorld() != owner.getWorld() || current.distance(owner.getLocation()) > 4)
                summon();
            /*
             * <------------------------------------------------------------------------>
             * | The route may still reference the old waypoint after a successful      |
             * | recall.                                                                |
             * >------------------------------------------------------------------------<
             */
            /*
             * <------------------------------------------------------------------------>
             * | Resume once the guide and viewer are together, even if the old point   |
             * | is far away.                                                           |
             * >------------------------------------------------------------------------<
             */
            return current.getWorld() != owner.getWorld()
                    || current.distance(owner.getLocation()) > 4;
        }
        if (wait > 0 && distance > wait) {
            facePlayer();
            return true;
        }
        return false;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Trace a block outline and a downward arrow using viewer-only           |
     * | particles.                                                             |
     * >------------------------------------------------------------------------<
     */
    public void pointer(ConfigurationSection step, Location destination) {
        if (destination.getWorld() != owner.getWorld()) return;
        Location base = destination.getBlock().getLocation();
        if (step.getBoolean("pointer")) {
            for (int n = 0; n < 8; n++) {
                owner.spawnParticle(Particle.END_ROD, base.clone().add(.5, 1.3 + n * .1, .5), 1);
                if (n < 4)
                    for (int sign : new int[] {-1, 1})
                        owner.spawnParticle(
                                Particle.END_ROD,
                                base.clone().add(.5 + sign * n * .1, 1.3 + n * .1, .5),
                                1);
            }
        }
        if (step.getBoolean("highlight"))
            for (int n = 0; n <= 8; n++) {
                for (int a = 0; a < 2; a++)
                    for (int b = 0; b < 2; b++) {
                        owner.spawnParticle(Particle.END_ROD, base.clone().add(n / 8d, a, b), 1);
                        owner.spawnParticle(Particle.END_ROD, base.clone().add(a, n / 8d, b), 1);
                        owner.spawnParticle(Particle.END_ROD, base.clone().add(a, b, n / 8d), 1);
                    }
            }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Remove all temporary models, including Citizens and virtual entities.  |
     * >------------------------------------------------------------------------<
     */
    public void clear() {
        labels.clear();
        actors.clear();
        if (interactionTarget != null) interactionTarget.remove();
        interactionTarget = null;
        if (virtual != null) virtual.remove();
        virtual = null;
        current = null;
        if (citizen != null) {
            try {
                citizenApi.getMethod("destroy").invoke(citizen);
            } catch (Exception failure) {
                plugin.getLogger().warning(Lang.log("citizens", failure));
            }
        } else if (guide != null) guide.remove();
        guide = null;
        citizen = null;
    }
}
