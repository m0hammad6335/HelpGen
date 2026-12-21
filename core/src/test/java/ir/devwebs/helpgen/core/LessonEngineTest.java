package ir.devwebs.helpgen.core;

import static org.junit.Assert.*;

import ir.devwebs.helpgen.api.event.*;
import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.core.camera.Poses;
import ir.devwebs.helpgen.core.event.SignalBus;
import ir.devwebs.helpgen.core.lesson.*;
import ir.devwebs.helpgen.core.objective.ObjectiveRule;
import ir.devwebs.helpgen.core.playback.PlaybackClock;
import ir.devwebs.helpgen.core.reward.RewardPolicy;

import org.junit.Test;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Exercise the public model and core in a JVM with no server or mock     |
 * | Bukkit.                                                                |
 * >------------------------------------------------------------------------<
 */
public class LessonEngineTest {
    /**
     * <------------------------------------------------------------------------>
     * | Verify that definition survives mutable inputs.                        |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void definitionSurvivesMutableInputs() {
        Map<String, String> words = new HashMap<>();
        words.put("fa", "سلام");
        Caption line = new Caption("Welcome", "1.5s", words);
        words.clear();
        Stage intro = Stage.builder("intro").caption(line).mode(Mode.SPECT).next("task").build();
        Stage task = Stage.builder("task").objective("break STONE", 3).build();
        Tutorial t = new Tutorial("lesson", Mode.VIEW, Arrays.asList(intro, task));
        assertEquals("سلام", line.localize("fa_IR"));
        assertEquals("Welcome", line.localize("en-US"));
        assertTrue(LessonValidator.validate(t).isEmpty());
        assertEquals(Mode.SPECT, t.stage("intro").get().mode().get());
        assertThrows(UnsupportedOperationException.class, () -> t.stages().clear());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that collects invalid branches and timing.                      |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void collectsInvalidBranchesAndTiming() {
        Stage broken = Stage.builder("intro").caption("Bad", "0s").branch("absent").build();
        Tutorial t = new Tutorial("bad name", Mode.VIEW, Arrays.asList(broken, broken));
        assertTrue(LessonValidator.validate(t).size() >= 4);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that resolve paths and terminal edges.                          |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void resolvePathsAndTerminalEdges() {
        LessonGraph graph = new LessonGraph(Arrays.asList("intro", "a", "b"));
        assertEquals("a", graph.next("intro", "", Collections.emptyList(), 0).get());
        assertEquals("b", graph.next("intro", "a", Arrays.asList("a", "b"), 2).get());
        assertFalse(graph.next("b", "", Collections.emptyList(), 0).isPresent());
        assertFalse(graph.next("intro", "end", Collections.emptyList(), 0).isPresent());
        assertEquals(Arrays.asList("b", "a", "intro"), graph.swapped(1, 3));
        assertEquals(66, graph.percent("b", 0));
        assertEquals(0, graph.percent(null, 0));
        assertEquals(100, graph.percent(null, 1));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that interpolation handles world names and cuts.                |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void interpolationHandlesWorldNamesAndCuts() {
        Pose a = Poses.decode("map one 0 64 0 170 0").get();
        Pose b = Poses.decode("map one 8 64 0 -170 10").get();
        Pose mid = Poses.interpolate(a, b, .5, Motion.ARC_UP, 4);
        assertEquals(68, mid.y(), .001);
        assertEquals(180, mid.yaw(), .001);
        assertEquals("map one", mid.world());
        assertEquals(8, b.relativeTo(a, a).x(), 0);
        Pose other = new Pose("next", 1, 2, 3, 4, 5);
        assertSame(other, Poses.interpolate(a, other, .1, Motion.LINEAR, 0));
        assertFalse(Poses.decode("here").isPresent());
        assertThrows(IllegalArgumentException.class, () -> Poses.decode("world NaN 0 0 0 0"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that fractional clock is stable.                                |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void fractionalClockIsStable() {
        PlaybackClock clock = new PlaybackClock(.3);
        int frames = 0;
        for (int i = 0; i < 1000; i++) frames += clock.advance(false);
        assertEquals(300, frames);
        assertEquals(0, clock.advance(true));
        clock.setSpeed(4);
        assertEquals(4, clock.advance(false));
        assertThrows(IllegalArgumentException.class, () -> clock.setSpeed(Double.NaN));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that rewards do not repeat early.                               |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void rewardsDoNotRepeatEarly() {
        assertFalse(RewardPolicy.available("daily", true, true, 10, 86400009L));
        assertTrue(RewardPolicy.available("daily", true, true, 10, 86400010L));
        assertFalse(RewardPolicy.available("once", true, true, 10, Long.MAX_VALUE));
        assertTrue(RewardPolicy.available("weekly", true, false, 0, 1));
        List<Integer> items = Arrays.asList(1, 2, 3, 4);
        List<Integer> draw = RewardPolicy.select(items, 3, 2, new Random(11));
        assertEquals(2, new HashSet<>(draw).size());
        assertEquals(4, items.size());
        assertFalse(RewardPolicy.roll(0, new Random(1)));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that objectives match and saturate.                             |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void objectivesMatchAndSaturate() {
        ObjectiveRule rule = new ObjectiveRule("break STONE", 5);
        assertTrue(rule.accepts("break", "stone"));
        assertFalse(rule.accepts("place", "stone"));
        assertEquals(5, rule.credit(3, Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> new ObjectiveRule("unknown", 1));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that cancellation and unsubscribe.                              |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void cancellationAndUnsubscribe() throws Exception {
        SignalBus bus = new SignalBus();
        AutoCloseable handle = bus.listen(Milestone.START, event -> false);
        TutorialSignal start =
                new TutorialSignal(
                        Milestone.START,
                        UUID.randomUUID(),
                        new PlaybackState("tour", "intro", Mode.NPC, 0, 0, 1, false, false));
        assertFalse(bus.dispatch(start));
        handle.close();
        assertTrue(bus.dispatch(start));
        bus.listen(Milestone.STOP, event -> false);
        assertTrue(bus.dispatch(new TutorialSignal(Milestone.STOP, start.player(), start.state())));
    }
}
