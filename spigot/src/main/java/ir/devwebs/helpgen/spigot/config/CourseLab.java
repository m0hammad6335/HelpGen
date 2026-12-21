package ir.devwebs.helpgen.spigot.config;

import ir.devwebs.helpgen.core.text.AuthorToken;
import ir.devwebs.helpgen.spigot.HelpGen;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

/**
 * <------------------------------------------------------------------------>
 * | Prepare private, repeatable drafts for the three documentation labs.   |
 * | Only explicit author commands edit the drafts during a lesson.         |
 * >------------------------------------------------------------------------<
 */
public final class CourseLab {
    /**
     * <------------------------------------------------------------------------>
     * | Use the static entry point to keep all changes in one config edit.     |
     * >------------------------------------------------------------------------<
     */
    private CourseLab() {}

    /**
     * <------------------------------------------------------------------------>
     * | The same token expands in the task matcher, caption and draft ID.      |
     * >------------------------------------------------------------------------<
     */
    public static String open(HelpGen plugin, Player player, String requested) throws Exception {
        String mode = requested.toLowerCase(Locale.ROOT);
        Schema.require(Defaults.MODES.contains(mode), "Use /hg lab view, spect or npc");
        String id = AuthorToken.expand("lab_" + mode + "_{author}", player.getName());
        UUID owner = player.getUniqueId();
        plugin.edit(root -> prepare(root, mode, id, owner));
        return id;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Preserve existing work. Reject a collision with any published lesson,  |
     * | another author's draft or an unrelated file using the same ID.         |
     * >------------------------------------------------------------------------<
     */
    static void prepare(YamlConfiguration root, String mode, String id, UUID owner) {
        Schema.identifier(id);
        String path = "tutorials." + id;
        ConfigurationSection existing = root.getConfigurationSection(path);
        if (existing != null) {
            Schema.require(
                    owner.toString().equals(existing.getString("lab-owner"))
                            && mode.equals(existing.getString("mode"))
                            && existing.getBoolean("draft")
                            && existing.isConfigurationSection("steps.intro")
                            && existing.isConfigurationSection("steps.finish"),
                    "Lab ID in use. Preserve or rename the existing lesson before retrying: " + id);
            return;
        }

        Defaults.tutorial(root, id, mode, Schema.keys(root, "tutorials").size());
        ConfigurationSection draft = root.getConfigurationSection(path);
        draft.set("lab-owner", owner.toString());
        draft.set("draft", true);
        draft.set("reward.enabled", false);
        draft.set("commands", java.util.Collections.emptyList());
        draft.set("menu.title", "&c&lLab &8• &f" + mode.toUpperCase(Locale.ROOT));
        Defaults.step(draft, "finish");
        draft.set("order", Arrays.asList("intro", "finish"));
        draft.set(
                "steps.finish.texts.1.message", "&aCheckpoint reached &8• &fWell done, {player}!");
    }
}
