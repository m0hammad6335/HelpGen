package ir.devwebs.helpgen.spigot.integration;

import ch.njol.skript.Skript;
import ch.njol.skript.lang.*;
import ch.njol.skript.lang.util.SimpleEvent;
import ch.njol.util.Kleenean;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.event.TutorialCompleteEvent;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;

/**
 * <------------------------------------------------------------------------>
 * | Skript effect and event registration kept outside the normal plugin    |
 * | class path.                                                            |
 * >------------------------------------------------------------------------<
 */
public final class ScriptBridge extends Effect {
    private Expression<String> lesson;
    private Expression<Player> players;

    /**
     * <------------------------------------------------------------------------>
     * | Register the lesson-start effect and completion event with Skript.     |
     * >------------------------------------------------------------------------<
     */
    public static void register() {
        Skript.registerEffect(
                ScriptBridge.class, "start [helpgen] tutorial %string% for %players%");
        Skript.registerEvent(
                "HelpGen complete",
                SimpleEvent.class,
                TutorialCompleteEvent.class,
                "[helpgen] tutorial complete");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Bind the registered script effect to its expressions.                  |
     * >------------------------------------------------------------------------<
     */
    @Override
    @SuppressWarnings("unchecked")
    public boolean init(
            Expression<?>[] args, int pattern, Kleenean delayed, SkriptParser.ParseResult result) {
        lesson = (Expression<String>) args[0];
        players = (Expression<Player>) args[1];
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve script arguments at event time.                                |
     * >------------------------------------------------------------------------<
     */
    @Override
    protected void execute(Event event) {
        String key = lesson.getSingle(event);
        for (Player player : players.getArray(event)) {
            HelpGen plugin = HelpGen.getPlugin(HelpGen.class);
            plugin.tasks()
                    .later(player, () -> plugin.playback().start(player.getUniqueId(), key), 1);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve to string for script bridge from event, debug.                 |
     * >------------------------------------------------------------------------<
     */
    @Override
    public String toString(Event event, boolean debug) {
        return "start HelpGen tutorial";
    }
}
