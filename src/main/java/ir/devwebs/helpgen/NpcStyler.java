package ir.devwebs.helpgen;

import java.lang.reflect.Method;
import java.util.Locale;
import org.bukkit.Location;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/** Applies optional NPC presentation settings without linking modern-only API types. */
final class NpcStyler {
    private NpcStyler() { }

    static void apply(LivingEntity entity, ConfigurationSection guide) {
        ConfigurationSection npc = guide.getConfigurationSection("npc");
        if (npc == null) npc = guide;

        String displayName = guide.getString("npc.name", guide.getString("name", "Guide"));
        entity.setCustomName(ChatColor.translateAlternateColorCodes('&', displayName));
        entity.setCustomNameVisible(guide.getBoolean("npc.name-visible", guide.getBoolean("name-visible", true)));
        invoke(entity, "setAI", new Class<?>[] { boolean.class }, npc.getBoolean("ai", false));
        invoke(entity, "setGravity", new Class<?>[] { boolean.class }, npc.getBoolean("gravity", false));
        invoke(entity, "setInvulnerable", new Class<?>[] { boolean.class }, npc.getBoolean("invulnerable", true));
        invoke(entity, "setSilent", new Class<?>[] { boolean.class }, npc.getBoolean("silent", true));
        invoke(entity, "setCollidable", new Class<?>[] { boolean.class }, npc.getBoolean("collidable", false));
        invoke(entity, "setGlowing", new Class<?>[] { boolean.class }, npc.getBoolean("glowing", false));
        invoke(entity, "setRemoveWhenFarAway", new Class<?>[] { boolean.class }, false);
        invoke(entity, "setPersistent", new Class<?>[] { boolean.class }, false);

        double scale = guide.getDouble("npc.scale", guide.getDouble("scale", 0.7));
        applyScale(entity, scale);
        applyPose(entity, npc.getString("pose", "standing"));
        applyVariant(entity, npc);
    }

    /** Calculates a stage-relative or player-relative display position and facing. */
    static Location position(Location stage, Player player, ConfigurationSection guide) {
        ConfigurationSection position = guide.getConfigurationSection("npc.position");
        if (position == null) position = guide;
        String anchor = position.getString("anchor", "stage").toLowerCase(Locale.ROOT);
        Location result = stage.clone();
        if ("player".equals(anchor) || "front".equals(anchor) || "side".equals(anchor)) {
            Location facing = player.getLocation();
            result = facing.clone();
            if ("front".equals(anchor)) {
                double[] offset = direction(facing.getYaw(), position.getDouble("forward", 2.0));
                result.add(offset[0], 0, offset[1]);
            } else if ("side".equals(anchor)) {
                double[] offset = direction(facing.getYaw() - 90, position.getDouble("side", 1.5));
                result.add(offset[0], 0, offset[1]);
            }
        }

        double offsetX = position.getDouble("x", 0.0);
        double offsetY = position.getDouble("y", 0.0);
        double offsetZ = position.getDouble("z", 0.0);
        float yaw = result.getYaw();
        double radians = Math.toRadians(yaw);
        result.add(offsetX * Math.cos(radians) - offsetZ * Math.sin(radians), offsetY,
                offsetX * Math.sin(radians) + offsetZ * Math.cos(radians));

        String facing = position.getString("facing", "player").toLowerCase(Locale.ROOT);
        if ("fixed".equals(facing)) {
            result.setYaw((float) position.getDouble("yaw", result.getYaw()));
            result.setPitch((float) position.getDouble("pitch", result.getPitch()));
        } else if ("stage".equals(facing)) {
            result.setYaw(stage.getYaw());
            result.setPitch(stage.getPitch());
        } else {
            Location look = player.getLocation();
            result.setYaw(look.getYaw());
            result.setPitch(look.getPitch());
        }
        return result;
    }

    private static double[] direction(float yaw, double distance) {
        double radians = Math.toRadians(yaw);
        return new double[] { -Math.sin(radians) * distance, Math.cos(radians) * distance };
    }

    private static void applyScale(LivingEntity entity, double scale) {
        try {
            Class<?> attributeType = Class.forName("org.bukkit.attribute.Attribute");
            Object attribute;
            try {
                attribute = attributeType.getField("SCALE").get(null);
            } catch (NoSuchFieldException oldName) {
                attribute = attributeType.getField("GENERIC_SCALE").get(null);
            }
            Object instance = LivingEntity.class.getMethod("getAttribute", attributeType).invoke(entity, attribute);
            if (instance != null) {
                Class<?> instanceType = Class.forName("org.bukkit.attribute.AttributeInstance");
                instanceType.getMethod("setBaseValue", double.class).invoke(instance, scale);
            }
        } catch (ReflectiveOperationException ignored) {
            // Entity scale is unavailable on older APIs. The configured value remains harmless.
        }
    }

    private static void applyPose(LivingEntity entity, String configuredPose) {
        try {
            Class<?> poseType = Class.forName("org.bukkit.entity.Pose");
            @SuppressWarnings({ "rawtypes", "unchecked" })
            Object pose = Enum.valueOf((Class<? extends Enum>) poseType.asSubclass(Enum.class),
                    configuredPose.toUpperCase(Locale.ROOT));
            entity.getClass().getMethod("setPose", poseType).invoke(entity, pose);
        } catch (ReflectiveOperationException | IllegalArgumentException ignored) {
            // Poses are a modern API feature and differ across server generations.
        }
    }

    private static void applyVariant(LivingEntity entity, ConfigurationSection npc) {
        invoke(entity, "setBaby", new Class<?>[] { boolean.class }, npc.getBoolean("baby", false));
        String profession = npc.getString("profession");
        if (profession == null || profession.trim().isEmpty()) return;
        try {
            Class<?> professionType = Class.forName("org.bukkit.entity.Villager$Profession");
            @SuppressWarnings({ "rawtypes", "unchecked" })
            Object value = Enum.valueOf((Class<? extends Enum>) professionType.asSubclass(Enum.class),
                    profession.toUpperCase(Locale.ROOT));
            entity.getClass().getMethod("setProfession", professionType).invoke(entity, value);
        } catch (ReflectiveOperationException | IllegalArgumentException ignored) {
            // Only villagers and APIs that expose professions support this option.
        }
    }

    private static void invoke(Object target, String name, Class<?>[] types, Object... values) {
        try {
            Method method = target.getClass().getMethod(name, types);
            method.invoke(target, values);
        } catch (ReflectiveOperationException ignored) {
            // Optional entity features are silently skipped on older server APIs.
        }
    }
}
