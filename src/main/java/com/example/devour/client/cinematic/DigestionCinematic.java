package com.example.devour.client.cinematic;

import com.example.devour.client.DevourTextures;
import com.example.devour.client.gui.XrayPanel;
import com.example.devour.client.render.AnatomyMesh;
import com.example.devour.client.render.DissolveMotes;
import com.example.devour.config.DevourConfig;
import com.example.devour.stomach.PreyAnim;
import com.example.devour.stomach.StomachContent;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A letterboxed in-game digestion sequence with a separate animation state. */
public class DigestionCinematic implements IGuiOverlay {
    private static boolean active;
    private static float startTick;
    private static int duration = 240;
    private static ResourceLocation type;
    private static String name = "";
    private static StomachContent scene;
    private static int lastPhase = -1;
    private static int cryIndex;
    private static int lastHeartbeat;

    private static PlayerModel<AbstractClientPlayer> model;
    private static ModelPart bellyCube;
    private static final Map<ResourceLocation, LivingEntity> DUMMIES = new HashMap<>();
    private static final float[] CRY_AT = {0.16f, 0.25f, 0.34f, 0.45f};

    public static void start(ResourceLocation mobType, String mobName) {
        if (!DevourConfig.CINE_ENABLED.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mobType == null) return;
        type = mobType;
        name = mobName == null ? "" : mobName;
        duration = Math.max(60, DevourConfig.CINE_DURATION.get());
        startTick = mc.player.tickCount;
        lastHeartbeat = mc.player.tickCount;
        scene = new StomachContent();
        scene.id = UUID.randomUUID();
        scene.type = mobType;
        scene.name = name;
        scene.mass = 1f;
        lastPhase = -1;
        cryIndex = 0;
        active = true;
    }

    public static void stop() {
        active = false;
        scene = null;
    }

    public static boolean isActive() {
        return active;
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || scene == null) {
            stop();
            return;
        }

        float t = (mc.player.tickCount + partialTick - startTick) / duration;
        if (t >= 1f) {
            play(mc, SoundEvents.PLAYER_BURP, 0.6f, 0.85f);
            stop();
            return;
        }
        float time = (mc.player.tickCount + partialTick) * 0.05f;

        // Advance the standalone scene through the same three visual digestion stages.
        if (t < 0.12f) {
            scene.stage = StomachContent.Stage.TRANSIT;
            scene.tick = (int) (t / 0.12f * 100f);
        } else if (t < 0.60f) {
            scene.stage = StomachContent.Stage.STOMACH;
            scene.tick = (int) ((t - 0.12f) / 0.48f * 100f);
        } else {
            scene.stage = StomachContent.Stage.ABSORB;
            scene.tick = (int) ((t - 0.60f) / 0.40f * 100f);
        }
        scene.length = 100;

        int phase = t < 0.10f ? 0 : t < 0.34f ? 1 : t < 0.58f ? 2 : t < 0.86f ? 3 : 4;
        if (phase != lastPhase) {
            lastPhase = phase;
            onPhase(mc, phase);
        }
        while (cryIndex < CRY_AT.length && t >= CRY_AT[cryIndex]) {
            if (DevourConfig.CINE_CRIES.get()) {
                float fade = 1f - cryIndex / (float) CRY_AT.length;
                play(mc, SoundEvents.PLAYER_HURT, 0.30f * fade + 0.08f, 0.52f - 0.04f * cryIndex);
                play(mc, gurgle(), 0.18f * fade, 0.55f);
            }
            cryIndex++;
        }
        if (mc.player.tickCount - lastHeartbeat >= 38) {
            lastHeartbeat = mc.player.tickCount;
            play(mc, SoundEvents.WARDEN_HEARTBEAT, 0.30f, 0.8f);
        }

        int bar = Math.max(28, Math.round(height * 0.085f));
        graphics.fillGradient(0, 0, width, height, 0x60000000, 0x60000000);
        graphics.fill(0, 0, width, bar, 0xF0000000);
        graphics.fill(0, height - bar, width, height, 0xF0000000);

        graphics.flush();
        renderScene(mc, graphics, width, height, t, time);
        graphics.flush();

