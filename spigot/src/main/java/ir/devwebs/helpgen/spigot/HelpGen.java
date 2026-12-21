package ir.devwebs.helpgen.spigot;

import ir.devwebs.helpgen.api.HelpGenApi;
import ir.devwebs.helpgen.spigot.analytics.AnalyticsManager;
import ir.devwebs.helpgen.spigot.command.CommandManager;
import ir.devwebs.helpgen.spigot.config.ConfigManager;
import ir.devwebs.helpgen.spigot.editor.EditorManager;
import ir.devwebs.helpgen.spigot.editor.HistoryManager;
import ir.devwebs.helpgen.spigot.editor.RecordingManager;
import ir.devwebs.helpgen.spigot.integration.IntegrationManager;
import ir.devwebs.helpgen.spigot.integration.NetworkManager;
import ir.devwebs.helpgen.spigot.menu.MenuManager;
import ir.devwebs.helpgen.spigot.objective.Interactions;
import ir.devwebs.helpgen.spigot.objective.PartyManager;
import ir.devwebs.helpgen.spigot.platform.TaskScheduler;
import ir.devwebs.helpgen.spigot.playback.PlaybackEvents;
import ir.devwebs.helpgen.spigot.playback.RecoveryManager;
import ir.devwebs.helpgen.spigot.playback.SessionManager;
import ir.devwebs.helpgen.spigot.reward.Mailbox;
import ir.devwebs.helpgen.spigot.storage.StorageManager;
import ir.devwebs.helpgen.spigot.text.Lang;
import ir.devwebs.helpgen.spigot.text.MessageManager;
import ir.devwebs.helpgen.spigot.web.WebEditor;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * <------------------------------------------------------------------------>
 * | Lifecycle and atomic publication of validated settings.                |
 * >------------------------------------------------------------------------<
 */
public final class HelpGen extends JavaPlugin {
    private final Mailbox mail = new Mailbox(this);
    private MessageManager words;
    private SessionManager playback;
    private MenuManager menus;
    private CommandManager commands;
    private final TaskScheduler tasks = new TaskScheduler(this);
    private final StorageManager records = new StorageManager(this);
    private final ConfigManager configs = new ConfigManager(this);
    private HistoryManager history;
    private WebEditor web;
    private EditorManager workshop;
    private Interactions interactions;
    private AnalyticsManager metrics;
    private NetworkManager network;
    private RecoveryManager recovery;
    private PartyManager parties;
    private RecordingManager recording;
    private IntegrationManager hooks;

