package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashSet;
import java.util.Set;

public class HWSpawnerClient implements ClientModInitializer {
    private final Set<BlockPos> foundSpawners = new HashSet<>();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            int playerChunkX = client.player.chunkPosition().x;
            int playerChunkZ = client.player.chunkPosition().z;
            int renderDistance = client.options.renderDistance().get();

            for (int x = playerChunkX - renderDistance; x <= playerChunkX + renderDistance; x++) {
                for (int z = playerChunkZ - renderDistance; z <= playerChunkZ + renderDistance; z++) {
                    LevelChunk chunk = client.level.getChunkSource().getChunkNow(x, z);
                    if (chunk == null) continue;

                    for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                        if (blockEntity instanceof SpawnerBlockEntity) {
                            BlockPos pos = blockEntity.getBlockPos();
                            if (foundSpawners.add(pos)) {
                                client.player.displayClientMessage(
                                    Component.literal("§a[HW] Найден спавнер: §f" + pos.getX() + " " + pos.getY() + " " + pos.getZ()),
                                    false
                                );
                            }
                        }
                    }
                }
            }
        });
    }
}
