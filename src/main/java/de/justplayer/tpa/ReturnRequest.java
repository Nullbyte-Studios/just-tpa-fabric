package de.justplayer.tpa;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class ReturnRequest {
    /** Bukkit's Location, flattened. */
    public record Location(ResourceKey<Level> dimension, Vec3 position, float yRot, float xRot) {
    }

    private final UUID playerId;
    private final Location location;
    private final long timestamp;
    private boolean requested = false;
    private int unsafeDelayCount = 0;

    private boolean teleporting;
    private long warmUpSinceTimestamp;

    public ReturnRequest(UUID playerId, Location location, long timestamp) {
        this.playerId = playerId;
        this.location = location;
        this.timestamp = timestamp;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public Location getLocation() {
        return location;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setRequested() {
        requested = true;
    }

    public boolean getRequested() {
        return requested;
    }

    public boolean isTimedOut(long timeOut) {
        return System.currentTimeMillis() - timestamp > timeOut * 1000L && !requested;
    }

    public void setTeleporting(boolean teleporting) {
        this.teleporting = teleporting;
    }

    public boolean isTeleporting() {
        return this.teleporting;
    }

    public void setWarmUpSinceTimestamp(long timestamp) {
        this.warmUpSinceTimestamp = timestamp;
    }

    public long getWarmUpSinceTimestamp() {
        return this.warmUpSinceTimestamp;
    }

    public int getUnsafeDelayCount() {
        return unsafeDelayCount;
    }

    public void incrementUnsafeDelayCount() {
        unsafeDelayCount++;
    }
}
