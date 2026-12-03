package de.justplayer.tpa.utils;

import de.justplayer.tpa.Plugin;
import de.justplayer.tpa.ReturnRequest;
import de.justplayer.tpa.TeleportRequest;
import de.justplayer.tpa.Compat;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class TeleportRequestManager {
    private final Plugin plugin;
    private final List<TeleportRequest> requests = new ArrayList<>();
    private final Map<UUID, ReturnRequest> returnRequests = new ConcurrentHashMap<>();
    // Bukkit ran this on an async timer; on Fabric everything touching players/worlds stays on the server thread.
    private boolean running = false;
    private int ticks = 0;

    private static final Set<Block> HARMFUL = Set.of(
            Blocks.LAVA, Blocks.FIRE, Blocks.SOUL_FIRE
    );

    public TeleportRequestManager(Plugin plugin) {
        this.plugin = plugin;
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!running || ++ticks % 20 != 0) {
                return;
            }
            var prefix = plugin.translate("messages.prefix");
            var warmUpTime = plugin.config.getInt("tpa.wait", 0);
            var ignoredPlayersForThisRun = processReturnRequests(warmUpTime, prefix);
            processTeleportRequests(ignoredPlayersForThisRun, warmUpTime, prefix);
        });
    }

    public void start() {
        plugin.log("Starting teleport scheduler task");
        running = true;
    }

    private void processTeleportRequests(List<UUID> ignoredPlayersForThisRun, long warmUpTime, String prefix) {
        var tempRequests = new ArrayList<>(requests);
        int maxCheckFailures = plugin.config.getInt("tpa.check-target-position.max-retries", 10);

        for (var request : tempRequests) {
            var sender = plugin.getPlayer(request.getSender());
            var receiver = plugin.getPlayer(request.getReceiver());

            var teleportPlayer = request.isHereRequest() ? receiver : sender;
            var teleportPlayerTo = request.isHereRequest() ? sender : receiver;

            if (sender == null || receiver == null) {
                plugin.log("Request for " + request.getSender() + " to " + request.getReceiver() + " has been removed because either sender or receiver is gone.");
                cancelRequest(request);
                continue;
            }

            if (ignoredPlayersForThisRun.contains(request.getSender())) {
                plugin.log("Request for " + request.getSender() + " to " + request.getReceiver() + " has been ignored because sender has requested a return before.");
                continue;
            }

            var timeoutValue = plugin.config.getInt("tpa.timeout");
            if (request.isTimedOut(timeoutValue) && !request.isAccepted() && !request.isTeleporting()) {
                plugin.log("Request for " + request.getSender() + " to " + request.getReceiver() + " has timed out.");

                cancelRequest(request,
                        "messages.request.timeout-to", Map.of("playername", Plugin.name(receiver)),
                        "messages.request.timeout-from", Map.of("playername", Plugin.name(sender))
                );

                continue;
            }

            if (request.isAccepted() && !request.isTeleporting()) {
                plugin.log("Request for " + request.getSender() + " to " + request.getReceiver() + " has been accepted.");
                if (warmUpTime > 0 && !plugin.hasPermission(sender, "justplayer.tpa.wait.bypass")) {
                    plugin.send(sender, prefix + plugin.translate(
                            request.isHereRequest() ? "messages.request.wait-to-here" : "messages.request.wait-to",
                            Map.of("playername", Plugin.name(receiver), "time", String.valueOf(warmUpTime)))
                    );

                    plugin.send(receiver, prefix + plugin.translate(
                            request.isHereRequest() ? "messages.request.wait-from-here" : "messages.request.wait-from",
                            Map.of("playername", Plugin.name(sender), "time", String.valueOf(warmUpTime)))
                    );
                }
                request.setTeleporting(true);
                request.setWarmUpSinceTimestamp(System.currentTimeMillis());
            }

            if (request.isTeleporting() && (request.getWarmUpSinceTimestamp() + (warmUpTime * 1000) <= System.currentTimeMillis() || plugin.hasPermission(sender, "justplayer.tpa.wait.bypass"))) {
                if (
                        !(teleportPlayer.isCreative() || teleportPlayer.isSpectator())
                                && !this.isSafeForTeleportation(Compat.level(teleportPlayerTo), teleportPlayerTo.blockPosition())
                ) {
                    plugin.log("Teleportation is not safe for player, delaying teleport...", "Debug");
                    request.incrementUnsafeDelayCount();

                    if (maxCheckFailures > 0 && request.getUnsafeDelayCount() >= maxCheckFailures) {
                        cancelRequest(request,
                                "messages.request.failed-unsafe-to", Map.of("playername", Plugin.name(teleportPlayerTo)),
                                "messages.request.failed-unsafe-from", Map.of("playername", Plugin.name(teleportPlayer))
                        );
                    }

                    continue;
                }

                plugin.send(teleportPlayer, prefix + plugin.translate("messages.request.teleported-to", Map.of("playername", Plugin.name(teleportPlayerTo))));
                plugin.send(teleportPlayerTo, prefix + plugin.translate("messages.request.teleported-from", Map.of("playername", Plugin.name(teleportPlayer))));

                plugin.log("Request for " + request.getSender() + " to " + request.getReceiver() + " has been fulfilled.");

                var returnRequest = new ReturnRequest(
                        teleportPlayer.getUUID(),
                        new ReturnRequest.Location(Compat.level(teleportPlayer).dimension(), teleportPlayer.position(), teleportPlayer.getYRot(), teleportPlayer.getXRot()),
                        System.currentTimeMillis()
                );
                returnRequests.put(teleportPlayer.getUUID(), returnRequest);
                Compat.teleport(teleportPlayer, Compat.level(teleportPlayerTo), teleportPlayerTo.getX(), teleportPlayerTo.getY(), teleportPlayerTo.getZ(), teleportPlayerTo.getYRot(), teleportPlayerTo.getXRot());

                requests.remove(request);
            }
        }
    }

    private List<UUID> processReturnRequests(long warmUpTime, String prefix) {
        var returnedPlayers = new ArrayList<UUID>();
        int maxCheckFailures = plugin.config.getInt("tpa.check-target-position.max-retries", 10);

        for (var playerId : new ArrayList<>(returnRequests.keySet())) {
            var request = returnRequests.get(playerId);
            var teleportPlayer = plugin.getPlayer(request.getPlayerId());
            if (teleportPlayer == null) {
                continue;
            }

            var hasBypassReturnTimeout = plugin.hasPermission(teleportPlayer, "justplayer.tpa.return-timeout.bypass");
            var hasBypassWait = plugin.hasPermission(teleportPlayer, "justplayer.tpa.wait.bypass");
            var isTeleporting = request.isTeleporting();

            if (!request.getRequested()) {
                var timeout = plugin.config.getInt("tpa.return-timeout");

                if (!hasBypassReturnTimeout && timeout > 0 && request.isTimedOut(timeout)) {
                    plugin.log("Return request for " + request.getPlayerId() + " has timed out");
                    returnRequests.remove(playerId);
                }

                continue;
            }

            if (!isTeleporting) {
                request.setTeleporting(true);
                request.setWarmUpSinceTimestamp(System.currentTimeMillis());
                if (warmUpTime > 0 && !hasBypassWait) {
                    plugin.send(teleportPlayer, prefix + plugin.translate("messages.request.wait-return", Map.of("time", String.valueOf(warmUpTime))));
                }
            }

            long fulfillRequestAt = request.getWarmUpSinceTimestamp() + (warmUpTime * 1000);
            if (isTeleporting && (fulfillRequestAt <= System.currentTimeMillis() || hasBypassWait)) {
                if (
                        !(teleportPlayer.isCreative() || teleportPlayer.isSpectator())
                                && !this.isSafeForTeleportation(plugin.server.getLevel(request.getLocation().dimension()), BlockPos.containing(request.getLocation().position()))
                ) {
                    plugin.log("Teleportation is not safe for player, delaying return...", "Debug");
                    request.incrementUnsafeDelayCount();

                    if (maxCheckFailures > 0 && request.getUnsafeDelayCount() >= maxCheckFailures) {
                        cancelRequest(request, plugin.translate("messages.request.failed-unsafe-return"));
                    }

                    continue;
                }

                returnRequests.remove(playerId);
                returnedPlayers.add(request.getPlayerId());

                var location = request.getLocation();
                ServerLevel level = plugin.server.getLevel(location.dimension());
                if (level != null) {
                    Compat.teleport(teleportPlayer, level, location.position().x, location.position().y, location.position().z, location.yRot(), location.xRot());
                }
            }
        }

        return returnedPlayers;
    }

    public void stop() {
        plugin.log(running ? "Stopping teleport scheduler task." : "teleport scheduler task already stopped.");
        running = false;
        requests.clear();
        returnRequests.clear();
    }

    /**
     * Creates a new teleport request.
     */
    public void createRequest(UUID sender, UUID receiver, long timestamp, boolean isHereRequest) {
        requests.add(new TeleportRequest(sender, receiver, timestamp, isHereRequest));
    }

    /**
     * Creates a new teleport request with current timestamp.
     */
    public void createRequest(UUID sender, UUID receiver, boolean isHereRequest) {
        createRequest(sender, receiver, System.currentTimeMillis(), isHereRequest);
    }

    /**
     * Get all requests for a specific player (receiver).
     */
    public List<TeleportRequest> getRequestsForPlayer(UUID playerId) {
        return requests.stream()
                .filter(request -> request.getReceiver().equals(playerId))
                .collect(Collectors.toList());
    }

    /**
     * Get a request by the sender.
     */
    public TeleportRequest getRequestBySender(UUID playerId) {
        var requestTimeout = plugin.config.getInt("tpa.timeout");

        for (Iterator<TeleportRequest> teleportRequestIterator = requests.iterator(); teleportRequestIterator.hasNext(); ) {
            var request = teleportRequestIterator.next();

            if (request.getSender().equals(playerId)) {
                if (request.isTimedOut(requestTimeout)) {
                    teleportRequestIterator.remove();

                    return null;
                }

                return request;
            }
        }

        return null;
    }

    /**
     * Get all requests.
     */
    public List<TeleportRequest> getRequests() {
        return requests;
    }

    /**
     * Get a request between two players.
     */
    public TeleportRequest getRequest(UUID sender, UUID receiver) {
        for (var request : requests) {
            if (request.getSender().equals(sender) && request.getReceiver().equals(receiver)) {
                return request;
            }
        }

        return null;
    }

    public ReturnRequest getPlayerReturnRequest(UUID playerId) {
        return returnRequests.get(playerId);
    }

    /**
     * Remove all requests from or to a specific player.
     */
    public void removeRequests(UUID playerId) {
        var toRemove = requests.stream()
                .filter(request -> request.getSender().equals(playerId) || request.getReceiver().equals(playerId))
                .toList();

        toRemove.forEach(this::cancelRequest);
        requests.removeAll(toRemove);
        returnRequests.remove(playerId);
    }

    public void acceptRequest(TeleportRequest request) {
        request.setAccepted(true);
    }

    public void cancelRequest(TeleportRequest request, String senderMessage, String receiverMessage) {
        var sender = plugin.getPlayer(request.getSender());
        var receiver = plugin.getPlayer(request.getReceiver());
        var prefix = plugin.translate("messages.prefix");

        if (sender == null && receiver == null) {
            requests.remove(request);
            return;
        }

        // translate() passes already-translated text through; upstream sent raw keys from some callers
        if (sender != null) {
            plugin.send(sender, prefix + plugin.translate(senderMessage));
        }

        if (receiver != null && receiverMessage != null && !receiverMessage.isEmpty()) {
            plugin.send(receiver, prefix + plugin.translate(receiverMessage));
        }

        requests.remove(request);
    }

    public void cancelRequest(TeleportRequest request, String key, Map<String, String> placeholders) {
        cancelRequest(request, plugin.translate(key, placeholders));
    }


    public void cancelRequest(TeleportRequest request, String senderKey, Map<String, String> senderPlaceholders, String receiverKey, Map<String, String> receiverPlaceholders) {
        cancelRequest(request, plugin.translate(senderKey, senderPlaceholders), plugin.translate(receiverKey, receiverPlaceholders));
    }


    public void cancelRequest(TeleportRequest request, String reason) {
        cancelRequest(request, reason, reason);
    }

    public void cancelRequest(ReturnRequest request, String reason) {
        var sender = plugin.getPlayer(request.getPlayerId());
        var prefix = plugin.translate("messages.prefix");

        if (sender != null) {
            plugin.send(sender, prefix + plugin.translate(reason));
        }

        returnRequests.remove(request.getPlayerId());
    }

    public void cancelRequest(TeleportRequest request) {
        cancelRequest(request, "messages.request.canceled");
    }

    public void cancelRequest(ReturnRequest request) {
        cancelRequest(request, "messages.request.canceled");
    }

    private boolean isSafeForTeleportation(ServerLevel world, BlockPos location) {
        if (world == null) {
            plugin.log("No world at target location?", "Debug");
            return false;
        }

        if (!plugin.config.getBoolean("tpa.check-target-position.checks.solid-ground")) {
            return true;
        }

        if (location.getY() < Compat.minY(world)) {
            plugin.log("Below world", "Debug");
            return false;
        }

        boolean checkWorldCeiling = plugin.config.getBoolean("tpa.check-target-position.checks.world-ceiling.enabled");
        if (checkWorldCeiling && location.getY() > Compat.maxY(world) - plugin.config.getInt("tpa.check-target-position.checks.world-ceiling.buffer")) {
            plugin.log("Too close to or above world ceiling", "Debug");
            return false;
        }

        if (!world.getWorldBorder().isWithinBounds(location)) {
            plugin.log("Outside world border", "Debug");
            return false;
        }

        boolean checkSolidGround = plugin.config.getBoolean("tpa.check-target-position.checks.solid-ground");
        boolean checkRoomToStand = plugin.config.getBoolean("tpa.check-target-position.checks.room-to-stand");
        boolean checkNearbyHarmful = plugin.config.getBoolean("tpa.check-target-position.checks.nearby-harmful");

        if (!checkSolidGround && !checkRoomToStand && !checkNearbyHarmful) {
            return true;
        }

        try {
            for (int offsetX = -1; offsetX <= 1; offsetX++) {
                for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
                    BlockPos feetPos = location.offset(offsetX, 0, offsetZ);

                    if (!world.isLoaded(feetPos)) {
                        plugin.log("Chunk not loaded near target", "Debug");
                        return false;
                    }

                    boolean isCenter = offsetX == 0 && offsetZ == 0;
                    BlockState ground = world.getBlockState(feetPos.below());
                    BlockState feet = world.getBlockState(feetPos);
                    BlockState head = world.getBlockState(feetPos.above());

                    if (isCenter && checkSolidGround && !ground.isSolid()) {
                        plugin.log("No solid ground", "Debug");
                        return false;
                    }

                    if (isCenter && checkRoomToStand && (feet.isSolid() || head.isSolid())) {
                        plugin.log("No room to stand", "Debug");
                        return false;
                    }

                    if (checkNearbyHarmful && (HARMFUL.contains(ground.getBlock()) || HARMFUL.contains(feet.getBlock()) || HARMFUL.contains(head.getBlock()))) {
                        plugin.log("Harmful block near target", "Debug");
                        return false;
                    }
                }
            }
            return true;
        } catch (Exception e) {
            plugin.log(e.getMessage(), "Warning");
            return false;
        }
    }
}
