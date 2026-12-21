package ir.devwebs.helpgen.spigot.playback;

import ir.devwebs.helpgen.spigot.reward.RewardManager;

import org.bukkit.block.*;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Track the original value once per touched block, including repeated    |
 * | edits.                                                                 |
 * >------------------------------------------------------------------------<
 */
public final class Practice {
    private final Map<Block, BlockState> original = new LinkedHashMap<>();

    /**
     * <------------------------------------------------------------------------>
     * | Replace the saved player loadout with configured training items.       |
     * >------------------------------------------------------------------------<
     */
    public void begin(Player player, List<String> items) {
        player.getInventory().clear();
        for (String item : items) player.getInventory().addItem(RewardManager.parse(item));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Preserve the first state of a block across repeated edits.             |
     * >------------------------------------------------------------------------<
     */
    public void remember(BlockState state) {
        original.putIfAbsent(state.getBlock(), state);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Restore captured blocks without recursively triggering physics.        |
     * >------------------------------------------------------------------------<
     */
    public void reset() {
        for (BlockState state : original.values()) state.update(true, false);
        original.clear();
    }
}
