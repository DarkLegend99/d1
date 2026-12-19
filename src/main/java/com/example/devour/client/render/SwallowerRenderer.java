package com.example.devour.client.render;

import com.example.devour.DevourMod;
import com.example.devour.entity.AbstractSwallowerEntity;
import com.example.devour.entity.GluttonessEntity;
import com.example.devour.entity.LamiaEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SwallowerRenderer extends MobRenderer<AbstractSwallowerEntity, SwallowerModel<AbstractSwallowerEntity>> {
    private static final ResourceLocation LAMIA = new ResourceLocation(DevourMod.MODID, "textures/entity/lamia.png");
    private static final ResourceLocation NAGA = new ResourceLocation(DevourMod.MODID, "textures/entity/naga.png");
    private static final ResourceLocation GLUTTONESS = new ResourceLocation(DevourMod.MODID, "textures/entity/gluttoness.png");

    public SwallowerRenderer(EntityRendererProvider.Context context) {
        super(context, new SwallowerModel<>(context.bakeLayer(SwallowerModel.LAYER)), 0.6f);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractSwallowerEntity entity) {
        if (entity instanceof LamiaEntity) return LAMIA;
        if (entity instanceof GluttonessEntity) return GLUTTONESS;
        return NAGA;
    }
}
