package ir.devwebs.helpgen.api;

import ir.devwebs.helpgen.api.event.*;
import ir.devwebs.helpgen.api.service.PlaybackService;
import ir.devwebs.helpgen.api.service.TutorialService;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * <------------------------------------------------------------------------>
 * | Service available through Bukkit's ServicesManager. Call on the server |
 * | thread. Tutorial identifiers are stable, lowercase config keys shared  |
 * | by all modes.                                                          |
 * >------------------------------------------------------------------------<
 */
public interface HelpGenApi {
    /**
     * <------------------------------------------------------------------------>
     * | Manage portable definitions and publish validated edits.               |
     * >------------------------------------------------------------------------<
     */
    TutorialService catalog();

    /**
     * <------------------------------------------------------------------------>
     * | Access live controls, objective credit and personal progress.          |
     * >------------------------------------------------------------------------<
     */
    PlaybackService playback();

    /**
     * <------------------------------------------------------------------------>
     * | Subscribe to a milestone. Returning false vetoes a cancellable action. |
     * >------------------------------------------------------------------------<
     */
    AutoCloseable listen(Milestone type, Predicate<TutorialSignal> listener);

    /**
     * <------------------------------------------------------------------------>
     * | Returns an immutable snapshot, including disabled tutorials.           |
     * >------------------------------------------------------------------------<
     */
    Set<String> tutorials();

    /**
     * <------------------------------------------------------------------------>
     * | Starts a tutorial after checking permission, prerequisites and         |
     * | availability.                                                          |
     * >------------------------------------------------------------------------<
     */
    boolean start(UUID player, String tutorial);

    /**
     * <------------------------------------------------------------------------>
     * | Stops playback without awarding completion.                            |
     * >------------------------------------------------------------------------<
     */
    boolean stop(UUID player);

    /**
     * <------------------------------------------------------------------------>
     * | Returns the tutorial currently playing for this player.                |
     * >------------------------------------------------------------------------<
     */
    Optional<String> active(UUID player);

    /**
     * <------------------------------------------------------------------------>
     * | Returns the number of completed runs recorded in the configured store. |
     * >------------------------------------------------------------------------<
     */
    int completions(UUID player, String tutorial);

    /**
     * <------------------------------------------------------------------------>
     * | Called after durable completion and reward processing. Close to        |
     * | unsubscribe.                                                           |
     * >------------------------------------------------------------------------<
     */
    AutoCloseable onComplete(CompletionListener listener);

    /**
     * <------------------------------------------------------------------------>
     * | Register a named action, condition, animation, objective, reward or    |
     * | mode.                                                                  |
     * >------------------------------------------------------------------------<
     */
    AutoCloseable register(String kind, String key, Extension extension);

    /**
     * <------------------------------------------------------------------------>
     * | Return false to decline a condition, or to keep an objective pending.  |
     * >------------------------------------------------------------------------<
     */
    @FunctionalInterface
    interface Extension {
        /**
         * <------------------------------------------------------------------------>
         * | Run the registered handler for a named lesson, stage and player.       |
         * >------------------------------------------------------------------------<
         */
        boolean apply(UUID player, String tutorial, String stage, String argument);
    }

    @FunctionalInterface
    interface CompletionListener {
        /**
         * <------------------------------------------------------------------------>
         * | Notify a subscriber after the player completes a lesson.               |
         * >------------------------------------------------------------------------<
         */
        void completed(UUID player, String tutorial, int runs);
    }
}
