package com.example.devour.client.render;

import com.example.devour.DevourMod;
import com.example.devour.capability.DevourCapabilities;
import com.example.devour.client.DevourTextures;
import com.example.devour.entity.AbstractSwallowerEntity;
import com.example.devour.prey.PreyData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DevourMod.MODID, value = Dist.CLIENT)
public final class InteriorRenderer {
    private InteriorRenderer() {}

    private record Profile(int wall, int shell, int mucosa, int acid, int foam, int vessel,
                           float aspectY, float aspectZ, float rugae, float acidLevel, float waveSpeed) {}

    private static final Profile DEFAULT = new Profile(0xFFA8404E, 0xFF5E1A24, 0xFFD07080,
            0xE08CC060, 0xC0E8F0C0, 0xC07A1E24, 0.86f, 1.05f, 0.11f, 0.46f, 1.00f);
    private static final Profile LAMIA = new Profile(0xFF9E3A52, 0xFF4E1420, 0xFFC46A78,
            0xE0A8C858, 0xC0EAF6B8, 0xC06E1A2A, 0.78f, 1.18f, 0.14f, 0.42f, 1.25f);
    private static final Profile NAGA = new Profile(0xFF8E4A5E, 0xFF40161E, 0xFFBE7C88,
            0xE070C0A8, 0xC0D8F6E8, 0xC05E2030, 0.92f, 1.02f, 0.09f, 0.52f, 0.85f);
    private static final Profile GLUT = new Profile(0xFFB04848, 0xFF601C22, 0xFFD88080,
            0xE0C8B048, 0xC0F6ECC0, 0xC0802020, 1.02f, 0.98f, 0.16f, 0.36f, 0.70f);

