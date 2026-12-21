package ir.devwebs.helpgen.spigot.config;

import static org.junit.Assert.*;

import ir.devwebs.helpgen.spigot.editor.ConfigEditor;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

import java.nio.file.*;
import java.util.*;

public class ConfigFilesTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private Path dir;
    private ConfigFiles files;
    private LanguageFiles languages;
    private YamlConfiguration tree;

    /**
     * <------------------------------------------------------------------------>
     * | Install in ConfigFilesTest.                                            |
     * >------------------------------------------------------------------------<
     */
    @Before
    public void install() throws Exception {
        dir = temp.getRoot().toPath();
        files = new ConfigFiles(dir);
        languages = new LanguageFiles(dir);
        tree = new YamlConfiguration();
        tree.loadFromString(ConfigFiles.resource("config.yml"));
        ConfigFiles.seed(tree);
        Defaults.seed(tree);
        Features.upgrade(tree);
        languages.load(tree, "en");
        Schema.validate(tree);
        files.write(tree, null, true);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve read for config files test.                                    |
     * >------------------------------------------------------------------------<
     */
    private YamlConfiguration read() throws Exception {
        YamlConfiguration next = new YamlConfiguration();
        next.load(dir.resolve("config.yml").toFile());
        assertFalse(files.read(next, null));
        languages.load(next, next.getString("settings.language"));
        Features.upgrade(next);
        Schema.validate(next);
        return next;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that copied examples and command changes round trip.            |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void copiedExamplesAndCommandChangesRoundTrip() throws Exception {
        assertEquals(4, Schema.keys(read(), "tutorials").size());
        for (String mode : Defaults.MODES)
            assertFalse(Files.exists(dir.resolve("help/" + mode + "/_example.yml")));
        YamlConfiguration initial = read();
        YamlConfiguration edited = read();
        UUID author = UUID.randomUUID();
        for (String mode : Defaults.MODES)
            CourseLab.prepare(edited, mode, "sample_" + mode, author);
        assertEquals(7, Schema.keys(edited, "tutorials").size());
        assertTrue(edited.getBoolean("tutorials.sample_spect.draft"));
        ConfigEditor.edit(edited, "set", "help.npc.sample_npc.reward.xp", "25", null);
        ConfigEditor.edit(
                edited, "append", "help.view.sample_view.steps.intro.tasks", "open ANVIL", null);
        CourseLab.prepare(edited, "npc", "sample_npc", author);
        assertThrows(
                IllegalArgumentException.class,
                () -> CourseLab.prepare(edited, "npc", "sample_npc", UUID.randomUUID()));
        Schema.validate(edited);
        files.write(edited, initial, false);
        YamlConfiguration after = read();
        assertEquals(25, after.getInt("tutorials.sample_npc.reward.xp"));
        assertEquals(
                Collections.singletonList("open ANVIL"),
                after.getStringList("tutorials.sample_view.steps.intro.tasks"));
        assertThrows(
                IllegalArgumentException.class,
                () -> ConfigEditor.path(after, "help.npc.sample_view.title"));
        assertThrows(
                IllegalArgumentException.class,
                () -> ConfigEditor.edit(after, "set", "settings.language", "de", null));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that custom pack fallback and atomic rejection.                 |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void customPackFallbackAndAtomicRejection() throws Exception {
        Path pack = Files.createDirectories(dir.resolve("language/custom"));
        Files.write(pack.resolve("chat.yml"), Arrays.asList("ok: 'ذخیره شد {0}'"));
        YamlConfiguration changed = read();
        languages.load(changed, "custom");
        Lang.activate(changed);
        assertEquals("ذخیره شد Hello", Lang.raw("chat.ok", "Hello"));
        assertFalse(Lang.raw("chat.error").startsWith("chat."));
        files.write(changed, tree, false);
        YamlConfiguration after = read();
        assertEquals("custom", after.getString("settings.language"));
        ConfigEditor.edit(after, "set", "language.chat.ok", "انجام شد", null);
        files.write(after, changed, false);
        assertEquals("انجام شد", read().getString("language.chat.ok"));
        assertTrue(Files.isRegularFile(dir.resolve("language/en/chat.yml")));
        assertThrows(Exception.class, () -> languages.load(after, "../en"));
        Files.write(pack.resolve("chat.yml"), Arrays.asList("ok: [broken"));
        assertThrows(Exception.class, () -> languages.load(after, "custom"));
        assertEquals("انجام شد", after.getString("language.chat.ok"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that upgrades old split layout without replacing existing       |
     * | files.                                                                 |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void upgradesOldSplitLayoutWithoutReplacingExistingFiles() throws Exception {
        YamlConfiguration root = new YamlConfiguration();
        root.load(dir.resolve("config.yml").toFile());
        root.set("lesson-folder", null);
        root.save(dir.resolve("config.yml").toFile());
        Files.move(dir.resolve("help"), dir.resolve("tutorials"));
        Files.write(
                dir.resolve("defaults/modes.yml"),
                Collections.singletonList(
                        ConfigFiles.serialize(tree.getConfigurationSection("presets"))));
        for (String file :
                Arrays.asList(
                        "defaults/spect",
                        "defaults/view",
                        "defaults/npc",
                        "defaults/stage",
                        "editor/tools",
                        "playback/timing",
                        "players/accessibility")) Files.delete(dir.resolve(file + ".yml"));
        byte[] menu = Files.readAllBytes(dir.resolve("menus/tutorial.yml"));
        assertTrue(files.read(root, null));
        ConfigFiles.seed(root);
        languages.load(root, "en");
        Features.upgrade(root);
        Schema.validate(root);
        files.write(root, null, true);
        assertArrayEquals(menu, Files.readAllBytes(dir.resolve("menus/tutorial.yml")));
        assertTrue(Files.exists(dir.resolve("tutorials/spect/docs_spect.yml")));
        assertEquals(4, Schema.keys(read(), "tutorials").size());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that every bundled language and example parses.                 |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void everyBundledLanguageAndExampleParses() throws Exception {
        assertTrue(languages.available().containsAll(Arrays.asList("en", "fa")));
        languages.load(tree, "fa");
        Lang.activate(tree);
        assertTrue(Lang.raw("chat.reloaded").contains("Tanzimat"));
        YamlConfiguration library = new YamlConfiguration();
        library.loadFromString(ConfigFiles.resource("library.yml"));
        YamlConfiguration course = new YamlConfiguration();
        course.loadFromString(ConfigFiles.resource("help/course.yml"));
        int slot = 18;
        for (String mode : Defaults.MODES) {
            assertEquals(mode.equals("view") ? 2 : 1, library.getStringList(mode).size());
            for (String id : library.getStringList(mode)) {
                YamlConfiguration spec = new YamlConfiguration();
                String schema = ConfigFiles.resource("help/" + mode + "/" + id + ".yml");
                /*
                 * <------------------------------------------------------------------------>
                 * | Substitute a deterministic world without requiring a Minecraft server. |
                 * >------------------------------------------------------------------------<
                 */
                spec.loadFromString(
                        schema.replaceAll(
                                "\\{(spawn|chest|anvil|above|east|west)\\}", "world 12 70 -8"));
                SampleLibrary.expand(tree, id, mode, slot++, spec, null, course);
                assertFalse(tree.getStringList("tutorials." + id + ".order").isEmpty());
            }
        }
        Features.upgrade(tree);
        Schema.validate(tree);
        for (String mode : Defaults.MODES) {
            String key = "tutorials.docs_" + mode + ".";
            assertEquals("helpgen.admin", tree.getString(key + "permission"));
            assertFalse(tree.getBoolean(key + "controls.skip"));
            assertEquals("0s", tree.getString(key + "controls.timeout"));
            List<String> stages = tree.getStringList(key + "order");
            assertEquals("dashboard", stages.get(0));
            assertTrue(stages.contains("guide_click"));
            for (String goal : Defaults.MODES) assertTrue(stages.contains(goal + "_validate"));
            assertTrue(stages.size() >= 59);
            for (String stage : stages) {
                String base = key + "steps." + stage + ".";
                assertTrue(
                        "No learning requirement for " + base,
                        !tree.getStringList(base + "tasks").isEmpty()
                                || "true".equals(tree.getString(base + "npc-click"))
                                || !tree.getString(base + "question", "").isEmpty());
            }
            ir.devwebs.helpgen.core.objective.TaskSequence gate =
                    new ir.devwebs.helpgen.core.objective.TaskSequence(
                            tree.getStringList(key + "steps.dashboard.tasks"));
            assertFalse(gate.observe("exit", "home", null, 1));
            assertTrue(gate.observe("command", "/hg menu", null, 1));
            assertFalse(gate.done());
            assertTrue(gate.observe("menu", "home", null, 1));
            assertFalse(gate.done());
            assertFalse(gate.observe("exit", "catalog", null, 1));
            assertTrue(gate.observe("exit", "home", null, 1));
            assertTrue(gate.done());
        }
        assertEquals("", tree.getString("tutorials.docs_player.permission"));
        files.write(tree, read(), false);
        assertEquals(4, Schema.keys(read(), "tutorials").size());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that preserve config and text formatting.                       |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void preserveConfigAndTextFormatting() throws Exception {
        YamlConfiguration copy = read();
        ConfigEditor.edit(copy, "unset", "workflows.check", "", null);
        Features.upgrade(copy);
        assertFalse(copy.contains("workflows.check"));
        Lang.activate(copy);
        assertTrue(Lang.text("reports.performance", 3, 2, 1, 1, 5).contains("\n"));
        assertTrue(
                Lang.style("Use /hg npc set smith npc.spawn @here")
                        .contains("/hg npc set smith npc.spawn @here"));
        assertEquals(
                "hello\n\nworld",
                ir.devwebs.helpgen.spigot.text.MessageManager.color("hello/n/nworld"));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that reject duplicates and invalid timers.                      |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void rejectDuplicatesAndInvalidTimers() throws Exception {
        Files.write(dir.resolve("help/view/docs_npc.yml"), Arrays.asList("enabled: true"));
        assertThrows(java.io.IOException.class, this::read);
        tree.set("editor.recording-interval", 0);
        assertThrows(IllegalArgumentException.class, () -> Schema.validate(tree));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check that a new docs install does not replace existing lessons or     |
     * | duplicate courses on subsequent loads.                                 |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void upgradeKeepsConflictingIds() throws Exception {
        tree.set("docs-version", null);
        tree.set("tutorials.docs_npc.menu.title", "Mine");
        tree.set("handbook.npc.lesson", "use_npc");
        CourseUpgrade.install(tree, null);
        CourseUpgrade.install(tree, null);
        assertEquals("Mine", tree.getString("tutorials.docs_npc.menu.title"));
        assertEquals("docs_npc_2", tree.getString("handbook.npc.lesson"));
        assertEquals(8, Schema.keys(tree, "tutorials").size());
        Schema.validate(tree);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Keep edits isolated and validate visual settings in existing lessons   |
     * | and presets.                                                           |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void isolatedStyleEdits() throws Exception {
        YamlConfiguration next = new YamlConfiguration();
        ConfigFiles.detached(tree, next);
        assertEquals(tree.options().header(), next.options().header());
        assertEquals(tree.getKeys(true), next.getKeys(true));
        for (String key : tree.getKeys(true))
            if (!tree.isConfigurationSection(key)) assertEquals(key, tree.get(key), next.get(key));
        String path = "tutorials.docs_view.view.";
        next.set(path + "background-color", "#FFEEDD");
        next.set(path + "anchor", "bottom-right");
        Schema.validate(next);
        assertEquals("default", tree.getString(path + "background-color"));
        next.set(path + "block-light", 16);
        assertThrows(IllegalArgumentException.class, () -> Schema.validate(next));
        next.set(path + "block-light", 15);
        next.set("presets.view.view.smooth-ticks", 60);
        assertThrows(IllegalArgumentException.class, () -> Schema.validate(next));
    }
}
