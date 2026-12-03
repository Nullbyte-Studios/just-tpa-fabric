package de.justplayer.tpa;

import com.google.gson.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Flat JSON config using the same dotted keys as the Bukkit config.yml.
 * Option descriptions live in the README (JSON has no comments).
 */
// ponytail: flat dotted keys instead of nested objects; switch to nested if users find it awkward
public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Plugin plugin;
    private final Path file;
    private final JsonObject defaults = new JsonObject();
    private JsonObject values = new JsonObject();

    public Config(Plugin plugin, Path file) {
        this.plugin = plugin;
        this.file = file;

        addDefault("tpa.timeout", 60);
        addDefault("tpa.return-timeout", 60);
        addDefault("tpa.wait", 0);
        addDefault("tpa.cooldowns.tpa", 60);
        addDefault("tpa.cooldowns.tpaHere", 60);
        addDefault("tpa.check-target-position.enabled", true);
        addDefault("tpa.check-target-position.max-retries", 15);
        addDefault("tpa.check-target-position.checks.world-ceiling.enabled", true);
        addDefault("tpa.check-target-position.checks.world-ceiling.buffer", 2);
        addDefault("tpa.check-target-position.checks.solid-ground", true);
        addDefault("tpa.check-target-position.checks.room-to-stand", true);
        addDefault("tpa.check-target-position.checks.nearby-harmful", true);
        addDefault("tpa.verbose", false);

        /* Feature Flags */
        addDefault("features.tpa", true);
        addDefault("features.tpa-here", true);
        addDefault("features.tpa-return", true);

        addDefault("messages.prefix", "§8[§6JustTPA§8] §7");
        addDefault("messages.reloaded", "Configuration has been reloaded.");
        addDefault("messages.usages.tpa", "Usage: /tpa <player>");
        addDefault("messages.usages.tpahere", "Usage: /tpahere <player>");
        addDefault("messages.usages.tpaccept", "Usage: /tpaccept to accept the last teleport request, or /tpaccept <player> to accept a specific teleport request");

        addDefault("messages.errors.player-required", "You must be a player to use this command.");
        addDefault("messages.errors.player-not-found", "Player not found.");
        addDefault("messages.errors.player-self-request", "You can't send a teleport request to yourself.");
        addDefault("messages.errors.request-pending", "You already have a pending request.");
        addDefault("messages.errors.request-not-found", "You have no pending request.");
        addDefault("messages.errors.return-not-found", "You have no place to return to, or it is timed out.");
        addDefault("messages.errors.request-not-found-by", "You have no pending request from %playername%.");
        addDefault("messages.errors.cooldown", "You have to wait %seconds% seconds before you can send another teleport request.");
        addDefault("messages.errors.permission.other-world", "Cross-world teleportation is not allowed.");
        addDefault("messages.errors.permission.same-world", "You cannot teleport within this world.");
        addDefault("messages.errors.feature-disabled", "This feature is disabled.");

        addDefault("messages.request.sent", "Teleport request sent to %playername% they have %seconds% seconds to accept it.");
        addDefault("messages.request.return", "You will be returned to your last location.");
        addDefault("messages.request.received", "You have received a teleport request from %playername% which expires in %seconds% seconds.");
        addDefault("messages.request.accept", "Type /tpaccept to accept the request.");
        addDefault("messages.request.deny", "Type /tpadeny to deny the request.");
        addDefault("messages.request.denied-by", "Teleportation Denied by %playername%.");
        addDefault("messages.request.denied", "You have denied the Teleportation request from %playername%.");
        addDefault("messages.request.warning-tpa-here", "Warning: if you accept this request, you will be teleported to %playername%.");
        addDefault("messages.request.canceled", "Teleportation Canceled.");
        addDefault("messages.request.canceled-by", "Teleportation Canceled by %playername%.");
        addDefault("messages.request.accepted", "You accepted the teleport request from %playername%.");
        addDefault("messages.request.accepted-by", "Your teleport request has been accepted by %playername%.");
        addDefault("messages.request.timeout-to", "Your teleport request to %playername% has timed out.");
        addDefault("messages.request.timeout-from", "Your teleport request from %playername% has timed out.");
        addDefault("messages.request.teleported-to", "You have been teleported to %playername%.");
        addDefault("messages.request.teleported-from", "%playername% has been teleported to you.");
        addDefault("messages.request.moved-return", "Teleportation has been cancelled because you have moved.");
        addDefault("messages.request.moved-to", "Teleportation to %playername% has been cancelled because you have moved.");
        addDefault("messages.request.moved-from", "Teleportation cancelled because %playername% has moved.");
        addDefault("messages.request.wait-to", "Please stand still for %time% seconds to get teleported to %playername%.");
        addDefault("messages.request.wait-to-here", "Please stand still for %time% seconds to get %playername% teleported to you.");
        addDefault("messages.request.wait-from", "%playername% will be teleported in %time% seconds.");
        addDefault("messages.request.wait-from-here", "you will be teleported to %playername% in %time% seconds.");
        addDefault("messages.request.wait-return", "You will be returned in %time% seconds. Please stand still.");

        addDefault("messages.request.failed-unsafe-to", "Teleport to %playername% failed because their location was unsafe for too long.");
        addDefault("messages.request.failed-unsafe-from", "Teleport from %playername% failed because your location was unsafe for too long.");
        addDefault("messages.request.failed-unsafe-return", "Return teleport failed because your previous location was unsafe for too long.");

        reload();
    }

    private void addDefault(String key, Object value) {
        if (value instanceof Number n) defaults.addProperty(key, n);
        else if (value instanceof Boolean b) defaults.addProperty(key, b);
        else defaults.addProperty(key, String.valueOf(value));
    }

    /**
     * Loads the file, fills in missing keys from defaults and writes it back.
     * A broken file is left untouched (defaults are used) so user edits are never lost.
     */
    public void reload() {
        JsonObject loaded = new JsonObject();
        boolean readable = true;

        if (Files.exists(file)) {
            try {
                JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
                if (parsed.isJsonObject()) {
                    loaded = parsed.getAsJsonObject();
                } else {
                    readable = false;
                }
            } catch (IOException | JsonParseException e) {
                readable = false;
            }
            if (!readable) {
                plugin.log("Could not read " + file + ", using defaults until it is fixed.", "Warning");
            }
        }

        for (Map.Entry<String, JsonElement> entry : defaults.entrySet()) {
            if (!loaded.has(entry.getKey())) {
                loaded.add(entry.getKey(), entry.getValue().deepCopy());
            }
        }
        values = loaded;

        if (readable) {
            try {
                Files.createDirectories(file.getParent());
                Files.writeString(file, GSON.toJson(values), StandardCharsets.UTF_8);
            } catch (IOException e) {
                plugin.log("Could not save " + file + ": " + e.getMessage(), "Warning");
            }
        }
    }

    private JsonPrimitive get(String key) {
        JsonElement element = values.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsJsonPrimitive() : null;
    }

    public String getString(String key) {
        return getString(key, null);
    }

    public String getString(String key, String defaultValue) {
        JsonPrimitive value = get(key);
        return value != null ? value.getAsString() : defaultValue;
    }

    public int getInt(String key) {
        return getInt(key, 0);
    }

    public int getInt(String key, int defaultValue) {
        JsonPrimitive value = get(key);
        try {
            return value != null ? value.getAsInt() : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public boolean getBoolean(String key) {
        return getBoolean(key, false);
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        JsonPrimitive value = get(key);
        return value != null ? value.getAsBoolean() : defaultValue;
    }
}
