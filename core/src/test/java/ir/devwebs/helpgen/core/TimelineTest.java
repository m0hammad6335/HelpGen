package ir.devwebs.helpgen.core;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TimelineTest {
    /**
     * <------------------------------------------------------------------------>
     * | Verify that duration.                                                  |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void duration() {
        assertEquals(10, Timeline.ticks("0.5s"));
        assertEquals(1, Timeline.ticks("0.001s"));
        assertEquals(0, Timeline.ticks("0s"));
        for (String invalid : Arrays.asList("-1s", "1", "2m", "NaNs", "86401s")) {
            assertThrows(IllegalArgumentException.class, () -> Timeline.ticks(invalid));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that order.                                                     |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void order() {
        List<Integer> values = new ArrayList<>(Arrays.asList(1, 2, 3, 4, 5));
        Timeline.set(values, 3, null);
        assertEquals(Arrays.asList(1, 2, 4, 5), values);
        Timeline.set(values, 1, null);
        Timeline.swap(values, 1, 3);
        assertEquals(Arrays.asList(5, 4, 2), values);
        assertThrows(IllegalArgumentException.class, () -> Timeline.set(values, 5, 6));
        assertThrows(IllegalArgumentException.class, () -> Timeline.set(values, 4, null));
        Timeline.set(values, 4, 6);
        assertEquals(4, values.size());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that camera.                                                    |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void camera() {
        assertEquals(180, Timeline.yaw(170, -170, 0.5), 0.001);
        for (Motion motion : Motion.values()) {
            assertEquals(0, motion.progress(0), 0);
            assertEquals(1, motion.progress(1), 0);
            assertEquals(0, motion.lift(1), 0.0001);
            assertEquals(0, motion.side(1), 0.0001);
            for (int i = 0; i <= 100; i++) {
                double d = motion.progress(i / 100.0);
                assertTrue(d >= 0 && d <= 1);
            }
        }
    }
}
