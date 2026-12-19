package com.example.devour.client.gui;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.client.cinematic.DigestionCinematic;
import com.example.devour.client.BellyVisuals;
import com.example.devour.client.DevourTextures;
import com.example.devour.client.render.AnatomyMesh;
import com.example.devour.client.render.BellyKicks;
import com.example.devour.client.render.DissolveMotes;
import com.example.devour.client.render.MeshDraw;
import com.example.devour.stomach.PreyAnim;
import com.example.devour.stomach.StomachContent;
import com.example.devour.stomach.StomachData;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class XrayPanel implements IGuiOverlay {
    public enum Mode { AUTO, ALWAYS, OFF }
    public static Mode mode = Mode.AUTO;
    public static float yaw = 0f;
    public static boolean spin = true;

    private static final int WIDTH = 132, HEIGHT = 250;
    private static final float PX_PER_BLOCK = 72f;
    private PlayerModel<AbstractClientPlayer> model;
    private ModelPart bellyCube;
    private final Map<net.minecraft.resources.ResourceLocation, LivingEntity> dummies = new HashMap<>();

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        if (DigestionCinematic.isActive()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.level == null || mode == Mode.OFF) return;
        StomachData stomach = mc.player.getCapability(DevourCapabilities.STOMACH).resolve().orElse(null);
        if (stomach == null || (mode == Mode.AUTO && stomach.contents().isEmpty())) return;

        Font font = mc.font;
        int x = 8, y = (screenHeight - HEIGHT) / 2;
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xD00A0A11);
        graphics.fill(x, y, x + WIDTH, y + 1, 0xFF3A4A63);
        graphics.fill(x, y + HEIGHT - 1, x + WIDTH, y + HEIGHT, 0xFF3A4A63);
        graphics.drawString(font, Component.translatable("gui.devour.xray"), x + 6, y + 5, 0x9FD8FF, false);

        float full = Mth.clamp(BellyVisuals.get(mc.player, partialTick), 0f, 1.35f);
        float time = (mc.player.tickCount + partialTick) * 0.05f;
        if (spin) yaw += 0.35f;
        graphics.flush();
        render3d(graphics, mc, x + WIDTH / 2f, y + 108, time, full, stomach.contents(), partialTick);
        graphics.flush();

        int barY = y + 200;
        graphics.fill(x + 6, barY, x + WIDTH - 6, barY + 6, 0xFF202028);
        float fraction = Math.min(1f, full);
        graphics.fill(x + 6, barY, x + 6 + Math.round((WIDTH - 12) * fraction), barY + 6,
                fraction < 0.6f ? 0xFF6FCF6F : fraction < 0.9f ? 0xFFE0B040 : 0xFFE06040);
        graphics.drawString(font, Component.translatable("gui.devour.fullness", Math.round(full * 100)), x + 6, barY + 9, 0xAAAAAA, false);
        List<StomachContent> list = stomach.contents();
        for (int i = 0; i < Math.min(2, list.size()); i++) {
            StomachContent content = list.get(list.size() - 1 - i);
            String stage = Component.translatable("gui.devour.stage." + content.stage.name().toLowerCase()).getString();
            graphics.drawString(font, font.plainSubstrByWidth(content.name, 58), x + 6, y + 220 + i * 10, 0xDDDDDD, false);
            graphics.drawString(font, stage + " " + Math.round(content.progress() * 100) + "%", x + 70, y + 220 + i * 10, 0x88CCEE, false);
        }
        graphics.drawString(font, Component.translatable("gui.devour.xray_hint"), x + 6, y + HEIGHT - 11, 0x666677, false);
    }

    private void render3d(GuiGraphics graphics, Minecraft mc, float cx, float cy,
                          float time, float full, List<StomachContent> contents, float partialTick) {
        if (model == null) model = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
        AbstractClientPlayer player = mc.player;
        model.young = false;
        model.crouching = false;
        model.swimAmount = 0f;
        model.attackTime = 0f;
        model.setupAnim(player, 0f, 0f, 0f, 0f, 0f);
        model.head.xRot = 0f; model.head.yRot = 0f;
        model.leftArm.xRot = 0f; model.rightArm.xRot = 0f;
        model.leftArm.zRot = 0.05f; model.rightArm.zRot = -0.05f;
        model.leftLeg.xRot = 0f; model.rightLeg.xRot = 0f;
        model.body.xRot = 0f; model.body.yRot = 0f;

        RenderSystem.setShaderLights(new Vector3f(-0.35f, -0.6f, -0.72f), new Vector3f(0.55f, 0.15f, -0.82f));
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        PoseStack pose = graphics.pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;
        float peristalsis = 0.5f + 0.5f * Mth.sin(time * 2.2f);

        pose.pushPose();
        pose.translate(cx, cy, 400f);
        pose.scale(PX_PER_BLOCK, PX_PER_BLOCK, PX_PER_BLOCK);
        pose.mulPose(Axis.YP.rotationDegrees(180f + yaw));
        pose.translate(0f, -0.5f, 0f);

        // The procedural anatomy and creature positions are expressed in model pixels.
        pose.pushPose();
        pose.scale(1f / 16f, 1f / 16f, 1f / 16f);
        VertexConsumer organs = buffers.getBuffer(RenderType.entityTranslucentCull(DevourTextures.white()));
        AnatomyMesh.drawOrgans(pose, organs, light, full, time);
        buffers.endBatch();

        for (StomachContent content : contents) {
            int stageIndex = content.stage == StomachContent.Stage.TRANSIT ? 0
                    : content.stage == StomachContent.Stage.STOMACH ? 1 : 2;
            float[] position = AnatomyMesh.preyPoint(content.progress(), stageIndex, full, time);
            float relativeMass = content.mass <= 0f ? 0f : content.currentMass() / content.mass;
            float sizeFactor = (0.14f + 0.13f * Math.min(1.4f, content.mass)) * (0.45f + 0.55f * relativeMass);
            drawPrey(mc, pose, buffers, content, position, sizeFactor, light, time, peristalsis);
        }
        buffers.endBatch();
        pose.popPose();

        VertexConsumer skin = buffers.getBuffer(RenderType.entityTranslucentCull(player.getSkinTextureLocation()));
        model.body.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.22f);
        model.rightArm.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.22f);
        model.leftArm.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.22f);
        model.rightLeg.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.22f);
        model.leftLeg.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.22f);

        float sx = 1f + 0.42f * full, sy = 1f + 0.34f * full, sz = 1f + 1.20f * full;
        ModelPart belly = bellyCube();
        belly.setPos(0f, 7f, 2f - 2f * sz);
        belly.xScale = sx; belly.yScale = sy; belly.zScale = sz;
        pose.pushPose();
        model.body.translateAndRotate(pose);
        belly.render(pose, skin, light, overlay, 0.72f, 0.85f, 1f, 0.22f);
        BellyKicks.render(pose, skin, light, overlay, contents, full, time, sz);
        pose.popPose();

        buffers.endBatch();
        pose.popPose();
        RenderSystem.disableDepthTest();
    }

    private void drawPrey(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers,
                          StomachContent content, float[] position, float sizeFactor,
                          int light, float time, float peristalsis) {
        PreyAnim.State animation = PreyAnim.compute(content, time, peristalsis);
        drawMobModel(mc, pose, buffers, content.type, position, sizeFactor, animation, light, dummies);
        DissolveMotes.render(pose, buffers, position, animation, content, time, light);
    }

    /** Shared mob renderer used by the x-ray preview and the cinematic. */
    public static void drawMobModel(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers,
                                    net.minecraft.resources.ResourceLocation type, float[] position,
                                    float sizeFactor, PreyAnim.State animation, int light,
                                    Map<net.minecraft.resources.ResourceLocation, LivingEntity> cache) {
        LivingEntity dummy = cache.computeIfAbsent(type, id -> {
            EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            Entity entity = entityType == null ? null : entityType.create(mc.level);
            return entity instanceof LivingEntity living ? living : null;
        });
        if (dummy == null) {
            VertexConsumer fallback = buffers.getBuffer(RenderType.entityTranslucentCull(DevourTextures.white()));
            MeshDraw.ellipsoid(pose, fallback, position[0] + animation.jx, position[1] + animation.jy,
                    position[2] + animation.jz, 1.2f * animation.sx, 1.2f * animation.sy,
                    1.2f * animation.sz, 0xC080C080, light, 0.06f, 0f, 0f);
            return;
        }

        EntityRenderer<? super LivingEntity> renderer = mc.getEntityRenderDispatcher().getRenderer(dummy);
        if (!(renderer instanceof LivingEntityRenderer<?, ?> rawRenderer)) return;
        @SuppressWarnings("unchecked")
        LivingEntityRenderer<LivingEntity, EntityModel<LivingEntity>> livingRenderer =
                (LivingEntityRenderer<LivingEntity, EntityModel<LivingEntity>>) (LivingEntityRenderer<?, ?>) rawRenderer;
        EntityModel<LivingEntity> entityModel = livingRenderer.getModel();

        dummy.tickCount = 0;
        dummy.setYRot(animation.yaw);
        dummy.yBodyRot = animation.yaw;
        dummy.yHeadRot = animation.yaw + animation.headYaw;
        dummy.setXRot(animation.headPitch);

        pose.pushPose();
        pose.translate(position[0] + animation.jx, position[1] + animation.jy, position[2] + animation.jz);
        pose.mulPose(Axis.ZP.rotationDegrees(animation.roll));
        pose.mulPose(Axis.XP.rotationDegrees(animation.pitch));
        float scale = 16f * sizeFactor;
        pose.scale(scale * animation.sx, scale * animation.sy, scale * animation.sz);
        pose.mulPose(Axis.YP.rotationDegrees(animation.yaw));
        pose.translate(0f, -1.5f, 0f);
        entityModel.setupAnim(dummy, animation.limbSwing, animation.limbAmount, animation.ageTicks,
                animation.headYaw, animation.headPitch);
        entityModel.renderToBuffer(pose,
                buffers.getBuffer(RenderType.entityTranslucentCull(livingRenderer.getTextureLocation(dummy))),
                light, OverlayTexture.NO_OVERLAY, animation.tintR, animation.tintG, animation.tintB, animation.alpha);
        pose.popPose();
    }

    private ModelPart bellyCube() {
        if (bellyCube == null) {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("b", CubeListBuilder.create().texOffs(16, 16)
                    .addBox(-4f, -4f, -2f, 8f, 8f, 4f), PartPose.ZERO);
            bellyCube = mesh.getRoot().bake(64, 64).getChild("b");
        }
        return bellyCube;
    }
}
