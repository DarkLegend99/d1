package com.example.devour.network;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.client.cinematic.DigestionCinematic;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class ClientPacketHandler {
    public static void startCinematic(ResourceLocation type, String name) {
        DigestionCinematic.start(type, name);
    }

    public static void applySync(int entityId, CompoundTag tag) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(entityId);
        if (entity instanceof Player player) player.getCapability(DevourCapabilities.STOMACH).ifPresent(st -> st.load(tag));
    }
    public static void applyPreySync(int entityId, CompoundTag tag) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(entityId);
        if (entity instanceof Player player) player.getCapability(DevourCapabilities.PREY).ifPresent(prey -> prey.load(tag));
    }
}
