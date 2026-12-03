package de.justplayer.tpa.commands;

import de.justplayer.tpa.Compat;
import de.justplayer.tpa.Plugin;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

public class tpahereCommand implements CommandRegistrar.Executor {

    private final Plugin plugin;

    public tpahereCommand(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSourceStack sender, String[] args) {

        ServerPlayer player;
        if (sender.getPlayer() != null) {
            player = sender.getPlayer();

            if(!plugin.isFeatureEnabled("tpa-here")) {
                plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.feature-disabled"));
                return true;
            }
        } else {
            plugin.send(sender, plugin.translate("messages.prefix") + plugin.translate("messages.errors.player-required"));
            return true;
        }

        if (args.length != 1) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.usages.tpahere"));
            return true;
        }

        ServerPlayer target = plugin.getPlayer(args[0]);

        if (target == null) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.player-not-found"));
            return true;
        }

        if (target == player) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.player-self-request"));
            return true;
        }

        boolean isSameWorld = Compat.level(target).dimension() == Compat.level(player).dimension();
        boolean canTeleportToOtherWorlds = plugin.hasPermission(player, "justplayer.tpa.world.other");
        boolean canTeleportToSameWorld = plugin.hasPermission(player, "justplayer.tpa.world.same");

        if (!isSameWorld && !canTeleportToOtherWorlds) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.permission.other-world"));
            return true;
        }

        if (isSameWorld && !canTeleportToSameWorld) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.permission.same-world"));
            return true;
        }

        if (plugin.cooldownManager.isOnCooldown(player.getUUID(), "tpaHere")) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.cooldown",
                    Map.of("seconds", Integer.toString(plugin.cooldownManager.getCooldown(player.getUUID(), "tpa")))
            ));

            return true;
        }

        if (plugin.teleportRequestManager.getRequestBySender(player.getUUID()) != null) {
            plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.errors.request-pending"));
            return true;
        }

        plugin.cooldownManager.addCooldown(player.getUUID(), "tpaHere", plugin.config.getInt("tpa.cooldowns.tpaHere"));

        plugin.teleportRequestManager.createRequest(
                player.getUUID(),
                target.getUUID(),
                true
        );

        plugin.send(player, plugin.translate("messages.prefix") + plugin.translate("messages.request.sent",
                Map.of(
                        "playername", Plugin.name(target),
                        "seconds", plugin.config.getString("tpa.timeout")
                )
        ));

        plugin.send(target, plugin.translate("messages.prefix") + plugin.translate("messages.request.received",
                Map.of(
                        "playername", Plugin.name(player),
                        "seconds", plugin.config.getString("tpa.timeout")
                )
        ));

        plugin.send(target, plugin.translate("messages.prefix") + plugin.translate("messages.request.warning-tpa-here", Map.of("playername", Plugin.name(player))));
        plugin.send(target, plugin.translate("messages.prefix") + plugin.translate("messages.request.accept"));
        plugin.send(target, plugin.translate("messages.prefix") + plugin.translate("messages.request.deny"));

        return true;
    }
}
