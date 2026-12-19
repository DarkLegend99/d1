package com.example.devour.client;

import com.example.devour.DevourMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public final class DevourTextures {
    public static final ResourceLocation WHITE = new ResourceLocation(DevourMod.MODID, "dynamic/white");
    private static boolean whiteReady;

    private DevourTextures() {}

    public static ResourceLocation white() {
        if (!whiteReady) {
            NativeImage image = new NativeImage(1, 1, false);
            image.setPixelRGBA(0, 0, 0xFFFFFFFF);
            Minecraft.getInstance().getTextureManager().register(WHITE, new DynamicTexture(image));
            whiteReady = true;
        }
        return WHITE;
    }
}
