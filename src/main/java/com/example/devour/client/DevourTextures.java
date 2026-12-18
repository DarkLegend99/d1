package com.example.devour.client;

import com.example.devour.DevourMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public final class DevourTextures {
    public static final ResourceLocation WHITE = new ResourceLocation(DevourMod.MODID, "dynamic/white");
    private static boolean whiteReady;
    private static final Map<String, ResourceLocation> SKINS = new HashMap<>();
    public static ResourceLocation white() {
        if (!whiteReady) {
            NativeImage image = new NativeImage(1, 1, false); image.setPixelRGBA(0, 0, 0xFFFFFFFF);
            Minecraft.getInstance().getTextureManager().register(WHITE, new DynamicTexture(image)); whiteReady = true;
        }
        return WHITE;
    }
    public static ResourceLocation skin(String key, int hair, int cloth, int skin, int tail) {
        return SKINS.computeIfAbsent(key, k -> {
            NativeImage image = new NativeImage(64, 64, true);
            fill(image, 0, 0, 64, 64, 0x00000000);
            fill(image, 0, 0, 32, 16, hair); fill(image, 0, 8, 32, 8, skin);
            fill(image, 32, 0, 32, 16, hair); fill(image, 16, 16, 24, 16, cloth);
            fill(image, 40, 16, 16, 16, skin); fill(image, 32, 48, 16, 16, skin);
            fill(image, 0, 16, 16, 16, tail); fill(image, 16, 48, 16, 16, tail);
            fill(image, 0, 32, 64, 16, tail);
            fill(image, 9, 12, 2, 1, 0xFF201820); fill(image, 13, 12, 2, 1, 0xFF201820);
            Random random = new Random(k.hashCode());
            for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
                int pixel = image.getPixelRGBA(x, y); if ((pixel >>> 24) == 0) continue;
                int delta = random.nextInt(13) - 6;
                int r = clamp((pixel & 255) + delta), g = clamp(((pixel >>> 8) & 255) + delta), b = clamp(((pixel >>> 16) & 255) + delta);
                image.setPixelRGBA(x, y, (pixel & 0xFF000000) | (b << 16) | (g << 8) | r);
            }
            ResourceLocation location = new ResourceLocation(DevourMod.MODID, "dynamic/skin_" + k);
            Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(image));
            return location;
        });
    }
    private static int clamp(int value) { return Math.max(0, Math.min(255, value)); }
    private static void fill(NativeImage image, int x, int y, int width, int height, int argb) {
        int a = (argb >>> 24) & 255, r = (argb >>> 16) & 255, g = (argb >>> 8) & 255, b = argb & 255;
        int abgr = (a << 24) | (b << 16) | (g << 8) | r;
        for (int yy = y; yy < y + height; yy++) for (int xx = x; xx < x + width; xx++) image.setPixelRGBA(xx, yy, abgr);
    }
}
