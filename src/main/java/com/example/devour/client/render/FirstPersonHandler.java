package com.example.devour.client.render;

import com.example.devour.DevourMod;
import com.example.devour.capability.DevourCapabilities;
import com.example.devour.client.BellyVisuals;
import com.example.devour.config.DevourConfig;
import com.example.devour.prey.PreyData;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.LightLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DevourMod.MODID, value = Dist.CLIENT)
public final class FirstPersonHandler {
    private static ModelPart belly;
    private static ModelPart belly() {
        if (belly == null) {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("belly", CubeListBuilder.create().texOffs(16,16).addBox(-4f,-4f,-2f,8f,8f,4f), PartPose.ZERO);
            belly = mesh.getRoot().bake(64,64).getChild("belly");
        }
        return belly;
    }
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !mc.options.getCameraType().isFirstPerson()) return;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        float partialTick = event.getPartialTick();
        PreyData prey = mc.player.getCapability(DevourCapabilities.PREY).resolve().orElse(null);
        if (prey != null && prey.active()) {
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                InteriorRenderer.render(pose, buffer, mc.player, prey, partialTick);
                buffer.endBatch();
            }
            event.setCanceled(true);
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        float full = BellyVisuals.get(mc.player, partialTick) * (float)(double)DevourConfig.BELLY_SCALE.get();
        if (full <= 0.02f) return;
        float f=Math.min(full,1.35f), sx=1f+0.42f*f, sy=1f+0.34f*f, sz=1f+1.20f*f;
        ModelPart part=belly(); part.setPos(0f,0f,2f-2f*sz); part.xScale=sx; part.yScale=sy; part.zScale=sz;
        pose.pushPose(); pose.translate(0.0D,-0.50D,-0.26D); float scale=1f/16f; pose.scale(-scale,-scale,scale);
        // EntityRenderDispatcher#getPackedLight is not exposed in Forge 1.20.1.
        // Build the packed light value from the player's current block and sky light.
        int light = LightTexture.pack(
                mc.level.getBrightness(LightLayer.BLOCK, mc.player.blockPosition()),
                mc.level.getBrightness(LightLayer.SKY, mc.player.blockPosition())
        );
        part.render(pose,buffer.getBuffer(RenderType.entityTranslucentCull(mc.player.getSkinTextureLocation())),light,OverlayTexture.NO_OVERLAY,1f,1f,1f,1f);
        pose.popPose(); buffer.endBatch();
    }
}
