package ir.devwebs.helpgen.core;

import static org.junit.Assert.*;

import ir.devwebs.helpgen.core.view.ViewAnchor;

import org.junit.Test;

/**
 * <------------------------------------------------------------------------>
 * | Exercise the player-local basis without a server or a graphics         |
 * | context.                                                               |
 * >------------------------------------------------------------------------<
 */
public class ViewAnchorTest {
    /**
     * <------------------------------------------------------------------------>
     * | The player faces positive Z at zero yaw. Left is positive X.           |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void mirroredCorners() {
        ViewAnchor left = ViewAnchor.offset("bottom-left", 0, 0, 2, 0, 0, .65, .38);
        ViewAnchor right = ViewAnchor.offset("top-right", 0, 0, 2, 0, 0, .65, .38);
        assertEquals(1.3, left.x, 1e-8);
        assertEquals(-.76, left.y, 1e-8);
        assertEquals(left.x, -right.x, 1e-8);
        assertEquals(left.y, -right.y, 1e-8);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Looking vertically must preserve the offset and avoid a zero vector.   |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void straightUp() {
        ViewAnchor a = ViewAnchor.offset("top", 90, -90, 2, 0, 0, .65, .5);
        assertEquals(1, a.x, 1e-8);
        assertEquals(2, a.y, 1e-8);
        assertEquals(0, a.z, 1e-8);
    }
}
