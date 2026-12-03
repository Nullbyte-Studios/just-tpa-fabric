package de.justplayer.tpa;

import de.justplayer.tpa.commands.*;
import de.justplayer.tpa.listeners.PlayerDamageListener;
import de.justplayer.tpa.listeners.PlayerLeaveListener;
import de.justplayer.tpa.listeners.PlayerMoveListener;
import de.justplayer.tpa.utils.CooldownManager;
import de.justplayer.tpa.utils.TeleportRequestManager;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class Plugin implements ModInitializer {
    public static final String MOD_ID = "justtpa";
    private static final Logger LOGGER = LoggerFactory.getLogger("JustTPA");

    /** Nodes that default to operators (permission level 2); every other node defaults to everyone, as in plugin.yml. */
    private static final Set<String> OP_NODES = Set.of(
            "justplayer.tpa.reload",
            "justplayer.tpa.wait.bypass",
            "justplayer.tpa.return-timeout.bypass"
    );

    public Config config;
    public CooldownManager cooldownManager;
    public TeleportRequestManager teleportRequestManager;
    public MinecraftServer server;

    public boolean optionalListenersEnabled = false;

    @Override
    public void onInitialize() {
        config = new Config(this, FabricLoader.getInstance().getConfigDir().resolve("justtpa.json"));
        cooldownManager = new CooldownManager();
        teleportRequestManager = new TeleportRequestManager(this);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            this.server = server;
            initialiseOptionalEvents();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            log("JustTPA disabled");
            teleportRequestManager.stop();
            this.server = null;
        });

        initialiseCommands();
        initialiseEvents();

        log("JustTPA initialized", "Info");
    }

    private void initialiseEvents() {
        new PlayerLeaveListener(this).register();
        // Fabric events cannot be unregistered, so these are always registered and gated by optionalListenersEnabled.
        new PlayerMoveListener(this).register();
        new PlayerDamageListener(this).register();
    }

    /**
     * Enable or Disable specific (optional) listeners based on config
     * I don't want these to run if they aren't used.
     */
    public void initialiseOptionalEvents() {
        if (isFeatureEnabled("tpa") || isFeatureEnabled("tpa-here")) {
            teleportRequestManager.start();
        } else {
            log("All TPA Features are disabled", "Warning");
            teleportRequestManager.stop();
        }

        optionalListenersEnabled = config.getInt("tpa.wait", 0) > 0 && (isFeatureEnabled("tpa") || isFeatureEnabled("tpa-here"));
        log("Optional Listeners has been " + (optionalListenersEnabled ? "enabled." : "disabled."), "Debug");
    }

    private void initialiseCommands() {
        CommandRegistrar registrar = new CommandRegistrar(this);
        registrar.register("tpa", "justplayer.tpa.request", true, new tpaCommand(this));
        registrar.register("tpahere", "justplayer.tpa.here", true, new tpahereCommand(this));
        registrar.register("tpaccept", "justplayer.tpa.accept", true, new tpacceptCommand(this));
        registrar.register("tpadeny", "justplayer.tpa.deny", true, new tpadenyCommand(this));
        registrar.register("tpacancel", "justplayer.tpa.cancel", false, new tpacancelCommand(this));
        registrar.register("tpareturn", "justplayer.tpa.return", false, new tpareturnCommand(this));
        registrar.register("return", "justplayer.tpa.return", false, new tpareturnCommand(this));
        registrar.register("tpareload", "justplayer.tpa.reload", false, new tpareloadCommand(this));
    }

    public boolean isFeatureEnabled(String feature)
    {
        return config.getBoolean("features." + feature);
    }

    public void reloadConfig() {
        config.reload();
        this.initialiseOptionalEvents();
    }

    public boolean hasPermission(ServerPlayer player, String node) {
        return OP_NODES.contains(node) ? Compat.checkOp(player, node) : Permissions.check(player, node, true);
    }

    public boolean hasPermission(CommandSourceStack source, String node) {
        return OP_NODES.contains(node) ? Compat.checkOp(source, node) : Permissions.check(source, node, true);
    }

    public ServerPlayer getPlayer(UUID uuid) {
        return server == null ? null : server.getPlayerList().getPlayer(uuid);
    }

    public ServerPlayer getPlayer(String name) {
        return server == null ? null : server.getPlayerList().getPlayerByName(name);
    }

    public static String name(ServerPlayer player) {
        return player.getScoreboardName();
    }

    public void send(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message));
    }

    public void send(CommandSourceStack source, String message) {
        source.sendSystemMessage(Component.literal(message));
    }

    /**
     * Returns the translation for the given key
     * Will return the key if there is no translation in the config
     */
    public String translate(String key) {
        return this.config.getString(key, key);
    }

    /**
     * Returns the translation for the given key and replaces all %key% with value inside the string
     */
    public String translate(String key, Map<String, String> placeholders) {
        String output = this.translate(key);

        if (output.equals(key)) {
            // We got a missing key, no need to replace placeholders.
            return output;
        }

        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            // literal replace: player names must not be read as regex replacement syntax
            output = output.replace("%" + entry.getKey() + "%", entry.getValue());
        }

        return output;
    }

    public void log(String message, String prefix) {
        if (prefix != null) {
            if (Objects.equals(prefix, "Debug") && !(config != null && config.getBoolean("tpa.verbose"))) {
                return;
            }

            if (prefix.equals("Warning")) {
                LOGGER.warn(message);
                return;
            }

            if (prefix.isBlank() || prefix.equals("Info")) {
                LOGGER.info(message);
                return;
            }

            LOGGER.info("[" + prefix + "] " + message);
        } else {
            LOGGER.info(message);
        }
    }

    public void log(String message) {
        this.log(message, "Debug");
    }

}
