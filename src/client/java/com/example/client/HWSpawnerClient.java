package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.HashSet;
import java.util.Set;

public class HWSpawnerClient implements ClientModInitializer {
    private static final Set<BlockPos> foundSpawners = new HashSet<>();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) return;

            int renderDistance = client.options.getViewDistance().getValue();
            int playerChunkX = client.player.getChunkPos().x;
            int playerChunkZ = client.player.getChunkPos().z;

            for (int x = playerChunkX - renderDistance; x <= playerChunkX + renderDistance; x++) {
                for (int z = playerChunkZ - renderDistance; z <= playerChunkZ + renderDistance; z++) {
                    WorldChunk chunk = client.world.getChunkManager().getWorldChunk(x, z);
                    if (chunk == null) continue;

                    for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                        if (blockEntity instanceof MobSpawnerBlockEntity) {
                            BlockPos pos = blockEntity.getPos();
                            if (foundSpawners.add(pos)) {
                                client.player.sendMessage(
                                    Text.literal("§a[HW] Найден спавнер: §f" + pos.getX() + " " + pos.getY() + " " + pos.getZ()),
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