    private static Profile profileFor(Entity entity) {
        if (entity == null) return DEFAULT;
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id == null || !DevourMod.MODID.equals(id.getNamespace())) return DEFAULT;
        return switch (id.getPath()) {
            case "lamia" -> LAMIA;
            case "naga" -> NAGA;
            case "gluttoness" -> GLUT;
            default -> DEFAULT;
        };
    }

    @SubscribeEvent
    public static void hideHands(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PreyData data = mc.player.getCapability(DevourCapabilities.PREY).resolve().orElse(null);
        if (data != null && data.active() && data.phase >= PreyData.MOUTH) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void hidePredator(RenderLivingEvent.Pre<?, ?> event) {
        if (!(event.getEntity() instanceof AbstractSwallowerEntity mob)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.getCameraType() != CameraType.FIRST_PERSON) return;
        PreyData data = mc.player.getCapability(DevourCapabilities.PREY).resolve().orElse(null);
        if (data == null || !data.active() || data.phase < PreyData.MOUTH) return;
        if (mob.getId() == data.predatorId) event.setCanceled(true);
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
        Entity predator = mc.level.getEntity(data.predatorId);
        float yaw = predator == null ? mc.player.getYRot() : predator.getYRot();
        Profile profile = profileFor(predator);

        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(DevourTextures.white()));
        int light = LightTexture.FULL_BRIGHT;

        // RenderLevelStageEvent's pose stack is already camera-relative.
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180f - yaw));
        float jostle = predator == null ? 0f : (float) predator.getDeltaMovement().horizontalDistance();
        pose.translate(
                Mth.sin(time * 1.7f) * 0.010f + Mth.sin(time * 9.1f) * jostle * 0.06f,
                Mth.sin(time * 2.3f) * 0.008f + Mth.sin(time * 11.3f) * jostle * 0.05f,
                0f);

        switch (data.phase) {
            case PreyData.GRAB -> coils(pose, vc, light, progress, time);
            case PreyData.MOUTH -> mouth(pose, vc, light, progress, time, profile);
            case PreyData.THROAT -> throat(pose, vc, light, progress, time, profile);
            case PreyData.STOMACH -> chamber(pose, vc, light, data.digest, time, profile);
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
                    0.1f + 0.012f * Mth.sin(time * 2f + i), 0xFF3E7F63, light);
            MeshDraw.torus(pose, vc, y + 0.05f, tight - i * 0.05f, 0.03f, 0x40C8F0D8, light);
        }
    }

    private static void mouth(PoseStack pose, VertexConsumer vc, int light, float progress, float time, Profile profile) {
        float close = Mth.lerp(progress, 1f, 0.32f);
        MeshDraw.membrane(pose, vc, 0f, 0f, -0.25f, 0.76f * close, 0.56f * close, 0.92f,
                profile.wall(), light, 0.06f, 0.05f, (time * 1.2f) % 3.2f, 10, 18);

        // Tongue and small papillae.
        MeshDraw.ellipsoid(pose, vc, 0f, 0.30f, -0.35f, 0.55f, 0.20f, 0.66f,
                profile.mucosa(), light, 0.10f, 0f, time);
        for (int i = 0; i < 10; i++) {
            float angle = -0.9f + i * 0.2f;
            MeshDraw.box(pose, vc, Mth.sin(angle) * 0.34f, 0.19f, -0.34f + Mth.cos(angle) * 0.30f,
                    0.018f, 0.012f, 0.018f, 0xFFE09098, light);
        }

        // Palate and transverse folds.
        MeshDraw.ellipsoid(pose, vc, 0f, -0.33f, -0.35f, 0.58f, 0.16f, 0.63f,
                profile.mucosa(), light, 0.12f, 0f, time);
        for (int i = 0; i < 5; i++) {
            MeshDraw.torusArc(pose, vc, -0.27f, 0.40f - i * 0.03f, 0.016f,
                    -1.1f + i * 0.06f, 1.1f - i * 0.06f, 0xFFB85A66, light);
        }

        // Upper and lower teeth.
        for (int i = 0; i < 16; i++) {
            float angle = -1.45f + i * 0.19f;
            MeshDraw.box(pose, vc, Mth.sin(angle) * 0.5f, -0.19f, -0.62f + Mth.cos(angle) * 0.12f,
                    0.032f, 0.072f, 0.028f, 0xFFF4ECE0, light);
            MeshDraw.box(pose, vc, Mth.sin(angle) * 0.5f, 0.20f, -0.62f + Mth.cos(angle) * 0.12f,
                    0.030f, 0.060f, 0.026f, 0xFFF4ECE0, light);
        }

        MeshDraw.ellipsoid(pose, vc, 0f, -0.20f, 0.28f, 0.045f, 0.10f, 0.045f,
                profile.mucosa(), light, 0f, 0f, time);
        MeshDraw.torus(pose, vc, 0f, Mth.lerp(progress, 0.55f, 0.14f), 0.09f, profile.shell(), light);
    }

    private static void throat(PoseStack pose, VertexConsumer vc, int light, float progress, float time, Profile profile) {
        float travel = progress * 3.4f;
        int count = 18;
        float[][] spine = new float[count][3];
        float[] radii = new float[count];
        float wave1 = (time * 1.9f * profile.waveSpeed()) % 4.2f;
        float wave2 = (time * 1.9f * profile.waveSpeed() + 2.1f) % 4.2f;

        for (int i = 0; i < count; i++) {
            float h = 1.7f - i * 0.32f + travel;
            spine[i] = new float[]{Mth.sin(i * 0.5f + time) * 0.03f, h, Mth.cos(i * 0.4f + time) * 0.03f};
            float squeeze1 = (float) Math.exp(-Math.pow(h - (1.3f - wave1), 2) / 0.07f);
            float squeeze2 = (float) Math.exp(-Math.pow(h - (1.3f - wave2), 2) / 0.10f);
            radii[i] = 0.33f * (1f - 0.52f * squeeze1 - 0.28f * squeeze2)
                    * (1f + 0.03f * Mth.sin(i * 1.7f + time * 2f));
        }

        MeshDraw.swept(pose, vc, spine, radii, profile.wall(), light, 16);
        MeshDraw.swept(pose, vc, spine, radii, 0x30FFE8E0, light, 16);
        for (int i = 0; i < count; i += 2) {
            MeshDraw.torus(pose, vc, spine[i][1], radii[i] * 1.01f, 0.020f, profile.shell(), light);
            float angle = i * 1.3f + time * 0.4f;
            MeshDraw.box(pose, vc, spine[i][0] + Mth.cos(angle) * radii[i] * 0.88f, spine[i][1],
                    spine[i][2] + Mth.sin(angle) * radii[i] * 0.88f,
                    0.014f, 0.020f, 0.014f, 0x80FFF4EC, light);
        }
        MeshDraw.disc(pose, vc, -2.0f + travel, 0.13f, 0x60FFE0D0, light, 0.01f, time * 3f);
    }

    private static void chamber(PoseStack pose, VertexConsumer vc, int light, float digest, float time, Profile profile) {
        float beat = 1f + 0.035f * (float) Math.pow(Math.max(0f, Mth.sin(time * 3.1f)), 6);
        float breathe = 1f + 0.020f * Mth.sin(time * 0.8f);
        float radius = Mth.lerp(digest, 0.86f, 0.62f) * beat * breathe;
        float ry = radius * profile.aspectY();
        float rz = radius * profile.aspectZ();
        float wavePos = (time * profile.waveSpeed()) % 3.4f;
        float level = -ry * profile.acidLevel() + 0.018f * Mth.sin(time * 1.3f);

        // Outer shell to avoid gaps behind the moving membrane.
        MeshDraw.membrane(pose, vc, 0f, -0.04f, 0f, radius * 1.12f, ry * 1.10f, rz * 1.12f,
                profile.shell(), light, profile.rugae() * 0.4f, 0.05f, wavePos + 0.6f, 8, 14);
        // Folded inner mucosa with two travelling contraction waves.
        MeshDraw.membrane(pose, vc, 0f, -0.04f, 0f, radius, ry, rz,
                profile.wall(), light, profile.rugae(), 0.14f, wavePos, 12, 22);
        // Thin moist film over the inner wall.
        MeshDraw.membrane(pose, vc, 0f, -0.04f, 0f, radius * 0.995f, ry * 0.995f, rz * 0.995f,
                0x26FFE8E0, light, profile.rugae() * 0.8f, 0.10f, wavePos + 1.6f, 8, 14);

        // Fine vessels beneath the mucosa.
        for (int i = 0; i < 7; i++) {
            float base = i * 0.897f + 0.3f;
            float[][] trunk = new float[7][3];
            for (int j = 0; j < 7; j++) {
                float t = 0.35f + j * 0.32f;
                float angle = base + 0.16f * Mth.sin(j * 1.1f + i);
                trunk[j] = new float[]{radius * 0.93f * Mth.sin(t) * Mth.cos(angle),
                        -0.04f + ry * 0.93f * Mth.cos(t),
                        rz * 0.93f * Mth.sin(t) * Mth.sin(angle)};
            }
            MeshDraw.tube(pose, vc, trunk, 0.011f, profile.vessel(), light);
            float[][] branch = {trunk[2], mid(trunk[2], trunk[3], 0.35f, 0.10f), mid(trunk[3], trunk[4], 0.6f, 0.16f)};
            MeshDraw.tube(pose, vc, branch, 0.007f, profile.vessel(), light);
        }

        // Visible muscular ridges moving with the contraction.
        for (int i = 0; i < 3; i++) {
            float t = Mth.clamp(wavePos - i * 1.15f, 0.15f, 3.0f);
            float y = -0.04f + ry * Mth.cos(t);
            float ringRadius = radius * Mth.sin(t) * (1f - 0.14f);
            if (ringRadius > 0.05f) MeshDraw.torus(pose, vc, y, ringRadius, 0.026f, profile.shell(), light);
        }

        // Mucosal strands.
        for (int i = 0; i < 5; i++) {
            float angle = i * 1.3f + time * 0.2f;
            float x = Mth.cos(angle) * radius * 0.5f;
            float z = Mth.sin(angle) * radius * 0.5f;
            MeshDraw.tube(pose, vc, new float[][]{{x, ry * 0.72f, z},
                    {x * 0.9f, ry * 0.2f, z * 0.9f},
                    {x * 0.8f + 0.03f * Mth.sin(time * 2f + i), level + 0.05f, z * 0.8f}},
                    0.010f, 0x70FFF0E8, light);
        }

        // Liquid surface, meniscus, foam and a soft acid-coloured glow.
        MeshDraw.disc(pose, vc, level, radius * 0.94f, profile.acid(), light, 0.022f, time * 3f);
        MeshDraw.ellipsoid(pose, vc, 0f, level - 0.03f, 0f, radius * 0.94f, 0.06f, rz * 0.94f,
                profile.acid(), light, 0.02f, 0f, time * 1.4f);
        MeshDraw.torus(pose, vc, level + 0.012f, radius * 0.92f, 0.020f, profile.foam(), light);
        MeshDraw.ellipsoid(pose, vc, 0f, level + 0.10f, 0f, radius * 0.70f, 0.10f, rz * 0.70f,
                0x22D8FF98, light, 0.05f, 0f, time * 2f);

        // Rising bubbles.
        for (int i = 0; i < 12; i++) {
            float phase = (time * 0.5f + i * 0.271f) % 1f;
            float angle = i * 2.1f;
            float rr = 0.14f + 0.16f * Mth.sin(i + time * 0.6f);
            float size = 0.022f * (1f - 0.55f * phase);
            MeshDraw.box(pose, vc, Mth.cos(angle) * rr, level + phase * (ry * 0.95f), Mth.sin(angle) * rr,
                    size, size, size, 0x90E8F8D8, light);
        }

        // Small drifting chyme fragments.
        for (int i = 0; i < 7; i++) {
            float angle = time * 0.35f + i * 0.9f;
            float rr = radius * (0.28f + 0.22f * Mth.sin(i * 1.7f));
            MeshDraw.box(pose, vc, Mth.cos(angle) * rr, level + 0.05f + 0.04f * Mth.sin(time + i),
                    Mth.sin(angle) * rr, 0.030f, 0.020f, 0.030f, 0xB0C8A860, light);
        }

        // Cardia and oesophagus.
        float cardia = 0.105f + 0.022f * Mth.sin(time * 1.1f);
        MeshDraw.torus(pose, vc, ry * 0.76f, cardia, 0.032f, 0xF0E8C0A8, light);
        MeshDraw.tube(pose, vc, new float[][]{{0f, ry * 0.80f, 0f}, {0f, ry * 1.25f, 0f}},
                cardia * 0.85f, 0xF0381018, light);

        // Pyloric ring with a gentle periodic opening.
        float pylorus = 0.055f + 0.030f * (float) Math.pow(Math.max(0f, Mth.sin(time * 0.45f)), 8);
        MeshDraw.torus(pose, vc, -ry * 0.80f, pylorus, 0.026f, 0xF0B08870, light);

        // Soft shading over the upper vault.
        MeshDraw.ellipsoid(pose, vc, 0f, ry * 0.55f, 0f, radius * 0.80f, ry * 0.34f, rz * 0.80f,
                0x30200810, light, 0.04f, 0f, time);
    }

    private static float[] mid(float[] a, float[] b, float t, float offset) {
        return new float[]{Mth.lerp(t, a[0], b[0]) + offset,
                Mth.lerp(t, a[1], b[1]),
                Mth.lerp(t, a[2], b[2]) + offset * 0.5f};
    }
}
