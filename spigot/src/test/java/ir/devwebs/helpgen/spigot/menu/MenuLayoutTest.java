package ir.devwebs.helpgen.spigot.menu;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Check button identities across navigation, permission changes and      |
 * | different page sizes.                                                  |
 * >------------------------------------------------------------------------<
 */
public class MenuLayoutTest {
    /**
     * <------------------------------------------------------------------------>
     * | Administrator actions move visually but keep their lesson IDs.         |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void dashboard() {
        Set<Integer> ids = new HashSet<>(Arrays.asList(0, 4, 8, 10, 12, 14, 16, 20, 22, 24, 26));
        MenuLayout layout = new MenuLayout("home", 45, ids, true);
        assertEquals(4, layout.logical(12));
        assertEquals(16, layout.logical(14));
        assertEquals(26, layout.logical(34));
        assertEquals(12, layout.logical(22));
        assertEquals(-1, layout.logical(4));
        assertEquals(-1, layout.logical(45));
        assertEquals(-1, layout.logical(-999));
        ids.remove(8);
        layout = new MenuLayout("home", 45, ids, true);
        assertEquals(4, layout.logical(13));
        assertEquals(-1, layout.logical(16));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check each page size for missing icons, duplicates and accidental      |
     * | navigation moves.                                                      |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void grids() {
        for (int count = 0; count <= 45; count++) {
            Set<Integer> ids = new HashSet<>(Arrays.asList(45, 49, 53));
            for (int i = 0; i < count; i++) ids.add(i);
            MenuLayout layout = new MenuLayout("editor", 54, ids, true);
            for (int i = 0; i < 54; i++) {
                int id = layout.logical(i);
                if (id >= 0) assertTrue(ids.remove(id));
                if (i >= 45 && id >= 0) assertEquals(i, id);
            }
            assertTrue(ids.isEmpty());
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Custom slots, reward items, page two IDs and opt-out layouts retain    |
     * | the correct actions.                                                   |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void customSlots() {
        Set<Integer> ids = new HashSet<>(Arrays.asList(21, 24, 25));
        for (String screen : Arrays.asList("catalog", "rewards", "timeline", "handbook"))
            assertEquals(21, new MenuLayout(screen, 27, ids, true).logical(21));
        assertEquals(21, new MenuLayout("help", 54, ids, false).logical(21));
        assertEquals(21, new MenuLayout("help", 54, ids, true).logical(20));
        assertTrue(MenuLayout.accent(0, 45));
        assertFalse(MenuLayout.accent(22, 45));
    }
}
