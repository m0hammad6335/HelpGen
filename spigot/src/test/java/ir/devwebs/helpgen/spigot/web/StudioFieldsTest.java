package ir.devwebs.helpgen.spigot.web;

import static org.junit.Assert.*;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Exercise typed inputs without a browser or a Minecraft server.         |
 * >------------------------------------------------------------------------<
 */
public class StudioFieldsTest {
    /**
     * <------------------------------------------------------------------------>
     * | Round trip list text containing pipes and quotes without changing      |
     * | other numeric types.                                                   |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void typedFields() {
        YamlConfiguration root = new YamlConfiguration();
        String base = "tutorials.demo";
        root.set(base + ".view.layers", Arrays.asList("x"));
        root.set(base + ".view.smooth-ticks", 1);
        root.set(base + ".view.anchor", "left");
        root.set(base + ".view.shadow", false);
        String html = new StudioFields(root).render(base, "intro");
        assertTrue(html.contains("bottom-right"));
        assertTrue(html.contains("max=59"));
        Map<String, String> form = new HashMap<>();
        int i = 0;
        for (String[] pair :
                new String[][] {
                    {"layers", "1 0 0 A | B <tag>"}, {"shadow", "true"}, {"smooth-ticks", "3"}
                }) {
            form.put("path" + i, base + ".view." + pair[0]);
            form.put("value" + i + "_0", pair[1]);
            i++;
        }
        assertEquals(3, StudioFields.apply(root, base, form));
        assertTrue(root.isInt(base + ".view.smooth-ticks"));
        assertTrue(root.getBoolean(base + ".view.shadow"));
        assertEquals("1 0 0 A | B <tag>", root.getStringList(base + ".view.layers").get(0));
        assertTrue(new StudioFields(root).render(base, "intro").contains("&lt;tag&gt;"));
        form.clear();
        form.put("path0", base + ".view.layers");
        assertEquals(1, StudioFields.apply(root, base, form));
        assertTrue(root.getStringList(base + ".view.layers").isEmpty());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reject cross-section writes, uneditable fields and non-finite numeric  |
     * | input.                                                                 |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void boundaries() {
        YamlConfiguration root = new YamlConfiguration();
        root.set("storage.password", "private");
        root.set("playback.volume", 1.0);
        Map<String, String> f = new HashMap<>();
        f.put("path0", "storage.password");
        f.put("value0_0", "test");
        assertThrows(IllegalArgumentException.class, () -> StudioFields.apply(root, "storage", f));
        assertFalse(new StudioFields(root).render("storage", "").contains("private"));
        f.put("path0", "playback.volume");
        f.put("value0_0", "NaN");
        assertThrows(IllegalArgumentException.class, () -> StudioFields.apply(root, "storage", f));
        assertThrows(IllegalArgumentException.class, () -> StudioFields.apply(root, "playback", f));
    }
}