    /**
     * <------------------------------------------------------------------------>
     * | Read the currently validated snapshot. Use edit() to publish changes.  |
     * >------------------------------------------------------------------------<
     */
    public YamlConfiguration settings() {
        return configs.current();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the mail for this help gen.                                     |
     * >------------------------------------------------------------------------<
     */
    public Mailbox mail() {
        return mail;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the words for this help gen.                                    |
     * >------------------------------------------------------------------------<
     */
    public MessageManager words() {
        return words;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the playback for this help gen.                                 |
     * >------------------------------------------------------------------------<
     */
    public SessionManager playback() {
        return playback;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the menus for this help gen.                                    |
     * >------------------------------------------------------------------------<
     */
    public MenuManager menus() {
        return menus;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the commands for this help gen.                                 |
     * >------------------------------------------------------------------------<
     */
    public CommandManager commands() {
        return commands;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the tasks for this help gen.                                    |
     * >------------------------------------------------------------------------<
     */
    public TaskScheduler tasks() {
        return tasks;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the records for this help gen.                                  |
     * >------------------------------------------------------------------------<
     */
    public StorageManager records() {
        return records;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the configs for this help gen.                                  |
     * >------------------------------------------------------------------------<
     */
    public ConfigManager configs() {
        return configs;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the history for this help gen.                                  |
     * >------------------------------------------------------------------------<
     */
    public HistoryManager history() {
        return history;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the web for this help gen.                                      |
     * >------------------------------------------------------------------------<
     */
    public WebEditor web() {
        return web;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the workshop for this help gen.                                 |
     * >------------------------------------------------------------------------<
     */
    public EditorManager workshop() {
        return workshop;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the interactions for this help gen.                             |
     * >------------------------------------------------------------------------<
     */
    public Interactions interactions() {
        return interactions;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the metrics for this help gen.                                  |
     * >------------------------------------------------------------------------<
     */
    public AnalyticsManager metrics() {
        return metrics;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the network for this help gen.                                  |
     * >------------------------------------------------------------------------<
     */
    public NetworkManager network() {
        return network;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the recovery for this help gen.                                 |
     * >------------------------------------------------------------------------<
     */
    public RecoveryManager recovery() {
        return recovery;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the parties for this help gen.                                  |
     * >------------------------------------------------------------------------<
     */
    public PartyManager parties() {
        return parties;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the recording for this help gen.                                |
     * >------------------------------------------------------------------------<
     */
    public RecordingManager recording() {
        return recording;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the hooks for this help gen.                                    |
     * >------------------------------------------------------------------------<
     */
    public IntegrationManager hooks() {
        return hooks;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Assemble features before registering the external API or accepting     |
     * | commands.                                                              |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void onEnable() {
        try {
            words = new MessageManager();
            playback = new SessionManager(this);
            menus = new MenuManager(this);
            commands = new CommandManager(this);
            history = new HistoryManager(this);
            metrics = new AnalyticsManager(this);
            recovery = new RecoveryManager(this);
            recording = new RecordingManager(this);
            parties = new PartyManager(this);
            workshop = new EditorManager(this);
            interactions = new Interactions(this);
            hooks = new IntegrationManager(this);
            network = new NetworkManager(this);
            web = new WebEditor(this);
            reloadSettings();
            hooks.register();
            network.register();
            getCommand("helpgen").setExecutor(commands);
            getCommand("tutorial").setExecutor(commands);
            for (org.bukkit.event.Listener listener :
                    Arrays.asList(
                            new PlaybackEvents(this),
                            menus,
                            commands,
                            interactions,
                            workshop.toolbox)) {
                Bukkit.getPluginManager().registerEvents(listener, this);
            }
            Bukkit.getServicesManager()
                    .register(HelpGenApi.class, playback, this, ServicePriority.Normal);
            for (Player online : Bukkit.getOnlinePlayers()) recovery.restore(online);
            getLogger()
                    .info(
                            Lang.log(
                                    "ready",
                                    playback.tutorials(),
                                    settings().getString("storage.type")));
        } catch (Exception failure) {
            getLogger().log(Level.SEVERE, Lang.log("failed"), failure);
            Bukkit.getPluginManager().disablePlugin(this);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Stop sessions before closing the persistence queue and unregistering   |
     * | integrations.                                                          |
     * >------------------------------------------------------------------------<
     */
    @Override
    public void onDisable() {
        if (playback != null) playback.stopAll();
        if (menus != null) menus.closeAll();
        Bukkit.getServicesManager().unregisterAll(this);
        if (web != null) web.close();
        if (recording != null) recording.close();
        if (hooks != null) hooks.close();
        if (metrics != null) metrics.close();
        records.close();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Revalidate the file and update the database and web lifecycle.         |
     * >------------------------------------------------------------------------<
     */
    public void reloadSettings() throws Exception {
        configs.reloadSettings();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Delegate mutations to the configuration transaction boundary.          |
     * >------------------------------------------------------------------------<
     */
    public void edit(Consumer<YamlConfiguration> operation) throws Exception {
        configs.edit(operation);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Read the current UUID snapshot, including queued writes.               |
     * >------------------------------------------------------------------------<
     */
    public YamlConfiguration data(UUID id) {
        return records.load(id);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Enqueue a complete player record after applying a detached update.     |
     * >------------------------------------------------------------------------<
     */
    public void save(UUID id, Consumer<YamlConfiguration> update) throws Exception {
        records.update(id, update, null);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Release a disconnected player's cache entry after outstanding writes.  |
     * >------------------------------------------------------------------------<
     */
    public void forget(UUID id) {
        records.forget(id);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve a configurable message with the server's prefix.               |
     * >------------------------------------------------------------------------<
     */
    public void tell(Player p, String key) {
        p.sendMessage(
                Lang.config(settings(), "settings.prefix", "chat.prefix")
                        + Lang.config(settings(), "settings." + key, "gameplay." + key));
    }
}
