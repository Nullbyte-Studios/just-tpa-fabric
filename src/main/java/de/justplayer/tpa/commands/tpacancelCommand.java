package de.justplayer.tpa.commands;

import de.justplayer.tpa.Plugin;
import de.justplayer.tpa.TeleportRequest;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

public class tpacancelCommand implements CommandRegistrar.Executor {
    private final Plugin plugin;

    public tpacancelCommand(Plugin plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSourceStack sender, String[] args) {
        ServerPlayer player;
        if (sender.getPlayer() != null) {
            player = sender.getPlayer();

            if(!plugin.isFeatureEnabled("tpa") && !plugin.isFeatureEnabled("tpa-here")) {
                plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.feature-disabled"));
                return true;
            }
        } else {
            plugin.send(sender, plugin.translate("messages.prefix") + plugin.translate("messages.errors.player-required"));
            return true;
        }

        TeleportRequest request = plugin.teleportRequestManager.getRequestBySender(player.getUUID());

        if (request == null) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.request-not-found"));
            return true;
        }

        plugin.teleportRequestManager.cancelRequest(request,
                plugin.translate("messages.request.canceled"),
                plugin.translate("messages.request.canceled-by", Map.of("playername", Plugin.name(player)))
        );

        return true;
    }
}
