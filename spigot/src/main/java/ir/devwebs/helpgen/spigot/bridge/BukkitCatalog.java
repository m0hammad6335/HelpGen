package ir.devwebs.helpgen.spigot.bridge;

import ir.devwebs.helpgen.api.model.Tutorial;
import ir.devwebs.helpgen.api.service.TutorialService;
import ir.devwebs.helpgen.core.lesson.LessonValidator;
import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.Schema;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Catalog adapter reuses the same validation, backups and atomic commits |
 * | as the GUI.                                                            |
 * >------------------------------------------------------------------------<
 */
public final class BukkitCatalog implements TutorialService {
    private final HelpGen plugin;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize BukkitCatalog with plugin.                                  |
     * >------------------------------------------------------------------------<
     */
    public BukkitCatalog(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve find for bukkit catalog from id.                               |
     * >------------------------------------------------------------------------<
     */
    @Override
    public Optional<Tutorial> find(String id) {
        Schema.identifier(id);
        return Optional.ofNullable(plugin.settings().getConfigurationSection("tutorials." + id))
                .map(TutorialMapper::read);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve validate for bukkit catalog from lesson.                       |
     * >------------------------------------------------------------------------<
     */
    @Override
    public List<String> validate(Tutorial lesson) {
        List<String> errors = new ArrayList<>(LessonValidator.validate(lesson));
        if (!errors.isEmpty()) return errors;
        try {
            YamlConfiguration copy = new YamlConfiguration();
            copy.loadFromString(plugin.settings().saveToString());
            copy.set("tutorials." + lesson.id(), null);
            TutorialMapper.create(copy, lesson);
            Schema.validate(copy);
        } catch (Exception failure) {
            errors.add(failure.getMessage());
        }
        return Collections.unmodifiableList(errors);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Create using lesson in BukkitCatalog.                                  |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void create(Tutorial lesson) throws Exception {
        List<String> errors = validate(lesson);
        Schema.require(errors.isEmpty(), errors.toString());
        plugin.edit(copy -> TutorialMapper.create(copy, lesson));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Patch using id, options in BukkitCatalog.                              |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void patch(String id, Map<String, ?> options) throws Exception {
        Schema.identifier(id);
        plugin.edit(
                copy -> {
                    ConfigurationSection target = copy.getConfigurationSection("tutorials." + id);
                    Schema.require(target != null, "Missing lesson");
                    TutorialMapper.apply(target, options);
                });
    }

    /**
     * <------------------------------------------------------------------------>
     * | Publish using id, published in BukkitCatalog.                          |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void publish(String id, boolean published) throws Exception {
        plugin.workshop()
                .run(
                        org.bukkit.Bukkit.getConsoleSender(),
                        new String[] {published ? "publish" : "draft", id});
    }

    /**
     * <------------------------------------------------------------------------>
     * | Delete using id in BukkitCatalog.                                      |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void delete(String id) throws Exception {
        Schema.require(find(id).isPresent(), "Missing lesson");
        plugin.edit(copy -> copy.set("tutorials." + id, null));
    }
}
