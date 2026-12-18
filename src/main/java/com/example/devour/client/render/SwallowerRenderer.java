package com.example.devour.client.render;

import com.example.devour.client.DevourTextures;
import com.example.devour.entity.AbstractSwallowerEntity;
import com.example.devour.entity.GluttonessEntity;
import com.example.devour.entity.LamiaEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SwallowerRenderer extends MobRenderer<AbstractSwallowerEntity,SwallowerModel<AbstractSwallowerEntity>> {
    public SwallowerRenderer(EntityRendererProvider.Context context){super(context,new SwallowerModel<>(context.bakeLayer(SwallowerModel.LAYER)),0.6f);}
    @Override public ResourceLocation getTextureLocation(AbstractSwallowerEntity entity){
        if(entity instanceof LamiaEntity)return DevourTextures.skin("lamia",0xFF2B2340,0xFF6A3F86,0xFFE8C39E,0xFF3E7F63);
        if(entity instanceof GluttonessEntity)return DevourTextures.skin("gluttoness",0xFF5A3A22,0xFFB05A3C,0xFFF0CBA8,0xFF4A3A55);
        return DevourTextures.skin("naga",0xFF123A44,0xFF2E7F8C,0xFFE3C6A6,0xFF2A6E7A);
    }
}
