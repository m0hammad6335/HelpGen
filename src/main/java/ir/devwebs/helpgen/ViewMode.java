package ir.devwebs.helpgen;

import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.entity.ArmorStand;
import org.bukkit.util.Vector;

/**
 * Calculates and draws the player-relative marker used by the view guide mode.
 *
 * An invisible marker ArmorStand acts as a portable camera target. This keeps
 * the player's body at its original location while a spectator camera follows
 * a configurable position around that body, including on the 1.8 API baseline.
 */
final class ViewMode {
    private ViewMode() { }

    /**
     * Calculates the desired anchor around a player and eases toward it.
     *
     * @param player guide recipient
     * @param origin stable point around which the view is positioned
     * @param config the guide's {@code view} configuration section
     * @param current previous anchor, or {@code null} on the first update
     * @param phaseSeconds elapsed guide time in seconds
     * @return the new anchor, oriented using the configured facing rule
     */
    static Location update(Player player, Location origin, ConfigurationSection config,
                           Location current, double phaseSeconds) {
        Location eye = origin.clone().add(0, 1.62, 0);
        float playerYaw = origin.getYaw();
        double radians = Math.toRadians(playerYaw);
        Vector forward = new Vector(-Math.sin(radians), 0, Math.cos(radians));
        Vector right = new Vector(Math.cos(radians), 0, Math.sin(radians));

        String preset = config.getString("preset", "front").toLowerCase();
        double distance = config.getDouble("distance", 1.6);
        double height = config.getDouble("height", -0.15);
        double side = config.getDouble("side", 0.0);

        switch (preset) {
            case "behind":
                distance = -Math.abs(distance);
                break;
            case "left":
                side -= Math.abs(distance);
                distance = 0;
                break;
            case "right":
                side += Math.abs(distance);
                distance = 0;
                break;
            case "overhead":
                height += Math.abs(distance);
                distance = 0;
                break;
            case "shoulder_left":
                side -= Math.abs(config.getDouble("shoulder-offset", 0.65));
                distance = config.getDouble("shoulder-forward", 0.8);
                break;
            case "shoulder_right":
                side += Math.abs(config.getDouble("shoulder-offset", 0.65));
                distance = config.getDouble("shoulder-forward", 0.8);
                break;
            case "orbit":
                double radius = Math.max(0, config.getDouble("orbit.radius", 1.8));
                double speed = config.getDouble("orbit.degrees-per-second", 35.0);
                double angle = Math.toRadians(phaseSeconds * speed
                        + config.getDouble("orbit.start-angle", 0.0));
                distance = Math.cos(angle) * radius;
                side += Math.sin(angle) * radius;
                break;
            case "front":
            case "offset":
                break;
            default:
                preset = "front";
                break;
        }

        Location desired = eye.clone()
                .add(forward.multiply(distance))
                .add(right.multiply(side))
                .add(0, height, 0);

        double smoothing = Math.max(0, Math.min(1, config.getDouble("smoothing", 0.35)));
        Location result;
        if (current == null || !current.getWorld().equals(desired.getWorld()) || smoothing >= 1) {
            result = desired;
        } else if (smoothing <= 0) {
            result = current.clone();
        } else {
            result = current.clone().add(
                    (desired.getX() - current.getX()) * smoothing,
                    (desired.getY() - current.getY()) * smoothing,
                    (desired.getZ() - current.getZ()) * smoothing);
        }

        String facing = config.getString("facing", "player").toLowerCase();
        if (facing.equals("player")) {
            face(result, eye);
        } else if (facing.equals("forward")) {
            result.setYaw(playerYaw);
            result.setPitch(eye.getPitch());
        } else if (facing.equals("fixed")) {
            result.setYaw((float) config.getDouble("yaw", playerYaw));
            result.setPitch((float) config.getDouble("pitch", eye.getPitch()));
        }
        return result;
    }

    /** Creates the invisible entity used as the spectator camera target. */
    static ArmorStand createAnchor(Player player, Location location) {
        ArmorStand anchor = location.getWorld().spawn(location, ArmorStand.class);
        anchor.setVisible(false);
        anchor.setSmall(true);
        anchor.setBasePlate(false);
        anchor.setArms(false);
        anchor.setCustomNameVisible(false);
        anchor.setRemoveWhenFarAway(false);
        try {
            ArmorStand.class.getMethod("setMarker", boolean.class).invoke(anchor, true);
        } catch (ReflectiveOperationException ignored) {
            // Marker hitboxes are unavailable on some legacy APIs.
        }
        try {
            org.bukkit.entity.Entity.class.getMethod("setGravity", boolean.class)
                    .invoke(anchor, false);
        } catch (ReflectiveOperationException ignored) {
            // Gravity control is unavailable on some legacy server APIs.
        }
        try {
            org.bukkit.entity.Entity.class.getMethod("setInvulnerable", boolean.class)
                    .invoke(anchor, true);
        } catch (ReflectiveOperationException ignored) {
            // Older Bukkit versions keep the marker harmless through invisibility.
        }
        try {
            org.bukkit.entity.Entity.class.getMethod("setPersistent", boolean.class)
                    .invoke(anchor, false);
        } catch (ReflectiveOperationException ignored) {
            // This API was added after the compatibility baseline.
        }
        player.setGameMode(org.bukkit.GameMode.SPECTATOR);
        if (!setTarget(player, anchor)) {
            anchor.remove();
            throw new IllegalStateException("This server does not support spectator camera targets.");
        }
        return anchor;
    }

    /** Moves an existing camera anchor without exposing a teleport to players. */
    static void moveAnchor(Player player, ArmorStand anchor, Location desired) {
        if (anchor == null || !anchor.isValid()) return;
        if (desired.getWorld() != anchor.getWorld()) {
            anchor.teleport(desired);
            if (!setTarget(player, anchor)) {
                throw new IllegalStateException("Could not attach the view camera target.");
            }
            return;
        }
        anchor.teleport(desired);
    }

    /** Removes the camera carrier during session cleanup. */
    static void removeAnchor(Player player, ArmorStand anchor) {
        if (player != null) {
            try {
                setTarget(player, null);
            } catch (RuntimeException ignored) {
                // The player may already be disconnecting or changing worlds.
            }
        }
        if (anchor != null && anchor.isValid()) anchor.remove();
    }

    private static boolean setTarget(Player player, org.bukkit.entity.Entity target) {
        try {
            Player.class.getMethod("setSpectatorTarget", org.bukkit.entity.Entity.class)
                    .invoke(player, target);
            return true;
        } catch (ReflectiveOperationException ignored) {
            // Spectator targeting is unavailable on some legacy server builds.
            return false;
        }
    }

    /** Draws a compact, low-cost trail that identifies the calculated anchor. */
    static void render(Player player, Location anchor) {
        if (anchor == null || anchor.getWorld() == null) return;
        player.playEffect(anchor, Effect.MOBSPAWNER_FLAMES, 0);
        player.playEffect(anchor.clone().add(0, 0.18, 0), Effect.HAPPY_VILLAGER, 0);
    }

    private static void face(Location from, Location target) {
        double dx = target.getX() - from.getX();
        double dy = target.getY() - from.getY();
        double dz = target.getZ() - from.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        from.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
        from.setPitch((float) -Math.toDegrees(Math.atan2(dy, horizontal)));
    }
}
