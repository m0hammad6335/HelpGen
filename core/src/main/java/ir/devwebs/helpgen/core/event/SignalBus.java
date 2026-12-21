package ir.devwebs.helpgen.core.event;

import ir.devwebs.helpgen.api.event.*;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * <------------------------------------------------------------------------>
 * | Server-neutral subscriptions with safe self-removal during dispatch.   |
 * >------------------------------------------------------------------------<
 */
public final class SignalBus {
    private final Map<Milestone, List<Predicate<TutorialSignal>>> listeners =
            new EnumMap<>(Milestone.class);

    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the SignalBus utility class.                  |
     * >------------------------------------------------------------------------<
     */
    public SignalBus() {
        for (Milestone type : Milestone.values()) listeners.put(type, new CopyOnWriteArrayList<>());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return a handle which unregisters this listener when closed.           |
     * >------------------------------------------------------------------------<
     */
    public AutoCloseable listen(Milestone type, Predicate<TutorialSignal> listener) {
        List<Predicate<TutorialSignal>> queue = listeners.get(Objects.requireNonNull(type));
        queue.add(Objects.requireNonNull(listener));
        return () -> queue.remove(listener);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Notify every listener even if another vetoed an action.                |
     * >------------------------------------------------------------------------<
     */
    public boolean dispatch(TutorialSignal signal) {
        boolean allow = true;
        for (Predicate<TutorialSignal> listener : listeners.get(signal.type()))
            allow &= listener.test(signal);
        return signal.type() == Milestone.STOP || allow;
    }
}
