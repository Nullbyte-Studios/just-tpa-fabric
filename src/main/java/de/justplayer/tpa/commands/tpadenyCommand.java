package de.justplayer.tpa.commands;

import de.justplayer.tpa.Plugin;
import de.justplayer.tpa.TeleportRequest;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;

public class tpadenyCommand implements CommandRegistrar.Executor {
    private final Plugin plugin;

    public tpadenyCommand(Plugin plugin) {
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

        List<TeleportRequest> requests = plugin.teleportRequestManager.getRequestsForPlayer(player.getUUID());
        if (requests.isEmpty()) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.request-not-found"));
            return true;
        }

        if(args.length > 0) {
            ServerPlayer requestSender = plugin.getPlayer(args[0]);

            if (requestSender == null) {
                plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.player-not-found"));
                return true;
            }

            TeleportRequest request = plugin.teleportRequestManager.getRequest(requestSender.getUUID(), player.getUUID());

            if(request == null) {
                plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.request-not-found-by",
                        Map.of("playername", args[0])
                ));
                return true;
            }

            plugin.teleportRequestManager.cancelRequest(request,"messages.request.denied-by", Map.of("playername", Plugin.name(player)));

            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.request.denied",
                    Map.of("playername", Plugin.name(player))
            ));

            return true;
        }

        TeleportRequest request = requests.get(0);
        ServerPlayer requestSender = plugin.getPlayer(request.getSender());
        String senderName = (requestSender != null ? Plugin.name(requestSender) : "Unknown Player");

        plugin.teleportRequestManager.cancelRequest(requests.get(0),"messages.request.denied-by", Map.of("playername", Plugin.name(player)));
        plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.request.denied",
                Map.of("playername", senderName)
        ));

        return true;
    }
}
