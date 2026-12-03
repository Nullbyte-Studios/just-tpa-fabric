package de.justplayer.tpa.listeners;

import de.justplayer.tpa.Plugin;
import de.justplayer.tpa.ReturnRequest;
import de.justplayer.tpa.TeleportRequest;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

public class PlayerDamageListener {

    private final Plugin plugin;

    public PlayerDamageListener(Plugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            if (plugin.optionalListenersEnabled && entity instanceof ServerPlayer player) {
                onPlayerDamage(player);
            }
        });
    }

    private void onPlayerDamage(ServerPlayer player) {
        TeleportRequest teleportRequest = this.plugin.teleportRequestManager.getRequestBySender(player.getUUID());
        if( teleportRequest != null && teleportRequest.isTeleporting()) {
            plugin.log("Player " + player.getUUID() + " received damage while being teleported.", "Debug");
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
            plugin.log("Player " + player.getUUID() + " received damage while being returned.", "Debug");

            plugin.teleportRequestManager.cancelRequest(
                    returnRequest,
                    "messages.request.moved-return"
            );
        }
    }
}
