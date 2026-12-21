package ir.devwebs.helpgen.spigot.web;

import com.sun.net.httpserver.*;

import ir.devwebs.helpgen.spigot.HelpGen;
import ir.devwebs.helpgen.spigot.config.ConfigFiles;
import ir.devwebs.helpgen.spigot.config.Defaults;
import ir.devwebs.helpgen.spigot.config.Schema;
import ir.devwebs.helpgen.spigot.text.Lang;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/**
 * <------------------------------------------------------------------------>
 * | Opt-in loopback editor. The ephemeral key is disclosed only to         |
 * | administrators.                                                        |
 * >------------------------------------------------------------------------<
 */
public final class WebEditor {
    private final HelpGen plugin;
    private final String key = UUID.randomUUID().toString();
    private HttpServer server;
    private int port;
    private volatile String problem = "";

    /**
     * <------------------------------------------------------------------------>
     * | Initialize WebEditor with plugin.                                      |
     * >------------------------------------------------------------------------<
     */
    public WebEditor(HelpGen plugin) {
        this.plugin = plugin;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Rebind only when enabled or when the configured port changes.          |
     * >------------------------------------------------------------------------<
     */
    public synchronized void refresh() {
        int requested = plugin.settings().getInt("settings.web.port");
        if (!plugin.settings().getBoolean("settings.web.enabled")) {
            close();
            return;
        }
        if (server != null && port == requested) return;
        try {
            HttpServer next = HttpServer.create(new InetSocketAddress("127.0.0.1", requested), 8);
            next.createContext("/", this::request);
            close();
            port = requested;
            server = next;
            server.start();
            problem = "";
        } catch (IOException failure) {
            problem = failure.toString();
            plugin.getLogger().warning(Lang.log("web", problem));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Show a local URL and session key to an authorized operator.            |
     * >------------------------------------------------------------------------<
     */
    public void info(CommandSender sender) {
        if (server == null) Lang.send(sender, "chat.disabled", problem);
        else Lang.send(sender, "chat.web", port, key);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Parse bounded form data. Neither the key nor the configuration travels |
     * | in a URL.                                                              |
     * >------------------------------------------------------------------------<
     */
    private Map<String, String> form(HttpExchange exchange) throws Exception {
        Map<String, String> result = new HashMap<>();
        if (!exchange.getRequestMethod().equals("POST")) return result;
        String host = exchange.getRequestHeaders().getFirst("Host");
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        Schema.require(
                ("127.0.0.1:" + port).equals(host)
                        && (origin == null || origin.equals("http://" + host)),
                "Wrong origin");
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        try (InputStream input = exchange.getRequestBody()) {
            byte[] chunk = new byte[8192];
            int read;
            while ((read = input.read(chunk)) != -1) {
                Schema.require(body.size() + read <= 2097152, "Form too large");
                body.write(chunk, 0, read);
            }
        }
        for (String pair : body.toString("UTF-8").split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2) result.put(parts[0], URLDecoder.decode(parts[1], "UTF-8"));
        }
        return result;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Execute all Bukkit reads and writes in the scheduler, never on an HTTP |
     * | worker.                                                                |
     * >------------------------------------------------------------------------<
     */
    private void request(HttpExchange exchange) throws IOException {
        String resource = exchange.getRequestURI().getPath();
        if (resource.equals("/style.css") || resource.equals("/editor.js")) {
            exchange.getResponseHeaders()
                    .set(
                            "Content-Type",
                            resource.endsWith("css")
                                    ? "text/css; charset=utf-8"
                                    : "text/javascript; charset=utf-8");
            try (InputStream asset = WebEditor.class.getResourceAsStream("/web" + resource)) {
                if (asset == null) {
                    exchange.sendResponseHeaders(404, -1);
                    exchange.close();
                    return;
                }
                exchange.sendResponseHeaders(200, 0);
                try (OutputStream out = exchange.getResponseBody()) {
                    byte[] buffer = new byte[4096];
                    int n;
                    while ((n = asset.read(buffer)) != -1) out.write(buffer, 0, n);
                }
            }
            return;
        }
        int status = 200;
        String page;
        try {
            Map<String, String> input = form(exchange);
            if (!key.equals(input.get("key"))) page = Dashboard.login();
            else {
                CompletableFuture<String> result = new CompletableFuture<>();
                plugin.tasks()
                        .later(
                                null,
                                () -> {
                                    if (result.isCancelled()) return;
                                    try {
                                        result.complete(render(input));
                                    } catch (Throwable failure) {
                                        result.completeExceptionally(failure);
                                    }
                                },
                                1);
                try {
                    page = result.get(10, TimeUnit.SECONDS);
                } catch (TimeoutException timeout) {
                    result.cancel(false);
                    throw timeout;
                }
            }
        } catch (Exception failure) {
            status = 400;
            page = Dashboard.escape(failure.toString());
        }
        byte[] response = page.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders()
                .set(
                        "Content-Security-Policy",
                        "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline';"
                            + " frame-ancestors 'none'; form-action 'self'");
        exchange.sendResponseHeaders(status, response.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(response);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Validate a single lesson against the latest snapshot before rendering  |
     * | its page.                                                              |
     * >------------------------------------------------------------------------<
     */
    private String render(Map<String, String> fields) throws Exception {
        String id = fields.getOrDefault("id", "");
        String op = fields.getOrDefault("op", "open");
        String feedback = "";
        String area = fields.getOrDefault("area", ""), stage = fields.getOrDefault("stage", "");

        try {
            if (!id.isEmpty()) Schema.identifier(id);
            if (op.equals("fields")) {
                boolean lesson = plugin.playback().tutorials().contains(id);
                Schema.require(
                        lesson || StudioFields.SECTIONS.contains(area), "Select a valid section");
                String base = lesson ? "tutorials." + id : area;
                Schema.require(
                        String.valueOf(plugin.settings().saveToString().hashCode())
                                .equals(fields.get("revision")),
                        "A newer edit exists. Reopen this section.");
                int[] changed = {0};
                plugin.edit(root -> changed[0] = StudioFields.apply(root, base, fields));
                feedback = "Validated and saved " + changed[0] + " changes in " + base + ".";
            }
            if (op.equals("create")) {
                Schema.require(
                        !id.equals("docs") && Defaults.MODES.contains(fields.get("mode")),
                        "Choose a valid mode and an unused ID.");
                Schema.identifier(id);
                plugin.edit(
                        root -> {
                            Schema.require(!root.contains("tutorials." + id), "Already exists");
                            Defaults.tutorial(root, id, fields.get("mode"), 0);
                            root.set("tutorials." + id + ".draft", true);
                        });
                feedback = "Draft created";
            }
            if (op.equals("save")) {
                Schema.identifier(id);
                Schema.require(
                        plugin.settings().isConfigurationSection("tutorials." + id),
                        "Unknown lesson");
                Schema.require(
                        fields.get("revision")
                                .equals(
                                        String.valueOf(
                                                plugin.settings().saveToString().hashCode())),
                        "A newer edit exists. Reopen this lesson.");
                YamlConfiguration copy = new YamlConfiguration();
                copy.loadFromString(fields.get("yaml"));
                Schema.require(copy.isConfigurationSection("lesson"), "Expected lesson");
                plugin.edit(
                        root ->
                                ConfigFiles.copy(
                                        root,
                                        "tutorials." + id,
                                        copy.getConfigurationSection("lesson")));
                feedback = "Validated and saved the full lesson " + id + ".";
            }
        } catch (Exception failure) {
            feedback = "Error • " + failure.getMessage();
        }
        return Dashboard.page(plugin, key, id, area, stage, feedback);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Release the loopback listener on shutdown or disable.                  |
     * >------------------------------------------------------------------------<
     */
    public synchronized void close() {
        if (server != null) server.stop(0);
        server = null;
    }
}
