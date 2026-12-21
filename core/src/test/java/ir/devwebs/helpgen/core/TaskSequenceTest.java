package ir.devwebs.helpgen.core;

import static org.junit.Assert.*;

import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.core.objective.*;

import org.junit.Test;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Regression tests for ordered tasks and physical targets independent of |
 * | the platform.                                                          |
 * >------------------------------------------------------------------------<
 */
public class TaskSequenceTest {
    private final Pose here = new Pose("old town", -1.2, 65, 20.5, 0, 0);
    private final Pose elsewhere = new Pose("world", -1.2, 65, 20.5, 0, 0);

    /**
     * <------------------------------------------------------------------------>
     * | Verify that no early credit or wrong container.                        |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void noEarlyCreditOrWrongContainer() {
        TaskSequence seq =
                new TaskSequence(
                        Arrays.asList(
                                "command /warp Shop",
                                "visit old town -2 65 20 1",
                                "open CHEST @ old town -2 65 20",
                                "open ANVIL @ old town -2 65 20"));
        assertFalse(seq.observe("open", "CHEST", here, 1));
        assertFalse(seq.observe("command", "/warp shop", null, 1));
        assertFalse(seq.observe("command", "/warp Shop test", null, 1));
        assertTrue(seq.observe("command", "/WARP  Shop", null, 1));
        assertFalse(seq.observe("visit", "", elsewhere, 1));
        assertTrue(seq.observe("visit", "", here, 1));
        assertFalse(seq.observe("open", "CHEST", null, 1));
        assertFalse(seq.observe("open", "ANVIL", here, 1));
        assertFalse(seq.observe("open", "CHEST", elsewhere, 1));
        assertFalse(seq.observe("open", "CHEST", new Pose("old town", -1, 65, 20, 0, 0), 1));
        assertTrue(seq.observe("open", "CHEST", here, 1));
        assertTrue(seq.observe("open", "ANVIL", here, 1));
        assertTrue(seq.done());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that resume does not reuse changed scripts.                     |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void resumeDoesNotReuseChangedScripts() {
        TaskSequence seq =
                new TaskSequence(
                        Arrays.asList(
                                "signal ready", "3* break STONE => Mine stone", "break STONE"));
        seq.observe("signal", "ready", null, 1);
        seq.observe("break", "STONE", null, 1);
        TaskSequence resumed = new TaskSequence(seq.script());
        resumed.restore(seq.script(), seq.index(), seq.count());
        assertEquals(1, resumed.index());
        assertEquals(1, resumed.count());
        assertEquals("Mine stone", resumed.current().hint());
        resumed.observe("break", "STONE", null, Integer.MAX_VALUE);
        assertFalse(resumed.done());
        resumed.restore(Collections.emptyList(), 1, 1);
        assertEquals(0, resumed.index());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that reject malformed targets.                                  |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void rejectMalformedTargets() {
        for (String invalid :
                Arrays.asList(
                        "open CHEST @ world 1 2",
                        "open CHEST @ world 1 2.1 3",
                        "visit world 0 0 0 NaN",
                        "0* click STONE",
                        "unknown test",
                        "command /"))
            assertThrows(IllegalArgumentException.class, () -> new TaskRule(invalid));
    }
}
