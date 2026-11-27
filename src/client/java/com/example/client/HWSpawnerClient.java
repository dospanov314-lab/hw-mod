package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

public class HWSpawnerClient implements ClientModInitializer {
    private final Set<BlockPos> notifiedSpawners = new HashSet<>();
    private final Set<BlockPos> activeSpawners = new HashSet<>();

    @Override
    public void onInitializeClient() {
        // Поиск спавнеров в прогруженных чанках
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

        // Отрисовка ESP-рамки вокруг спавнеров сквозь стены (без линий от прицела)
        HudRenderCallback.EVENT.register((guiGraphics, tickCounter) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null || client.level == null || activeSpawners.isEmpty()) return;

            int screenWidth = guiGraphics.guiWidth();
            int screenHeight = guiGraphics.guiHeight();
            double fov = client.options.fov().get();
            float scaleFactor = (float) (screenHeight / (2.0 * Math.tan(Math.toRadians(fov / 2.0))));

            Camera camera = client.gameRenderer.getMainCamera();
            Vec3 camPos = camera.getPosition();
            Quaternionf invRot = new Quaternionf(camera.rotation()).conjugate();

            for (BlockPos pos : activeSpawners) {
                drawBlockBoxESP(guiGraphics, pos, camPos, invRot, scaleFactor, screenWidth, screenHeight, 0xFF00FF44);
            }
        });
    }

    private static void drawBlockBoxESP(GuiGraphics g, BlockPos pos, Vec3 camPos, Quaternionf invRot, float scaleFactor, int sw, int sh, int color) {
        double[][] corners = {
            {pos.getX(), pos.getY(), pos.getZ()},
            {pos.getX() + 1, pos.getY(), pos.getZ()},
            {pos.getX() + 1, pos.getY(), pos.getZ() + 1},
            {pos.getX(), pos.getY(), pos.getZ() + 1},
            {pos.getX(), pos.getY() + 1, pos.getZ()},
            {pos.getX() + 1, pos.getY() + 1, pos.getZ()},
            {pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1},
            {pos.getX(), pos.getY() + 1, pos.getZ() + 1}
        };

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        boolean anyVisible = false;

        for (double[] c : corners) {
            Vector3f rel = new Vector3f((float) (c[0] - camPos.x), (float) (c[1] - camPos.y), (float) (c[2] - camPos.z));
            invRot.transform(rel);

            // В пространстве камеры Minecraft направление взгляда соответствует отрицательной оси Z
            if (rel.z >= -0.05f) continue;

            anyVisible = true;
            int sx = (int) (sw / 2.0f + (rel.x / -rel.z) * scaleFactor);
            int sy = (int) (sh / 2.0f - (rel.y / -rel.z) * scaleFactor);

            if (sx < minX) minX = sx;
            if (sy < minY) minY = sy;
            if (sx > maxX) maxX = sx;
            if (sy > maxY) maxY = sy;
        }

        if (!anyVisible || maxX < 0 || minX > sw || maxY < 0 || minY > sh) return;

        minX = Math.max(0, minX);
        minY = Math.max(0, minY);
        maxX = Math.min(sw - 1, maxX);
        maxY = Math.min(sh - 1, maxY);

        if (maxX <= minX || maxY <= minY) return;

        // Рисуем 4 стороны зелёной рамки вокруг блока спавнера
        g.fill(minX, minY, maxX + 1, minY + 1, color); // верх
        g.fill(minX, maxY, maxX + 1, maxY + 1, color); // низ
        g.fill(minX, minY, minX + 1, maxY + 1, color); // лево
        g.fill(maxX, minY, maxX + 1, maxY + 1, color); // право
    }
}
