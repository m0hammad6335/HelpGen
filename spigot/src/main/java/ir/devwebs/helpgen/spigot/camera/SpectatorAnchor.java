package ir.devwebs.helpgen.spigot.camera;

import ir.devwebs.helpgen.spigot.platform.Versions;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;

/**
 * <------------------------------------------------------------------------>
 * | Use a spectator target for locked shots. PlayerMoveEvent alone ignores |
 * | tiny mouse deltas.                                                     |
 * >------------------------------------------------------------------------<
 */
public final class SpectatorAnchor {
    private final Player viewer;
    private ArmorStand target;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize SpectatorAnchor with viewer.                                |
     * >------------------------------------------------------------------------<
     */
    public SpectatorAnchor(Player viewer) {
        this.viewer = viewer;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Bind the spectator camera to an invisible marker at the intended eye   |
     * | position.                                                              |
     * >------------------------------------------------------------------------<
     */
    public void attach(Location pose) {
        release();
        Location eye = pose.clone().add(0, viewer.getEyeHeight(), 0);
        target = (ArmorStand) Versions.display(eye, "ARMOR_STAND");
        target.setVisible(false);
        target.setMarker(true);
        target.setSilent(true);
        target.setCollidable(false);
        target.teleport(eye.subtract(0, target.getEyeHeight(), 0));
        target.setRotation(pose.getYaw(), pose.getPitch());
        maintain();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reattach if the client dismounts outside the normal stop/restore       |
     * | sequence.                                                              |
     * >------------------------------------------------------------------------<
     */
    public void maintain() {
        if (target != null
                && target.isValid()
                && viewer.getGameMode() == GameMode.SPECTATOR
                && !target.equals(viewer.getSpectatorTarget())) viewer.setSpectatorTarget(target);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Detach the viewer and remove the temporary camera marker even on       |
     * | failure.                                                               |
     * >------------------------------------------------------------------------<
     */
    public void release() {
        if (target == null) return;
        try {
            if (viewer.getGameMode() == GameMode.SPECTATOR
                    && target.equals(viewer.getSpectatorTarget())) viewer.setSpectatorTarget(null);
        } finally {
            target.remove();
            target = null;
        }
    }
}
