package com.example.devour.client;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.stomach.StomachData;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BellyVisuals {
    private static final Map<UUID, float[]> SMOOTH = new HashMap<>();
    public static void tick(Minecraft mc) {
        if (mc.level == null) return;
        for (Player p : mc.level.players()) {
            float target = p.getCapability(DevourCapabilities.STOMACH).resolve().map(StomachData::fullness).orElse(0f);
            float[] v = SMOOTH.computeIfAbsent(p.getUUID(), k -> new float[2]);
            v[0] = v[1];
            v[1] += (target - v[1]) * 0.25f;
            if (v[1] < 0.001f && target == 0f) v[1] = 0f;
        }
    }
    public static float get(Player p, float partialTick) {
        float[] v = SMOOTH.get(p.getUUID());
        return v == null ? 0f : Mth.lerp(partialTick, v[0], v[1]);
    }
}
