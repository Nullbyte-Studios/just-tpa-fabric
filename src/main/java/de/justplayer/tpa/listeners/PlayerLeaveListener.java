package de.justplayer.tpa.listeners;

import de.justplayer.tpa.Plugin;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

public class PlayerLeaveListener {

    private final Plugin plugin;

    public PlayerLeaveListener(Plugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onPlayerLeave(handler.getPlayer()));
    }

    private void onPlayerLeave(ServerPlayer player) {
        plugin.log("Removing cooldowns and requests for " + player.getUUID() + " because the player left the server.", "Debug");
        // May be exploitable if the player leaves and rejoins the server before the cooldown ends
        // But I don't think that's a big problem
        // Memory footprint is a bit more important than making sure that they can never bypass the cooldown
        this.plugin.cooldownManager.removeCooldowns(player.getUUID());

        // Remove all pending requests
        this.plugin.teleportRequestManager.removeRequests(player.getUUID());
    }
}
