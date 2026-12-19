package com.example.devour.client.render;

import com.example.devour.DevourMod;
import com.example.devour.capability.DevourCapabilities;
import com.example.devour.client.DevourTextures;
import com.example.devour.prey.PreyData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CameraType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DevourMod.MODID, value = Dist.CLIENT)
public final class InteriorRenderer {
    private static final int WALL = 0xF0A8404E;
    private static final int WALL_OUT = 0xF0641C28;
    private static final int MUCOSA = 0xC0D07080;
    private static final int ACID = 0xC08CC060;
    private static final int COIL = 0xFF3E7F63;
    private InteriorRenderer() {}

    @SubscribeEvent
    public static void hideHands(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PreyData data = mc.player.getCapability(DevourCapabilities.PREY).resolve().orElse(null);
        if (data != null && data.active() && data.phase >= PreyData.MOUTH) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.getCameraType() != CameraType.FIRST_PERSON) return;
        PreyData data = mc.player.getCapability(DevourCapabilities.PREY).resolve().orElse(null);
        if (data == null || !data.active()) return;

        float partialTick = event.getPartialTick();
        float time = (mc.player.tickCount + partialTick) * 0.05f;
        float progress = data.progress();
        Vec3 camera = event.getCamera().getPosition();
        Vec3 playerPos = mc.player.getPosition(partialTick);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(DevourTextures.white()));
        int light = LightTexture.FULL_BRIGHT;
        Entity predator = mc.level.getEntity(data.predatorId);
        float yaw = predator == null ? mc.player.getYRot() : predator.getYRot();

        pose.pushPose();
        pose.translate(playerPos.x - camera.x, playerPos.y - camera.y, playerPos.z - camera.z);
        pose.mulPose(Axis.YP.rotationDegrees(180f - yaw));
        pose.translate(Mth.sin(time * 1.7f) * 0.012f, Mth.sin(time * 2.3f) * 0.010f, 0f);
        switch (data.phase) {
            case PreyData.GRAB -> coils(pose, vc, light, progress, time);
            case PreyData.MOUTH -> mouth(pose, vc, light, progress, time);
            case PreyData.THROAT -> throat(pose, vc, light, progress, time);
            case PreyData.STOMACH -> chamber(pose, vc, light, data.digest, time);
            default -> { }
        }
        pose.popPose();
        buffers.endBatch();
    }

    private static void coils(PoseStack pose, VertexConsumer vc, int light, float progress, float time) {
        float tight = Mth.lerp(progress, 1.25f, 0.5f);
        for (int i = 0; i < 4; i++) {
            float y = -0.62f + i * 0.36f + Mth.sin(time * 1.4f + i) * 0.02f;
            MeshDraw.torus(pose, vc, y, tight - i * 0.05f,
                    0.1f + 0.01f * Mth.sin(time * 2f + i), COIL, light);
        }
    }

    private static void mouth(PoseStack pose, VertexConsumer vc, int light, float progress, float time) {
        float close = Mth.lerp(progress, 1f, 0.35f);
        MeshDraw.ellipsoid(pose, vc, 0f, 0f, -0.25f, 0.75f * close, 0.55f * close, 0.9f, WALL, light, 0.05f, 0.05f, time);
        MeshDraw.ellipsoid(pose, vc, 0f, 0.30f, -0.35f, 0.55f, 0.20f, 0.65f, MUCOSA, light, 0.09f, 0f, time);
        MeshDraw.ellipsoid(pose, vc, 0f, -0.32f, -0.35f, 0.58f, 0.16f, 0.62f, MUCOSA, light, 0.13f, 0f, time);
        for (int i = 0; i < 14; i++) {
            float angle = -1.4f + i * 0.21f;
            MeshDraw.box(pose, vc, Mth.sin(angle) * 0.5f, -0.20f, -0.62f + Mth.cos(angle) * 0.12f,
                    0.035f, 0.075f, 0.03f, 0xF0F0E8D8, light);
        }
        MeshDraw.torus(pose, vc, 0f, Mth.lerp(progress, 0.55f, 0.16f), 0.09f, WALL_OUT, light);
    }

    private static void throat(PoseStack pose, VertexConsumer vc, int light, float progress, float time) {
        float travel = progress * 3.2f;
        int count = 16;
        float[][] spine = new float[count][3];
        float[] radii = new float[count];
        float wave = (time * 1.6f) % 4f;
        for (int i = 0; i < count; i++) {
            float h = 1.6f - i * 0.34f + travel;
            spine[i] = new float[]{Mth.sin(i * 0.5f + time) * 0.035f, h, Mth.cos(i * 0.4f + time) * 0.035f};
            float squeeze = (float) Math.exp(-Math.pow(h - (1.2f - wave), 2) / 0.09f);
            radii[i] = 0.34f * (1f - 0.5f * squeeze);
        }
        MeshDraw.swept(pose, vc, spine, radii, WALL, light, 14);
        MeshDraw.swept(pose, vc, spine, radii, 0x60FFE0E0, light, 14);
        for (int i = 0; i < count; i += 2)
            MeshDraw.torus(pose, vc, spine[i][1], radii[i] * 1.02f, 0.022f, WALL_OUT, light);
    }

    private static void chamber(PoseStack pose, VertexConsumer vc, int light, float digest, float time) {
        float beat = 1f + 0.03f * (float) Math.pow(Math.max(0, Mth.sin(time * 3.2f)), 6);
        float radius = Mth.lerp(digest, 0.82f, 0.60f) * beat;
        MeshDraw.ellipsoid(pose, vc, 0f, -0.04f, 0f, radius, radius * 0.86f, radius * 1.05f, WALL, light, 0.10f, 0.13f, time);
        MeshDraw.ellipsoid(pose, vc, 0f, -0.04f, 0f, radius * 1.09f, radius * 0.95f, radius * 1.14f, WALL_OUT, light, 0.07f, 0.09f, time + 2f);
        float level = -radius * 0.46f + 0.02f * Mth.sin(time * 1.3f);
        MeshDraw.disc(pose, vc, level, radius * 0.92f, ACID, light, 0.02f, time * 3f);
        MeshDraw.torus(pose, vc, level + 0.01f, radius * 0.9f, 0.022f, 0xA0E8F0C0, light);
        for (int i = 0; i < 9; i++) {
            float ph = (time * 0.45f + i * 0.31f) % 1f;
            float angle = i * 2.1f, rr = 0.16f + 0.14f * Mth.sin(i + time * 0.6f);
            float size = 0.02f * (1f - 0.6f * ph);
            MeshDraw.ellipsoid(pose, vc, Mth.cos(angle) * rr, level + ph * (radius * 0.9f), Mth.sin(angle) * rr,
                    size, size, size, 0x90E8F8D8, light, 0f, 0f, time);
        }
        for (int i = 0; i < 5; i++) {
            float angle = i * 1.3f + time * 0.2f;
            float x = Mth.cos(angle) * radius * 0.55f, z = Mth.sin(angle) * radius * 0.55f;
            MeshDraw.tube(pose, vc, new float[][]{{x, radius * 0.7f, z}, {x * 0.9f, radius * 0.2f, z * 0.9f},
                    {x * 0.8f + 0.03f * Mth.sin(time * 2f + i), -radius * 0.1f, z * 0.8f}}, 0.012f, 0x70FFF0E8, light);
        }
        MeshDraw.torus(pose, vc, radius * 0.74f, 0.11f, 0.035f, 0xF0E8C0A8, light);
        MeshDraw.tube(pose, vc, new float[][]{{0f, radius * 0.78f, 0f}, {0f, radius * 1.2f, 0f}}, 0.10f, 0xF0501820, light);
        MeshDraw.torus(pose, vc, -radius * 0.72f, 0.08f, 0.028f, 0xF0B08870, light);
    }
}
