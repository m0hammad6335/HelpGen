package ir.devwebs.helpgen.spigot.menu;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Separate visible positions from the IDs used by lesson tasks and       |
 * | custom button labels.                                                  |
 * >------------------------------------------------------------------------<
 */
final class MenuLayout {
    private final int[] ids;

    /**
     * <------------------------------------------------------------------------>
     * | Arrange only automatic grids. Leave explicit catalog, reward and       |
     * | timeline slots untouched.                                              |
     * >------------------------------------------------------------------------<
     */
    MenuLayout(String key, int size, Set<Integer> slots, boolean centered) {
        ids = new int[size];
        Arrays.fill(ids, -1);
        for (int id : slots) ids[id] = id;
        if (!centered) return;
        if (key.equals("home") && size == 45) {
            Arrays.fill(ids, -1);
            group(slots, 1, 0, 4, 16, 8);
            group(slots, 2, 10, 12, 14);
            group(slots, 3, 20, 22, 24, 26);
            return;
        }
        if (size != 54
                || !Arrays.asList(
                                "list",
                                "editor",
                                "search",
                                "languages",
                                "modes",
                                "workflows",
                                "categories",
                                "progress",
                                "help",
                                "studio",
                                "quiz")
                        .contains(key)) return;
        List<Integer> content = new ArrayList<>();
        for (int id : slots) if (id < 45) content.add(id);
        int count = content.size();
        if (count == 0 || count > 35) return;
        Collections.sort(content);
        Arrays.fill(ids, 0, 45, -1);
        int rows = (count + 6) / 7;
        int offset = 0;
        for (int row = 0; row < rows; row++) {
            int length = count / rows + (row < count % rows ? 1 : 0);
            place((5 - rows) / 2 + row, content.subList(offset, offset + length));
            offset += length;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Collapse missing operator actions before centering each dashboard row. |
     * >------------------------------------------------------------------------<
     */
    private void group(Set<Integer> slots, int row, int... group) {
        List<Integer> visible = new ArrayList<>();
        for (int id : group) if (slots.contains(id)) visible.add(id);
        place(row, visible);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Balance odd rows on the central column and leave a gap between pairs.  |
     * >------------------------------------------------------------------------<
     */
    private void place(int row, List<Integer> entries) {
        int count = entries.size();
        for (int i = 0; i < count; i++) {
            int col = count <= 4 ? 5 - count + i * 2 : (9 - count) / 2 + i;
            if (count == 6 && i >= 3) col++;
            ids[row * 9 + col] = entries.get(i);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Only buttons have IDs. Background panes can never fire a hidden        |
     * | action.                                                                |
     * >------------------------------------------------------------------------<
     */
    int logical(int visible) {
        return visible < 0 || visible >= ids.length ? -1 : ids[visible];
    }

    /**
     * <------------------------------------------------------------------------>
     * | A thin accent at either end of the frame keeps the center clear.       |
     * >------------------------------------------------------------------------<
     */
    static boolean accent(int slot, int size) {
        int column = slot % 9;
        if (size == 9) return column == 0 || column == 8;
        boolean edge = slot < 9 || slot >= size - 9;
        return edge && (column <= 1 || column >= 7 || column == 4);
    }
}
