package ir.devwebs.helpgen.api.event;

import ir.devwebs.helpgen.api.model.PlaybackState;

import java.util.UUID;

/**
 * <------------------------------------------------------------------------>
 * | Immutable event data. STOP is observational because restoration must   |
 * | always finish.                                                         |
 * >------------------------------------------------------------------------<
 */
public final class TutorialSignal {
    private final Milestone type;
    private final UUID player;
    private final PlaybackState state;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize TutorialSignal with type, player, state.                    |
     * >------------------------------------------------------------------------<
     */
    public TutorialSignal(Milestone type, UUID player, PlaybackState state) {
        this.type = type;
        this.player = player;
        this.state = state;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the type for this tutorial signal.                              |
     * >------------------------------------------------------------------------<
     */
    public Milestone type() {
        return type;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the player for this tutorial signal.                            |
     * >------------------------------------------------------------------------<
     */
    public UUID player() {
        return player;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the state for this tutorial signal.                             |
     * >------------------------------------------------------------------------<
     */
    public PlaybackState state() {
        return state;
    }
}
