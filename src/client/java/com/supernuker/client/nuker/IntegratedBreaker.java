package com.supernuker.client.nuker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

class IntegratedBreaker {
    static void destroy(Minecraft client, IntegratedServer server, BlockPos pos, BlockState expected, Runnable onBroken) {
        UUID playerId = client.player.getUUID();
        ResourceKey<Level> dimension = client.level.dimension();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null) {
                return;
            }
            ServerLevel level = player.level();
            if (!level.dimension().equals(dimension)
                    || !level.hasChunkAt(pos)
                    || level.getBlockState(pos).getBlock() != expected.getBlock()
                    || !level.mayInteract(player, pos)
                    || server.isUnderSpawnProtection(level, pos, player)) {
                return;
            }
            if (player.gameMode.destroyBlock(pos)) {
                client.execute(onBroken);
            }
        });
    }
}