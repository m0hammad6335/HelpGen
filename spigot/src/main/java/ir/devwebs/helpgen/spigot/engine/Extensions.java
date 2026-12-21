package ir.devwebs.helpgen.spigot.engine;

import ir.devwebs.helpgen.api.HelpGenApi;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.playback.Session;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <------------------------------------------------------------------------>
 * | Extension keys are namespaced by purpose so mods can reuse a common    |
 * | identifier.                                                            |
 * >------------------------------------------------------------------------<
 */
public final class Extensions {
    private final Map<String, HelpGenApi.Extension> handlers = new ConcurrentHashMap<>();

    /**
     * <------------------------------------------------------------------------>
     * | Reject duplicate registrations and return an identity-safe removal     |
     * | handle.                                                                |
     * >------------------------------------------------------------------------<
     */
    public AutoCloseable register(String kind, String key, HelpGenApi.Extension handler) {
        String name = kind + ":" + key;
        Schema.require(handlers.putIfAbsent(name, handler) == null, "Duplicate extension " + name);
        return () -> handlers.remove(name, handler);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Dispatch to a named provider and pass through the remaining argument   |
     * | string.                                                                |
     * >------------------------------------------------------------------------<
     */
    public boolean run(Session session, String kind, String input) {
        String[] parts = input.split(" ", 2);
        HelpGenApi.Extension handler = handlers.get(kind + ":" + parts[0]);
        Schema.require(handler != null, "Missing " + kind + ": " + parts[0]);
        return handler.apply(
                session.player.getUniqueId(),
                session.id,
                session.stageId(),
                parts.length > 1 ? parts[1] : "");
    }
}
