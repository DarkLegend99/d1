package com.example.devour;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.capability.PreyProvider;
import com.example.devour.capability.StomachProvider;
import com.example.devour.config.DevourConfig;
import com.example.devour.logic.DigestionHandler;
import com.example.devour.logic.SwallowHandler;
import com.example.devour.network.DevourNetwork;
import com.example.devour.prey.PreyHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class CommonEvents {
    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(new ResourceLocation(DevourMod.MODID, "stomach"), new StomachProvider());
            event.addCapability(new ResourceLocation(DevourMod.MODID, "prey"), new PreyProvider());
        }
    }
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(DevourCapabilities.STOMACH).ifPresent(old ->
                event.getEntity().getCapability(DevourCapabilities.STOMACH).ifPresent(fresh -> fresh.load(old.save())));
        event.getOriginal().getCapability(DevourCapabilities.PREY).ifPresent(old ->
                event.getEntity().getCapability(DevourCapabilities.PREY).ifPresent(fresh -> fresh.load(old.save())));
        event.getOriginal().invalidateCaps();
    }
    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide || !(event.player instanceof ServerPlayer player)) return;
        player.getCapability(DevourCapabilities.STOMACH).ifPresent(st -> DigestionHandler.tick(player, st));
        player.getCapability(DevourCapabilities.PREY).ifPresent(prey -> PreyHandler.tick(player, prey));
    }
    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide && event.getEntity() instanceof ServerPlayer player && DevourConfig.RELEASE_ON_DEATH.get()) {
            player.getCapability(DevourCapabilities.STOMACH).ifPresent(st -> SwallowHandler.releaseAll(player, st));
        }
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { sync(e); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer player) {
            player.getCapability(DevourCapabilities.PREY).ifPresent(PreyData -> PreyData.reset());
            DevourNetwork.syncSelf(player);
            DevourNetwork.syncPrey(player);
        }
    }
    @SubscribeEvent public static void dim(PlayerEvent.PlayerChangedDimensionEvent e) { sync(e); }
    private static void sync(PlayerEvent e) {
        if (e.getEntity() instanceof ServerPlayer player) {
            DevourNetwork.syncSelf(player);
            DevourNetwork.syncPrey(player);
        }
    }
    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer subject) DevourNetwork.syncSelf(subject);
        if (event.getTarget() instanceof ServerPlayer subject && event.getEntity() instanceof ServerPlayer watcher) {
            subject.getCapability(DevourCapabilities.STOMACH).ifPresent(data ->
                    DevourNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> watcher),
                            new DevourNetwork.SyncPacket(subject.getId(), data.save())));
        }
    }
    @SubscribeEvent
    public static void dismount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityMounting() instanceof Player player) {
            player.getCapability(DevourCapabilities.PREY).ifPresent(data -> {
                if (data.active() && player.isAlive()) event.setCanceled(true);
            });
        }
    }
}
