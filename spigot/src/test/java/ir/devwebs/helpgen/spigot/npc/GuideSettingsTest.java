package ir.devwebs.helpgen.spigot.npc;

import static org.junit.Assert.*;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import java.util.Arrays;

/**
 * <------------------------------------------------------------------------>
 * | Exercise the packet-model click policy without spawning server         |
 * | entities.                                                              |
 * >------------------------------------------------------------------------<
 */
public class GuideSettingsTest {
    /**
     * <------------------------------------------------------------------------>
     * | Verify that detects every ordered stage and ignored draft stages.      |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void detectsEveryOrderedStageAndIgnoredDraftStages() {
        YamlConfiguration lesson = new YamlConfiguration();
        lesson.set("order", Arrays.asList("intro", "end"));
        lesson.set("steps.unused.wait-click", true);
        assertFalse(NpcManager.requiresInteraction(lesson));
        lesson.set("steps.end.npc-click", "true");
        assertTrue(NpcManager.requiresInteraction(lesson));
        lesson.set("steps.end.npc-click", "auto");
        lesson.set("steps.intro.wait-click", true);
        assertTrue(NpcManager.requiresInteraction(lesson));
        lesson.set("steps.intro.wait-click", false);
        lesson.set("npc.require-click", true);
        assertTrue(NpcManager.requiresInteraction(lesson));
    }
}
