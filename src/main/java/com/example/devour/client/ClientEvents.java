package com.example.devour.client;

import com.example.devour.DevourMod;
import com.example.devour.capability.DevourCapabilities;
import com.example.devour.client.cinematic.DigestionCinematic;
import com.example.devour.client.gui.XrayPanel;
import com.example.devour.config.DevourConfig;
import com.example.devour.logic.SwallowHandler;
import com.example.devour.network.DevourNetwork;
import com.example.devour.prey.PreyData;
import com.example.devour.stomach.PreyAnim;
import com.example.devour.stomach.StomachContent;
import com.example.devour.stomach.StomachData;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DevourMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static boolean prevHeld;
    private static boolean lastSentHeld;
    private ClientEvents() {}

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (DigestionCinematic.isActive()
                && (mc.options.keyJump.isDown() || DevourClient.STRUGGLE.isDown())) {
            DigestionCinematic.stop();
        }
        BellyVisuals.tick(mc);

        while (DevourClient.SWALLOW.consumeClick()) {
            LivingEntity target = SwallowHandler.findTarget(mc.player, DevourConfig.SWALLOW_RANGE.get());
            if (target != null) DevourNetwork.CHANNEL.sendToServer(new DevourNetwork.SwallowPacket(target.getId()));
            else mc.player.displayClientMessage(Component.translatable("msg.devour.no_target"), true);
        }
        while (DevourClient.SPIT.consumeClick()) DevourNetwork.CHANNEL.sendToServer(new DevourNetwork.SpitPacket());
        while (DevourClient.OVERLAY.consumeClick()) {
            XrayPanel.mode = XrayPanel.Mode.values()[(XrayPanel.mode.ordinal() + 1) % XrayPanel.Mode.values().length];
            mc.player.displayClientMessage(Component.translatable("msg.devour.overlay_mode",
                    Component.translatable("gui.devour.mode." + XrayPanel.mode.name().toLowerCase())), true);
        }

        while (DevourClient.ROT_L.consumeClick()) { XrayPanel.spin = false; XrayPanel.yaw -= 15f; }
        while (DevourClient.ROT_R.consumeClick()) { XrayPanel.spin = false; XrayPanel.yaw += 15f; }

        PreyData prey = mc.player.getCapability(DevourCapabilities.PREY).resolve().orElse(null);
        if (prey != null && prey.active()) {
            boolean held = mc.options.keyShift.isDown() || DevourClient.STRUGGLE.isDown();
            int taps = 0;
            while (DevourClient.STRUGGLE.consumeClick()) taps++;
            if (held && !prevHeld) taps++;
            prevHeld = held;
            if (taps > 0 || held != lastSentHeld || mc.player.tickCount % 5 == 0) {
                DevourNetwork.CHANNEL.sendToServer(new DevourNetwork.StrugglePacket(held, taps));
                lastSentHeld = held;
            }
            if (prey.phase == PreyData.STOMACH && mc.player.tickCount % 90 == 0 && !mc.isPaused()) {
                mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                        SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.AMBIENT, 0.35f, 0.5f, false);
            }
        } else {
            prevHeld = false;
            lastSentHeld = false;
        }

        StomachData stomach = mc.player.getCapability(DevourCapabilities.STOMACH).resolve().orElse(null);
        if (stomach != null && !mc.isPaused() && mc.player.tickCount % 20 == 0) {
            float time = mc.player.tickCount * 0.05f;
            for (StomachContent content : stomach.contents()) {
                if (content.stage != StomachContent.Stage.STOMACH) continue;
                if (PreyAnim.compute(content, time, 0f).kick > 0.65f && mc.player.getRandom().nextFloat() < 0.35f) {
                    mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                            SoundEvents.SLIME_BLOCK_FALL, SoundSource.PLAYERS, 0.28f, 0.55f, false);
                    break;
                }
            }
        }
    }
}
