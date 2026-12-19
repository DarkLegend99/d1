package com.example.devour.client;

import com.example.devour.DevourMod;
import com.example.devour.client.cinematic.DigestionCinematic;
import com.example.devour.client.gui.InsideOverlay;
import com.example.devour.client.gui.XrayPanel;
import com.example.devour.client.render.BellyLayer;
import com.example.devour.client.render.SwallowerModel;
import com.example.devour.client.render.SwallowerRenderer;
import com.example.devour.entity.ModEntities;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = DevourMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DevourClient {
    public static final KeyMapping SWALLOW = new KeyMapping("key.devour.swallow", GLFW.GLFW_KEY_V, "key.categories.devour");
    public static final KeyMapping SPIT = new KeyMapping("key.devour.spit", GLFW.GLFW_KEY_G, "key.categories.devour");
    public static final KeyMapping OVERLAY = new KeyMapping("key.devour.overlay", GLFW.GLFW_KEY_H, "key.categories.devour");
    public static final KeyMapping STRUGGLE = new KeyMapping("key.devour.struggle", GLFW.GLFW_KEY_R, "key.categories.devour");
    public static final KeyMapping ROT_L = new KeyMapping("key.devour.xray_left", GLFW.GLFW_KEY_LEFT_BRACKET, "key.categories.devour");
    public static final KeyMapping ROT_R = new KeyMapping("key.devour.xray_right", GLFW.GLFW_KEY_RIGHT_BRACKET, "key.categories.devour");

    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) {
        event.register(SWALLOW); event.register(SPIT); event.register(OVERLAY);
        event.register(STRUGGLE); event.register(ROT_L); event.register(ROT_R);
    }
    @SubscribeEvent public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("xray", new XrayPanel());
        event.registerAboveAll("inside", new InsideOverlay());
        event.registerAboveAll("digestion_cinematic", new DigestionCinematic());
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.LAMIA.get(), SwallowerRenderer::new);
        event.registerEntityRenderer(ModEntities.NAGA.get(), SwallowerRenderer::new);
        event.registerEntityRenderer(ModEntities.GLUTTONESS.get(), SwallowerRenderer::new);
    }
    @SubscribeEvent public static void layerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SwallowerModel.LAYER, SwallowerModel::createBodyLayer);
    }
    @SubscribeEvent public static void playerLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer = event.getSkin(skin);
            if (renderer != null) renderer.addLayer(new BellyLayer(renderer));
        }
    }
}
