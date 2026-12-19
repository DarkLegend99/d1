package com.example.devour.client.render;

import com.example.devour.client.BellyVisuals;
import com.example.devour.capability.DevourCapabilities;
import com.example.devour.stomach.StomachData;
import com.example.devour.config.DevourConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class BellyLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final ModelPart belly;
    public BellyLayer(LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("belly",
                CubeListBuilder.create().texOffs(16, 16).addBox(-4f, -4f, -2f, 8f, 8f, 4f), PartPose.ZERO);
        this.belly = mesh.getRoot().bake(64, 64).getChild("belly");
    }
    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || player.isSpectator()) return;
        float full = BellyVisuals.get(player, partialTick) * (float) (double) DevourConfig.BELLY_SCALE.get();
        if (full <= 0.01f) return;
        float f = Math.min(full, 1.35f);
        float sx = 1f + 0.42f * f, sy = 1f + 0.34f * f, sz = 1f + 1.20f * f;
        pose.pushPose();
        this.getParentModel().body.translateAndRotate(pose);
        belly.setPos(0f, 8f, 2f - 2f * sz);
        belly.xScale = sx; belly.yScale = sy; belly.zScale = sz;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentCull(player.getSkinTextureLocation()));
        belly.render(pose, vc, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
        StomachData stomach = player.getCapability(DevourCapabilities.STOMACH).resolve().orElse(null);
        if (stomach != null) BellyKicks.render(pose, vc, light, OverlayTexture.NO_OVERLAY,
                stomach.contents(), full, (player.tickCount + partialTick) * 0.05f, sz);
        pose.popPose();
    }
}
