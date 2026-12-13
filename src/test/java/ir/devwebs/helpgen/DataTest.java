package ir.devwebs.helpgen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

/** Focused regression tests for duration parsing and deterministic camera paths. */
public class DataTest {
    @Test
    public void parsesFractionalSecondsAsTicks() {
        assertEquals(10, Data.ticks("0.5s"));
        assertEquals(40, Data.ticks("2s"));
        assertEquals(2000, Data.ticks("100s"));
        assertEquals(0, Data.ticks("0s"));
    }

    @Test
    public void rejectsDurationsWithoutSecondsSuffix() {
        assertInvalid("2");
        assertInvalid("2ms");
        assertInvalid("-1s");
        assertInvalid("soon");
    }

    @Test
    public void smoothInterpolationReachesTheMidpoint() {
        Location start = new Location(null, 0, 0, 0, 0, 0);
        Location end = new Location(null, 10, 4, -2, 90, 30);
        YamlConfiguration movement = new YamlConfiguration();
        Location result = Data.motion(start, start, end, end, 0.5, "ease_in_out", movement);

        assertEquals(5.0, result.getX(), 0.0001);
        assertEquals(2.0, result.getY(), 0.0001);
        assertEquals(-1.0, result.getZ(), 0.0001);
        assertEquals(45.0, result.getYaw(), 0.0001);
        assertEquals(15.0, result.getPitch(), 0.0001);
    }

    @Test
    public void shortestYawPathCrossesTheWrapBoundaryCorrectly() {
        Location start = new Location(null, 0, 0, 0, 179, 0);
        Location end = new Location(null, 0, 0, 0, -179, 0);
        YamlConfiguration movement = new YamlConfiguration();
        Location result = Data.motion(start, start, end, end, 0.5, "linear", movement);

        assertTrue(Math.abs(result.getYaw()) > 179.9);
    }

    private void assertInvalid(String input) {
        try {
            Data.ticks(input);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Expected invalid duration: " + input);
    }
}
