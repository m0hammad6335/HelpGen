package ir.devwebs.helpgen.core.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * <------------------------------------------------------------------------>
 * | One-based list edits shared by configuration commands and platform     |
 * | menus.                                                                 |
 * >------------------------------------------------------------------------<
 */
public final class ListEditor {
    public static final List<String> OPERATIONS =
            Collections.unmodifiableList(
                    Arrays.asList("append", "insert", "replace", "remove", "move"));

    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the ListEditor utility class.                 |
     * >------------------------------------------------------------------------<
     */
    private ListEditor() {}

    /**
     * <------------------------------------------------------------------------>
     * | A failed operation never mutates the source list. The destination is   |
     * | the final position.                                                    |
     * >------------------------------------------------------------------------<
     */
    public static List<String> edit(List<String> source, String action, String input) {
        List<String> result = new ArrayList<>(source);
        if (!OPERATIONS.contains(action)) throw new IllegalArgumentException("Unknown list action");
        if (input.trim().isEmpty())
            throw new IllegalArgumentException("Expected a value or a position");
        if (action.equals("append")) {
            result.add(input);
            return result;
        }
        String[] parts = input.trim().split(" +", 2);
        int index = position(parts[0], source.size() + (action.equals("insert") ? 1 : 0));
        if (action.equals("remove")) {
            if (parts.length != 1) throw new IllegalArgumentException("Use remove <index>");
            result.remove(index);
            return result;
        }
        if (parts.length != 2)
            throw new IllegalArgumentException("Expected index and value or destination");
        switch (action) {
            case "insert":
                result.add(index, parts[1]);
                break;
            case "replace":
                result.set(index, parts[1]);
                break;
            case "move":
                int target = position(parts[1], source.size());
                result.add(target, result.remove(index));
                break;
            default:
                throw new IllegalArgumentException("Unknown list action");
        }
        return result;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check a one-based editor position and return the zero-based list       |
     * | offset.                                                                |
     * >------------------------------------------------------------------------<
     */
    private static int position(String input, int size) {
        int position = Integer.parseInt(input);
        if (position < 1 || position > size)
            throw new IllegalArgumentException("Position must be 1.." + size);
        return position - 1;
    }
}
