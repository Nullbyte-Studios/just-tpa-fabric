package de.justplayer.tpa.commands;

import de.justplayer.tpa.Plugin;
import de.justplayer.tpa.TeleportRequest;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;

public class tpacceptCommand implements CommandRegistrar.Executor {
    private final Plugin plugin;

    public tpacceptCommand(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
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

        if (args.length > 1) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.usages.tpaccept"));
            return true;
        }

        if (args.length == 0) {
            List<TeleportRequest> requests = plugin.teleportRequestManager.getRequestsForPlayer(player.getUUID());

            if (requests.isEmpty()) {
                plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.request-not-found"));
                return true;
            }

            TeleportRequest request = null;
            ServerPlayer requestSender = null;
            for (int i = requests.size() - 1; i >= 0; i--) {
                requestSender = plugin.getPlayer(requests.get(i).getSender());
                if (requestSender != null) {
                    request = requests.get(i);
                    break; // first valid player
                }
            }

            if (request == null) {
                plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.request-not-found"));
                return true;
            }

            plugin.teleportRequestManager.acceptRequest(request);
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.request.accepted", Map.of("playername", Plugin.name(requestSender))));
            return true;
        }

        ServerPlayer requestSender = plugin.getPlayer(args[0]);

        if (requestSender == null) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.player-not-found"));
            return true;
        }

        TeleportRequest request = plugin.teleportRequestManager.getRequest(requestSender.getUUID(), player.getUUID());

        if (request == null) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.request-not-found-by", Map.of("playername", args[0])));
            return true;
        }

        plugin.teleportRequestManager.acceptRequest(request);

        plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.request.accepted", Map.of("playername", Plugin.name(requestSender))));

        return true;
    }
}
