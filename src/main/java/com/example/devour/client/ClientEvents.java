package com.example.devour.client;

import com.example.devour.DevourMod;
import com.example.devour.client.gui.XrayPanel;
import com.example.devour.config.DevourConfig;
import com.example.devour.logic.SwallowHandler;
import com.example.devour.network.DevourNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=DevourMod.MODID,value=Dist.CLIENT)
public final class ClientEvents {
    @SubscribeEvent public static void clientTick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;Minecraft mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
        BellyVisuals.tick(mc);
        while(DevourClient.SWALLOW.consumeClick()){
            LivingEntity target=SwallowHandler.findTarget(mc.player,DevourConfig.SWALLOW_RANGE.get());
            if(target!=null)DevourNetwork.CHANNEL.sendToServer(new DevourNetwork.SwallowPacket(target.getId()));
            else mc.player.displayClientMessage(Component.translatable("msg.devour.no_target"),true);
        }
        while(DevourClient.SPIT.consumeClick())DevourNetwork.CHANNEL.sendToServer(new DevourNetwork.SpitPacket());
        while(DevourClient.OVERLAY.consumeClick()){
            XrayPanel.mode=XrayPanel.Mode.values()[(XrayPanel.mode.ordinal()+1)%XrayPanel.Mode.values().length];
            mc.player.displayClientMessage(Component.translatable("msg.devour.overlay_mode",Component.translatable("gui.devour.mode."+XrayPanel.mode.name().toLowerCase())),true);
        }
    }
}
