package de.justplayer.tpa.commands;

import de.justplayer.tpa.Plugin;
import de.justplayer.tpa.ReturnRequest;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

public class tpareturnCommand implements CommandRegistrar.Executor {

    private final Plugin plugin;

    public tpareturnCommand(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSourceStack sender, String[] args) {
        ServerPlayer player;
        if (sender.getPlayer() != null) {
            player = sender.getPlayer();

            if(!plugin.isFeatureEnabled("tpa-return")) {
                plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.feature-disabled"));
                return true;
            }
        } else {
            plugin.send(sender, plugin.translate("messages.prefix") + plugin.translate("messages.errors.player-required"));
            return true;
        }

        ReturnRequest returnRequest = plugin.teleportRequestManager.getPlayerReturnRequest(player.getUUID());

        if(returnRequest == null) {
            plugin.send(sender, plugin.translate("messages.prefix") + plugin.translate("messages.errors.return-not-found"));
            return true;
        }

        plugin.send(sender, plugin.translate("messages.prefix") + plugin.translate("messages.request.return"));

        returnRequest.setRequested();

        return true;
    }
}