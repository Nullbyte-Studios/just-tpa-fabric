package de.justplayer.tpa.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

public class TpaGameTest {
    /**
     * /tpa + /tpaccept moves the sender onto the receiver within the 1s scheduler tick.
     * Mock players share one name, so "/tpa test-mock-player" resolves to the first-joined player (target).
     */
    @GameTest(maxTicks = 100)
    public void tpaThenAcceptTeleportsSender(GameTestHelper helper) {
        ServerPlayer target = helper.makeMockServerPlayerInLevel();
        ServerPlayer sender = helper.makeMockServerPlayerInLevel();

        BlockPos targetPos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos senderPos = helper.absolutePos(new BlockPos(5, 1, 5));
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(5, 0, 5), Blocks.STONE);
        target.teleportTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5);
        sender.teleportTo(senderPos.getX() + 0.5, senderPos.getY(), senderPos.getZ() + 0.5);

        var commands = helper.getLevel().getServer().getCommands();
        commands.performPrefixedCommand(sender.createCommandSourceStack(), "tpa test-mock-player");
        commands.performPrefixedCommand(target.createCommandSourceStack(), "tpaccept");

        helper.succeedWhen(() -> helper.assertTrue(sender.blockPosition().equals(target.blockPosition()),
                "sender at " + sender.blockPosition() + " expected " + target.blockPosition()));
    }
}
