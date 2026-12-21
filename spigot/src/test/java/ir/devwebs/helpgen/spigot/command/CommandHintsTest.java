package ir.devwebs.helpgen.spigot.command;

import static org.junit.Assert.*;

import ir.devwebs.helpgen.spigot.config.Defaults;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.*;

import java.util.*;

public class CommandHintsTest {
    private CommandHints hints;

    /**
     * <------------------------------------------------------------------------>
     * | Setup in CommandHintsTest.                                             |
     * >------------------------------------------------------------------------<
     */
    @Before
    public void setup() {
        YamlConfiguration config = new YamlConfiguration();
        Defaults.seed(config);
        config.set("settings.languages", Arrays.asList("en", "fa"));
        hints = new CommandHints(config);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve admin for command hints test from line.                        |
     * >------------------------------------------------------------------------<
     */
    private List<String> admin(String line) {
        return hints.complete(false, true, line.split(" ", -1));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that tracks each pose and terminal sentinel.                    |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void tracksEachPoseAndTerminalSentinel() {
        String loc = "spect loc docs_spect dashboard ";
        for (String name : new String[] {"world", "x", "y", "z", "yaw", "pitch", "enter"}) {
            assertTrue(name, admin(loc).contains("[" + name + "]"));
            loc += "0 ";
        }
        assertTrue(admin("spect frame docs_spect dashboard 1 0s ").contains("[enter]"));
        assertTrue(admin("npc task docs_npc dashboard 1 visit world 0 64 0 ").contains("[radius]"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that separates roles modes and setting types.                   |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void separatesRolesModesAndSettingTypes() {
        assertFalse(hints.complete(false, false, "").contains("lang"));
        assertTrue(admin("lang ").contains("en"));
        assertTrue(admin("view command ").containsAll(Arrays.asList("docs_view", "docs_player")));
        assertTrue(admin("view command docs_view ").contains("[command]"));
        assertTrue(admin("view command docs_view tips ").contains("[enter]"));
        assertTrue(admin("config set help.npc.docs_npc.npc.require-click ").contains("true"));
        assertTrue(admin("npc task docs_npc dashboard 1 open ").contains("CHEST"));
        assertTrue(admin("npc task docs_npc dashboard 1 open CHEST ").contains("@target"));
        assertTrue(hints.complete(true, false, "language", "").contains("fa"));
        assertTrue(hints.complete(true, false, "party", "").contains("invite"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Require typed options through both the short editor and the logical    |
     * | configuration alias.                                                   |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void typedSuggestions() {
        assertTrue(
                admin("npc set docs_npc npc.type ")
                        .containsAll(Arrays.asList("PLAYER", "VILLAGER", "ZOMBIE")));
        assertTrue(admin("config set help.npc.docs_npc.npc.type ZOM").contains("ZOMBIE"));
        assertTrue(admin("view set docs_view view.anchor ").contains("bottom-left"));
        assertTrue(admin("config set presets.view.view.alignment ").contains("RIGHT"));
        assertTrue(admin("view set docs_view steps.dashboard.mode ").contains("inherit"));
        assertTrue(admin("view set docs_view view.shadow true ").contains("[enter]"));
        assertTrue(admin("lab ").contains("spect"));
        assertTrue(hints.complete(true, true, "docs", "").contains("npc"));
    }
}
