package ir.devwebs.helpgen.spigot.integration;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.entity.data.*;
import com.github.retrooper.packetevents.protocol.entity.type.*;
import com.github.retrooper.packetevents.protocol.player.*;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.*;

import ir.devwebs.helpgen.spigot.config.Schema;

import net.kyori.adventure.text.Component;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * <------------------------------------------------------------------------>
 * | Optional PacketEvents renderer. No server entity is registered for     |
 * | these models.                                                          |
 * >------------------------------------------------------------------------<
 */
public final class Packets implements VirtualEntity {
    private static final AtomicInteger NEXT = new AtomicInteger(1900000000);
    private final int id = NEXT.decrementAndGet();
    private final UUID uuid = UUID.randomUUID();
    private final Player viewer;
    private final boolean human;
    private String previous;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Packets with viewer, at, name, skin, invisible.             |
     * >------------------------------------------------------------------------<
     */
    public Packets(Player viewer, Location at, String name, String skin, boolean invisible) {
        this.viewer = viewer;
        human = name.equals("PLAYER");
        EntityType type = EntityTypes.getByName("minecraft:" + name.toLowerCase(Locale.ROOT));
        Schema.require(type != null, "Packet model unavailable: " + name);
        if (human) {
            UserProfile profile = new UserProfile(uuid, "HelpGen");
            Player online = org.bukkit.Bukkit.getPlayerExact(skin);
            if (online != null) {
                User user = PacketEvents.getAPI().getPlayerManager().getUser(online);
                if (user != null && user.getProfile() != null)
                    profile.setTextureProperties(user.getProfile().getTextureProperties());
            }
            send(
                    new WrapperPlayServerPlayerInfoUpdate(
                            WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER,
                            new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(profile)));
        }
        send(
                new WrapperPlayServerSpawnEntity(
                        id,
                        Optional.of(uuid),
                        type,
                        vector(at),
                        at.getPitch(),
                        at.getYaw(),
                        at.getYaw(),
                        0,
                        Optional.empty()));
        if (invisible)
            send(
                    new WrapperPlayServerEntityMetadata(
                            id,
                            Arrays.asList(
                                    new EntityData<>(0, EntityDataTypes.BYTE, (byte) 32),
                                    new EntityData<>(5, EntityDataTypes.BOOLEAN, true))));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Convert a world location into the packet coordinate representation.    |
     * >------------------------------------------------------------------------<
     */
    private Vector3d vector(Location at) {
        return new Vector3d(at.getX(), at.getY(), at.getZ());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Send a single packet to the owning connection.                         |
     * >------------------------------------------------------------------------<
     */
    private void send(PacketWrapper<?> packet) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(viewer, packet);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep head and body rotation aligned on the viewer's client.            |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void move(Location at) {
        send(new WrapperPlayServerEntityTeleport(id, vector(at), at.getYaw(), at.getPitch(), true));
        send(new WrapperPlayServerEntityHeadLook(id, at.getYaw()));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Preserve section-code colors when the optional Adventure legacy        |
     * | serializer is available.                                               |
     * >------------------------------------------------------------------------<
     */
    private static Component caption(String label) {
        if (label.indexOf('§') < 0) return Component.text(label);
        try {
            Class<?> type =
                    Class.forName(
                            "net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer");
            Object serializer = type.getMethod("legacySection").invoke(null);
            return (Component)
                    type.getMethod("deserialize", String.class).invoke(serializer, label);
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return Component.text(org.bukkit.ChatColor.stripColor(label));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Avoid sending duplicate metadata for unchanged captions.               |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void text(String label) {
        if (label.equals(previous)) return;
        previous = label;
        send(
                new WrapperPlayServerEntityMetadata(
                        id,
                        Arrays.asList(
                                new EntityData<>(
                                        2,
                                        EntityDataTypes.OPTIONAL_ADV_COMPONENT,
                                        Optional.of(caption(label))),
                                new EntityData<>(3, EntityDataTypes.BOOLEAN, !label.isEmpty()))));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Remove both entity and player-list entries for virtual player models.  |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void remove() {
        send(new WrapperPlayServerDestroyEntities(id));
        if (human) send(new WrapperPlayServerPlayerInfoRemove(Collections.singletonList(uuid)));
    }
}
