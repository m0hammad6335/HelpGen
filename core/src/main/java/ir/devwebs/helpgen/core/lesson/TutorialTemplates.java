package ir.devwebs.helpgen.core.lesson;

import ir.devwebs.helpgen.api.model.*;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Ten editable starter lessons. Replace server-dependent destinations    |
 * | before publishing.                                                     |
 * >------------------------------------------------------------------------<
 */
public final class TutorialTemplates {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the TutorialTemplates utility class.          |
     * >------------------------------------------------------------------------<
     */
    private TutorialTemplates() {}

    private static final Map<String, String[]> PRESETS = new LinkedHashMap<>();

    static {
        PRESETS.put("survival", new String[] {"Break an oak log", "break OAK_LOG"});
        PRESETS.put("skyblock", new String[] {"Visit your island with /is", "command is"});
        PRESETS.put("skymine", new String[] {"Mine five stone blocks", "break STONE"});
        PRESETS.put("prison", new String[] {"Collect coal in the mine", "inventory COAL"});
        PRESETS.put("factions", new String[] {"Open your faction menu with /f", "command f"});
        PRESETS.put("bedwars", new String[] {"Protect the bed with wool", "place WHITE_WOOL"});
        PRESETS.put("rpg", new String[] {"Defeat a zombie", "kill ZOMBIE"});
        PRESETS.put("lobby", new String[] {"Open the selector with /server", "command server"});
        PRESETS.put("oneblock", new String[] {"Break your first dirt block", "break DIRT"});
        PRESETS.put("smp", new String[] {"Craft a crafting table", "craft CRAFTING_TABLE"});
    }

    /**
     * <------------------------------------------------------------------------>
     * | Expose preset names without permitting registry mutation.              |
     * >------------------------------------------------------------------------<
     */
    public static Set<String> names() {
        return Collections.unmodifiableSet(PRESETS.keySet());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Build the same three-stage draft for editors and API consumers.        |
     * >------------------------------------------------------------------------<
     */
    public static Tutorial create(String type, String id) {
        String[] preset = PRESETS.get(type);
        if (preset == null) throw new IllegalArgumentException("Expected one of " + names());
        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("draft", true);
        settings.put("category", type);
        Stage intro =
                Stage.builder("intro")
                        .mode(Mode.SPECT)
                        .caption("&6Welcome to " + type + ", {player}!", "2s")
                        .build();
        Stage guide = Stage.builder("guide").mode(Mode.NPC).caption(preset[0], "5s").build();
        Stage practice =
                Stage.builder("practice")
                        .caption(preset[0], "5s")
                        .objective(preset[1], "skymine".equals(type) ? 5 : 1)
                        .build();
        return new Tutorial(id, Mode.VIEW, Arrays.asList(intro, guide, practice), settings);
    }
}
