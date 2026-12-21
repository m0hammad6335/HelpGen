package ir.devwebs.helpgen.api.platform;

import ir.devwebs.helpgen.api.model.*;

/**
 * <------------------------------------------------------------------------>
 * | Side effects for a single viewer. All callbacks run on the caller's    |
 * | thread.                                                                |
 * >------------------------------------------------------------------------<
 */
public interface PlaybackPort {
    /**
     * <------------------------------------------------------------------------>
     * | Prepare the renderer and reset stage-specific triggers.                |
     * >------------------------------------------------------------------------<
     */
    void enter(Stage stage, Mode mode) throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Return true if travel or waiting for the viewer consumed this logical  |
     * | tick.                                                                  |
     * >------------------------------------------------------------------------<
     */
    boolean travel() throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Draw a localized caption. Repeat calls allow live placeholders and     |
     * | animation.                                                             |
     * >------------------------------------------------------------------------<
     */
    void render(Caption line, boolean first, int elapsed, int duration) throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Check external prerequisites and the current objective.                |
     * >------------------------------------------------------------------------<
     */
    boolean ready() throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Keep the current caption visible until the owner confirms the active   |
     * | guide.                                                                 |
     * >------------------------------------------------------------------------<
     */
    default boolean captionConfirmed() {
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use real-time ticks for motion samples whose original cadence must be  |
     * | preserved.                                                             |
     * >------------------------------------------------------------------------<
     */
    default boolean recordedMotion() {
        return false;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Commit stage effects before branching. Return the one-based choice, or |
     * | zero.                                                                  |
     * >------------------------------------------------------------------------<
     */
    int leave() throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Update world indicators, if supported.                                 |
     * >------------------------------------------------------------------------<
     */
    default void pulse(int age) throws Exception {}

    /**
     * <------------------------------------------------------------------------>
     * | Persist the current cursor and platform-specific state.                |
     * >------------------------------------------------------------------------<
     */
    default void save() throws Exception {}
}
