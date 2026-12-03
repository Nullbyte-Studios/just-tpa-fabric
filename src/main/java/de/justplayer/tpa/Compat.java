package de.justplayer.tpa;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Every Minecraft-version difference this mod touches lives here, so the rest of the code
 * stays free of Stonecutter conditions.
 */
public final class Compat {
    private Compat() {
    }

    public static ServerLevel level(ServerPlayer player) {
        //? if >=1.21.2 {
        return player.level();
        //?} else
        /*return player.serverLevel();*/
    }

    public static int minY(ServerLevel level) {
        //? if >=1.21.2 {
        return level.getMinY();
        //?} else
        /*return level.getMinBuildHeight();*/
    }

    public static int maxY(ServerLevel level) {
        //? if >=1.21.2 {
        return level.getMaxY();
        //?} else
        /*return level.getMaxBuildHeight();*/
    }

    /** True if the player has the node, falling back to vanilla op level 2 when no permission mod decides. */
    public static boolean checkOp(ServerPlayer player, String node) {
        //? if >=1.21.11 {
        return me.lucko.fabric.api.permissions.v0.Permissions.check(player, node, net.minecraft.server.permissions.PermissionLevel.GAMEMASTERS);
        //?} else
        /*return me.lucko.fabric.api.permissions.v0.Permissions.check(player, node, 2);*/
    }

    public static boolean checkOp(net.minecraft.commands.CommandSourceStack source, String node) {
        //? if >=1.21.11 {
        return me.lucko.fabric.api.permissions.v0.Permissions.check(source, node, net.minecraft.server.permissions.PermissionLevel.GAMEMASTERS);
        //?} else
        /*return me.lucko.fabric.api.permissions.v0.Permissions.check(source, node, 2);*/
    }

    public static void teleport(ServerPlayer player, ServerLevel level, double x, double y, double z, float yRot, float xRot) {
        //? if >=1.21.2 {
        player.teleportTo(level, x, y, z, java.util.Set.of(), yRot, xRot, true);
        //?} else
        /*player.teleportTo(level, x, y, z, yRot, xRot);*/
    }
}
