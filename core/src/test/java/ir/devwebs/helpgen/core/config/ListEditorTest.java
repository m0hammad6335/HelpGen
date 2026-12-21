package ir.devwebs.helpgen.core.config;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.*;

public class ListEditorTest {
    /**
     * <------------------------------------------------------------------------>
     * | Verify that edits use final one based positions.                       |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void editsUseFinalOneBasedPositions() {
        List<String> original = Arrays.asList("a", "b", "c");
        List<String> result = ListEditor.edit(original, "move", "1 3");
        assertEquals(Arrays.asList("b", "c", "a"), result);
        result = ListEditor.edit(result, "remove", "2");
        result = ListEditor.edit(result, "replace", "1 new value");
        result = ListEditor.edit(result, "insert", "3 two | fields");
        result = ListEditor.edit(result, "append", "four");
        assertEquals(Arrays.asList("new value", "a", "two | fields", "four"), result);
        assertEquals(Arrays.asList("a", "b", "c"), original);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that rejects gaps and invalid targets.                          |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void rejectsGapsAndInvalidTargets() {
        List<String> list = Collections.singletonList("one");
        assertThrows(
                IllegalArgumentException.class, () -> ListEditor.edit(list, "insert", "3 three"));
        assertThrows(IllegalArgumentException.class, () -> ListEditor.edit(list, "move", "1 0"));
        assertThrows(IllegalArgumentException.class, () -> ListEditor.edit(list, "remove", "1 2"));
        assertThrows(IllegalArgumentException.class, () -> ListEditor.edit(list, "replace", "1"));
    }
}
