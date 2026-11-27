package com.example.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

public class HWSpawnerClient implements ClientModInitializer {
    private final Set<BlockPos> notifiedSpawners = new HashSet<>();
    private final Set<BlockPos> activeSpawners = new HashSet<>();

    @Override
    public void onInitializeClient() {
        // Поиск спавнеров вокруг игрока каждый тик
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            Set<BlockPos> currentTickSpawners = new HashSet<>();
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
                            currentTickSpawners.add(pos);

                            if (notifiedSpawners.add(pos)) {
                                client.player.displayClientMessage(
                                    Component.literal("§a[HW] Найден спавнер: §f" + pos.getX() + " " + pos.getY() + " " + pos.getZ()),
                                    false
                                );
                            }
                        }
                    }
                }
            }

            activeSpawners.clear();
            activeSpawners.addAll(currentTickSpawners);
        });

        // Отрисовка ESP-рамки только вокруг спавнеров (без линий от прицела)
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> {
            if (activeSpawners.isEmpty()) return;

            PoseStack poseStack = context.matrixStack();
            MultiBufferSource consumers = context.consumers();
            if (poseStack == null || consumers == null) return;

            Vec3 cameraPos = context.camera().getPosition();
            VertexConsumer consumer = consumers.getBuffer(RenderType.lines());

            poseStack.pushPose();
            poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
            PoseStack.Pose pose = poseStack.last();

            for (BlockPos pos : activeSpawners) {
                drawBox(consumer, pose, pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1, 0.0f, 1.0f, 0.2f, 1.0f);
            }

            poseStack.popPose();
        });
    }

    private static void drawBox(VertexConsumer consumer, PoseStack.Pose pose, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, float r, float g, float b, float a) {
        // Нижний квадрат
        line(consumer, pose, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
        line(consumer, pose, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
        line(consumer, pose, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
        line(consumer, pose, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);

        // Верхний квадрат
        line(consumer, pose, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
        line(consumer, pose, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
        line(consumer, pose, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
        line(consumer, pose, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);

        // Вертикальные рёбра
        line(consumer, pose, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
        line(consumer, pose, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
        line(consumer, pose, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
        line(consumer, pose, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
    }

    private static void line(VertexConsumer consumer, PoseStack.Pose pose, float x1, float y1, float z1, float x2, float y2, float z2, float r, float g, float b, float a) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float nx = len > 0 ? dx / len : 0;
        float ny = len > 0 ? dy / len : 1;
        float nz = len > 0 ? dz / len : 0;

        consumer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x2, y2, z2).setColor(r, g, b, a).setNormal(pose, nx, ny, nz);
    }
}
