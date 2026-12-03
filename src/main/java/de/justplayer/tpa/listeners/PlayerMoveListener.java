package de.justplayer.tpa.listeners;

import de.justplayer.tpa.Plugin;
import de.justplayer.tpa.ReturnRequest;
import de.justplayer.tpa.TeleportRequest;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Fabric has no PlayerMoveEvent: compare each warming-up player's block position once per tick.
 */
public class PlayerMoveListener {
    final Plugin plugin;
    private final Map<UUID, BlockPos> lastPositions = new HashMap<>();

    public PlayerMoveListener(Plugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!plugin.optionalListenersEnabled) {
                lastPositions.clear();
                return;
            }
            lastPositions.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                BlockPos now = player.blockPosition();
                BlockPos before = lastPositions.put(player.getUUID(), now);
                // we only care about block position changes
                if (before != null && !before.equals(now)) {
                    onPlayerMove(player);
                }
            }
        });
    }

    private void onPlayerMove(ServerPlayer player) {
        TeleportRequest teleportRequest = this.plugin.teleportRequestManager.getRequestBySender(player.getUUID());
        if( teleportRequest != null && teleportRequest.isTeleporting()) {
            plugin.log("Player " + player.getUUID() + " has moved while being teleported.", "Debug");
            ServerPlayer receiver = plugin.getPlayer(teleportRequest.getReceiver());

            plugin.teleportRequestManager.cancelRequest(
                    teleportRequest,
                    "messages.request.moved-to",
                    Map.of("playername", receiver != null ? Plugin.name(receiver) : "[Offline]"),
                    "messages.request.moved-from",
                    Map.of("playername", Plugin.name(player))
            );
        }

        ReturnRequest returnRequest = this.plugin.teleportRequestManager.getPlayerReturnRequest(player.getUUID());
        if(returnRequest != null && returnRequest.isTeleporting()) {
            plugin.log("Player " + player.getUUID() + " has moved while being returned.", "Debug");

            plugin.teleportRequestManager.cancelRequest(
                    returnRequest,
                    "messages.request.moved-return"
            );
        }
    }
}
