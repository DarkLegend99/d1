package com.example.devour.prey;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.config.DevourConfig;
import com.example.devour.entity.AbstractSwallowerEntity;
import com.example.devour.network.DevourNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class PreyHandler {
    private PreyHandler() {}

    public static float need(int phase) {
        return switch (phase) {
            case PreyData.GRAB -> DevourConfig.ESC_GRAB.get();
            case PreyData.MOUTH -> DevourConfig.ESC_MOUTH.get();
            case PreyData.THROAT -> DevourConfig.ESC_THROAT.get();
            default -> DevourConfig.ESC_INSIDE.get();
        };
    }

    /** Called by the struggle packet; taps are deliberately bounded server-side. */
    public static void struggleInput(ServerPlayer player, boolean held, int taps) {
        player.getCapability(DevourCapabilities.PREY).ifPresent(data -> {
            if (!data.active()) return;
            data.held = held;
            data.struggle += Math.min(20, Math.max(0, taps)) * (float) (double) DevourConfig.TAP_BURST.get();
            DevourNetwork.syncPrey(player);
        });
    }

    public static void tick(ServerPlayer player, PreyData data) {
        if (!data.active()) return;
        Entity raw = player.level().getEntity(data.predatorId);
        if (!(raw instanceof AbstractSwallowerEntity mob) || !mob.isAlive()) {
            escape(player, data, null);
            return;
        }

        data.phaseTick++;
        float threshold = need(data.phase);
        data.struggle = data.held ? data.struggle + rate(data.phase) : Math.max(0f, data.struggle - 0.5f);
        if (data.struggle >= threshold) {
            escape(player, data, mob);
            return;
        }

        switch (data.phase) {
            case PreyData.GRAB -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 2, true, false));
                if (player.distanceTo(mob) > 3.4f) { escape(player, data, mob); return; }
            }
            case PreyData.MOUTH, PreyData.THROAT -> {
                if (player.getVehicle() != mob) player.startRiding(mob, true);
                player.setInvisible(true);
                player.setDeltaMovement(Vec3.ZERO);
            }
            case PreyData.STOMACH -> {
                if (player.getVehicle() != mob) player.startRiding(mob, true);
                player.setInvisible(true);
                player.setDeltaMovement(Vec3.ZERO);
                data.digest = data.progress();
                if (++data.acidTimer >= DevourConfig.ACID_INTERVAL.get()) {
                    data.acidTimer = 0;
                    float damage = (float) (double) DevourConfig.ACID_DAMAGE.get();
                    if (damage > 0f) player.hurt(player.level().damageSources().magic(), damage);
                }
                if (data.digest >= 1f) {
                    if (DevourConfig.LETHAL_DIGESTION.get()) {
                        player.hurt(player.level().damageSources().magic(), 1000f);
                        mob.reset();
                        data.reset();
                    } else {
                        player.setHealth(1f);
                        escape(player, data, mob);
                    }
                    return;
                }
            }
            default -> { }
        }
        if (data.active() && player.tickCount % 3 == 0) DevourNetwork.syncPrey(player);
    }

    private static float rate(int phase) {
        return switch (phase) {
            case PreyData.GRAB -> 2.0f;
            case PreyData.MOUTH -> 1.5f;
            case PreyData.THROAT -> 1.0f;
            default -> 1.0f;
        };
    }

    public static void escape(ServerPlayer player, PreyData data, AbstractSwallowerEntity mob) {
        data.reset();
        player.stopRiding();
        player.setInvisible(player.hasEffect(MobEffects.INVISIBILITY));
        if (mob != null) mob.spitPlayer(player, true);
        DevourNetwork.syncPrey(player);
    }
}