        String caption = Component.translatable("gui.devour.cine." + phase, name).getString();
        graphics.drawCenteredString(mc.font, caption, width / 2, height - bar + 12, 0xE8D8C8);
        graphics.drawCenteredString(mc.font, Component.translatable("gui.devour.cine.skip"), width / 2, bar - 12, 0x8A8A8A);
        int lineY = height - bar - 6;
        graphics.fill(width / 2 - 70, lineY, width / 2 + 70, lineY + 2, 0x60FFFFFF);
        graphics.fill(width / 2 - 70, lineY, width / 2 - 70 + Math.round(140 * t), lineY + 2, 0xFFC08A6A);
    }

    private void onPhase(Minecraft mc, int phase) {
        switch (phase) {
            case 0 -> play(mc, SoundEvents.GENERIC_DRINK, 0.7f, 0.6f);
            case 2 -> play(mc, SoundEvents.SLIME_BLOCK_FALL, 0.3f, 0.5f);
            case 3 -> play(mc, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.35f, 0.6f);
            default -> { }
        }
    }

    private SoundEvent gurgle() {
        String path = type == null ? "" : type.getPath();
        return "gluttoness".equals(path) ? SoundEvents.PIGLIN_AMBIENT : SoundEvents.DROWNED_AMBIENT;
    }

    private void play(Minecraft mc, SoundEvent sound, float volume, float pitch) {
        mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                sound, SoundSource.AMBIENT, volume, pitch, false);
    }

    private void renderScene(Minecraft mc, GuiGraphics graphics, int width, int height, float t, float time) {
        if (model == null) model = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
        AbstractClientPlayer player = mc.player;
        model.young = false;
        model.crouching = false;
        model.swimAmount = 0f;
        model.attackTime = 0f;
        model.setupAnim(player, 0f, 0f, 0f, 0f, 0f);
        model.head.xRot = 0f;
        model.head.yRot = 0f;
        model.leftArm.xRot = 0f;
        model.rightArm.xRot = 0f;
        model.leftArm.zRot = 0.05f;
        model.rightArm.zRot = -0.05f;
        model.leftLeg.xRot = 0f;
        model.rightLeg.xRot = 0f;
        model.body.xRot = 0f;
        model.body.yRot = 0f;

        RenderSystem.setShaderLights(new Vector3f(-0.35f, -0.6f, -0.72f), new Vector3f(0.55f, 0.15f, -0.82f));
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        float base = height * 0.19f;
        float pxPerBlock = base + base * 0.28f * Mth.sin(t * Mth.PI);
        float sceneYaw = 12f + t * 46f;
        float full = 0.55f + 0.45f * Mth.sin(Mth.clamp(t, 0f, 1f) * Mth.PI);
        float peristalsis = 0.5f + 0.5f * Mth.sin(time * 2.2f);

        PoseStack pose = graphics.pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;

        pose.pushPose();
        pose.translate(width / 2f, height / 2f + height * 0.02f, 500f);
        pose.scale(pxPerBlock, pxPerBlock, pxPerBlock);
        pose.mulPose(Axis.YP.rotationDegrees(180f + sceneYaw));
        pose.translate(0f, -0.5f, 0f);

        pose.pushPose();
        pose.scale(1f / 16f, 1f / 16f, 1f / 16f);
        VertexConsumer organs = buffers.getBuffer(RenderType.entityTranslucentCull(DevourTextures.white()));
        AnatomyMesh.drawOrgans(pose, organs, light, full, time);
        buffers.endBatch();

        int stageIndex = scene.stage == StomachContent.Stage.TRANSIT ? 0
                : scene.stage == StomachContent.Stage.STOMACH ? 1 : 2;
        float[] position = AnatomyMesh.preyPoint(scene.progress(), stageIndex, full, time);
        PreyAnim.State animation = PreyAnim.computeFresh(scene, time, peristalsis);
        float relativeMass = scene.mass <= 0f ? 0f : scene.currentMass() / scene.mass;
        XrayPanel.drawMobModel(mc, pose, buffers, type,
                position, 0.30f * (0.55f + 0.45f * relativeMass), animation, light, DUMMIES);
        DissolveMotes.render(pose, buffers, position, animation, scene, time, light);
        buffers.endBatch();
        pose.popPose();

        VertexConsumer skin = buffers.getBuffer(RenderType.entityTranslucentCull(player.getSkinTextureLocation()));
        model.body.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.17f);
        model.rightArm.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.17f);
        model.leftArm.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.17f);
        model.rightLeg.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.17f);
        model.leftLeg.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.17f);

        ModelPart belly = bellyCube();
        float sx = 1f + 0.42f * full;
        float sy = 1f + 0.34f * full;
        float sz = 1f + 1.20f * full;
        belly.setPos(0f, 7f, 2f - 2f * sz);
        belly.xScale = sx;
        belly.yScale = sy;
        belly.zScale = sz;
        pose.pushPose();
        model.body.translateAndRotate(pose);
        belly.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.17f);
        pose.popPose();

        buffers.endBatch();
        pose.popPose();
        RenderSystem.disableDepthTest();
    }

    private static ModelPart bellyCube() {
        if (bellyCube == null) {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("b", CubeListBuilder.create().texOffs(16, 16)
                    .addBox(-4f, -4f, -2f, 8f, 8f, 4f), PartPose.ZERO);
            bellyCube = mesh.getRoot().bake(64, 64).getChild("b");
        }
        return bellyCube;
    }
}
