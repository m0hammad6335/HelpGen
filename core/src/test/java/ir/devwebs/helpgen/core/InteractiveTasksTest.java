package ir.devwebs.helpgen.core;

import static org.junit.Assert.*;

import ir.devwebs.helpgen.api.model.Pose;
import ir.devwebs.helpgen.api.model.TaskStatus;
import ir.devwebs.helpgen.core.objective.ObjectiveRule;
import ir.devwebs.helpgen.core.objective.TaskRule;
import ir.devwebs.helpgen.core.objective.TaskSequence;
import ir.devwebs.helpgen.core.text.AuthorToken;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/**
 * <------------------------------------------------------------------------>
 * | Reproduce the course's command, navigation and inventory exercises in  |
 * | the portable runtime.                                                  |
 * >------------------------------------------------------------------------<
 */
public class InteractiveTasksTest {

    /**
     * <------------------------------------------------------------------------>
     * | A translated window title or a click on the wrong screen cannot        |
     * | advance the lesson.                                                    |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void menuExerciseNeedsEveryEventInOrder() {
        TaskSequence tasks =
                new TaskSequence(
                        Arrays.asList(
                                "command /hg menu",
                                "menu home",
                                "exit home",
                                "command /hg menu",
                                "menu home",
                                "button home 16",
                                "menu editor",
                                "exit editor"));
        assertFalse(tasks.observe("menu", "home", null, 1));
        assertTrue(tasks.observe("command", "/HG menu", null, 1));
        assertFalse(tasks.observe("open", "CHEST", null, 1));
        assertTrue(tasks.observe("menu", "home", null, 1));
        assertFalse(tasks.observe("exit", "editor", null, 1));
        assertFalse(tasks.observe("close", "CHEST", null, 1));
        assertTrue(tasks.observe("exit", "home", null, 1));
        assertTrue(tasks.observe("command", "/hg menu", null, 1));
        assertTrue(tasks.observe("menu", "home", null, 1));
        assertFalse(tasks.observe("button", "editor 16", null, 1));
        assertFalse(tasks.observe("button", "home 15", null, 1));
        assertTrue(tasks.observe("button", "home 16", null, 1));
        assertTrue(tasks.observe("menu", "editor", null, 1));
        assertFalse(tasks.observe("exit", "home", null, 1));
        assertFalse(tasks.done());
        assertTrue(tasks.observe("exit", "editor", null, 1));
        assertTrue(tasks.done());
        assertFalse(tasks.status().isPresent());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Opening a chest does not fulfill its separate exit requirement or a    |
     * | different location.                                                    |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void openAndCloseRequireTheRightBlockAndWorld() {
        Pose right = new Pose("old town", -1.7, 64, 5.6, 0, 0);
        Pose wrongBlock = new Pose("old town", -1, 64, 5, 0, 0);
        Pose wrongWorld = new Pose("elsewhere", -2, 64, 5, 0, 0);
        TaskSequence tasks =
                new TaskSequence(
                        Arrays.asList(
                                "open CHEST @ old town -2 64 5", "close CHEST @ old town -2 64 5",
                                "open ANVIL", "close ANVIL"));
        assertFalse(tasks.observe("close", "CHEST", right, 1));
        assertTrue(tasks.observe("open", "CHEST", right, 1));
        assertFalse(tasks.observe("close", "CHEST", wrongBlock, 1));
        assertFalse(tasks.observe("close", "CHEST", wrongWorld, 1));
        assertFalse(tasks.observe("close", "CHEST", null, 1));
        assertFalse(tasks.observe("close", "ANVIL", right, 1));
        assertTrue(tasks.observe("close", "CHEST", right, 1));
        assertTrue(tasks.observe("open", "ANVIL", null, 1));
        assertFalse(tasks.done());
        assertTrue(tasks.observe("close", "ANVIL", null, 1));
        assertTrue(tasks.done());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Only the successful administrative event counts, with the original     |
     * | argument case.                                                         |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void typedAndAppliedAreDifferentSignals() {
        String line = AuthorToken.expand("applied /hg validate lab_{author}", "M0haMMad1");
        TaskSequence tasks = new TaskSequence(Collections.singletonList(line));
        assertFalse(tasks.observe("command", "/hg validate lab_m0hammad1", null, 1));
        assertFalse(tasks.observe("applied", "hg validate lab_M0hammad1", null, 1));
        assertFalse(tasks.observe("applied", "hg validate lab_m0hammad1 extra", null, 1));
        assertTrue(tasks.observe("applied", "HG  validate lab_m0hammad1", null, 1));
        assertEquals("lab_a_b_c", AuthorToken.expand("lab_{author}", "A/B C"));
        assertTrue(new ObjectiveRule(line, 1).accepts("applied", "HG validate lab_m0hammad1"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | A snapshot captured before a checkpoint remains immutable as the live  |
     * | cursor advances.                                                       |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void portableStatusSurvivesCheckpointRestore() {
        TaskSequence tasks =
                new TaskSequence(
                        Arrays.asList(
                                "2* close CHEST @ world 3 64 5 => Close both times",
                                "visit world 0 64 0 2.5"));
        Pose chest = new Pose("world", 3, 64, 5, 0, 0);
        TaskStatus first = tasks.status().get();
        assertEquals("world", first.location().get().world());
        assertEquals(2, first.remaining());
        assertEquals(1, first.position());
        assertEquals(2, first.total());
        assertEquals("Close both times", first.hint());
        assertTrue(tasks.observe("close", "CHEST", chest, 1));
        assertEquals(2, first.remaining());
        TaskSequence resumed = new TaskSequence(tasks.script());
        resumed.restore(tasks.script(), tasks.index(), tasks.count());
        assertEquals(1, resumed.status().get().remaining());
        assertTrue(resumed.observe("close", "CHEST", chest, 1));
        assertEquals(2.5, resumed.status().get().radius(), 0);
        assertEquals("visit", resumed.status().get().kind());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reject keys with missing slots or positions that cannot appear in a    |
     * | six-row inventory.                                                     |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void invalidScreenAndSlotDefinitionsAreRejected() {
        for (String invalid :
                Arrays.asList(
                        "menu two words",
                        "button home",
                        "button home -1",
                        "button home 54",
                        "button home 1 right",
                        "exit home 0",
                        "applied /",
                        "close CHEST @ world 3.5 64 5"))
            assertThrows(IllegalArgumentException.class, () -> new TaskRule(invalid));
        assertTrue(new TaskRule("button HOMe 0").matches("button", "home 0", null));
        assertTrue(new TaskRule("button editor 53").matches("button", "editor 53", null));
    }
}
