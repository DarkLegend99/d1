package com.example.devour.client.render;

import com.example.devour.DevourMod;
import com.example.devour.capability.DevourCapabilities;
import com.example.devour.client.BellyVisuals;
import com.example.devour.config.DevourConfig;
import com.example.devour.prey.PreyData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.MeshDefinition;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.CameraType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DevourMod.MODID, value = Dist.CLIENT)
public final class FirstPersonBodyRenderer {
    private static PlayerModel<AbstractClientPlayer> model;
    private static ModelPart belly;
    private FirstPersonBodyRenderer() {}

    private static ModelPart belly() {
        if (belly == null) {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("b",
                    CubeListBuilder.create().texOffs(16, 16).addBox(-4f, -4f, -2f, 8f, 8f, 4f), PartPose.ZERO);
            belly = mesh.getRoot().bake(64, 64).getChild("b");
        }
        return belly;
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui) return;
        if (mc.options.getCameraType() != CameraType.FIRST_PERSON || player.isSpectator() || player.isInvisible()) return;
        PreyData prey = player.getCapability(DevourCapabilities.PREY).resolve().orElse(null);
        if (prey != null && prey.active()) return;

        float partialTick = event.getPartialTick();
        if (model == null) model = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
        float bodyYaw = net.minecraft.util.Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        float headYaw = net.minecraft.util.Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot);
        float pitch = net.minecraft.util.Mth.lerp(partialTick, player.xRotO, player.getXRot());

        model.young = false;
        model.crouching = player.isCrouching();
        model.swimAmount = player.getSwimAmount(partialTick);
        model.attackTime = player.getAttackAnim(partialTick);
        model.setupAnim(player, player.walkAnimation.position(partialTick), player.walkAnimation.speed(partialTick),
                player.tickCount + partialTick, headYaw - bodyYaw, pitch);

        float full = BellyVisuals.get(player, partialTick) * (float) (double) DevourConfig.BELLY_SCALE.get();
        float f = Math.min(full, 1.35f);
        float extra = (float) (double) DevourConfig.FP_BELLY_EXTRA.get();
        float sx = 1f + 0.42f * f;
        float sy = 1f + 0.34f * f;
        float sz = 1f + 1.20f * f + (f > 0.02f ? extra : 0f);
        ModelPart bellyPart = belly();
        bellyPart.setPos(0f, 7f, 2f - 2f * sz);
        bellyPart.xScale = sx;
        bellyPart.yScale = sy;
        bellyPart.zScale = sz;

        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        Vec3 position = player.getPosition(partialTick);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        int light = LightTexture.pack(
                mc.level.getBrightness(LightLayer.BLOCK, player.blockPosition()),
                mc.level.getBrightness(LightLayer.SKY, player.blockPosition()));
        int overlay = OverlayTexture.NO_OVERLAY;
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        pose.translate(position.x, position.y, position.z);
        pose.mulPose(Axis.YP.rotationDegrees(180f - bodyYaw));
        pose.scale(-1f, -1f, 1f);
        pose.scale(0.9375f, 0.9375f, 0.9375f);
        pose.translate(0f, -1.5001f, 0f);

        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(player.getSkinTextureLocation()));
        model.body.render(pose, vc, light, overlay, 1f, 1f, 1f, 1f);
        model.rightLeg.render(pose, vc, light, overlay, 1f, 1f, 1f, 1f);
        model.leftLeg.render(pose, vc, light, overlay, 1f, 1f, 1f, 1f);
        if (f > 0.02f) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            bellyPart.render(pose, vc, light, overlay, 1f, 1f, 1f, 1f);
            var stomach = player.getCapability(DevourCapabilities.STOMACH).resolve().orElse(null);
            if (stomach != null) BellyKicks.render(pose, vc, light, overlay, stomach.contents(), full,
                    (player.tickCount + partialTick) * 0.05f, sz);
            pose.popPose();
        }
        pose.popPose();
        buffers.endBatch();
    }
}
