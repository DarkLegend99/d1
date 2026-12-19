package com.example.devour.prey;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.config.DevourConfig;
import com.example.devour.entity.AbstractSwallowerEntity;
import com.example.devour.network.DevourNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class PreyHandler {
    public static void tick(ServerPlayer player, PreyData data) {
        if (!data.active()) return;
        Entity raw = player.level().getEntity(data.predatorId);
        if (!(raw instanceof AbstractSwallowerEntity mob) || !mob.isAlive()) {
            escape(player, data, null);
            return;
        }
        data.phaseTick++;
        switch (data.phase) {
            case 1 -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 2, true, false));
                if (player.distanceTo(mob) > 3.2f) { escape(player, data, mob); break; }
                if (player.isShiftKeyDown()) data.struggle += 1.2f;
                if (data.struggle >= DevourConfig.ESCAPE_STRUGGLE.get()) escape(player, data, mob);
            }
            case 2 -> {
                if (player.getVehicle() != mob) player.startRiding(mob, true);
                player.setInvisible(true);
                player.setDeltaMovement(Vec3.ZERO);
                if (data.phaseTick == 1 || data.phaseTick == data.phaseLength - 6) {
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1f, 0.7f);
                }
            }
            case 3 -> {
                if (player.getVehicle() != mob) player.startRiding(mob, true);
                player.setInvisible(true);
                player.setDeltaMovement(Vec3.ZERO);
                data.digest = data.progress();
                if (player.isShiftKeyDown()) data.struggle += 1f;
                else data.struggle = Math.max(0f, data.struggle - 0.4f);
                if (data.struggle >= DevourConfig.ESCAPE_STRUGGLE.get()) {
                    escape(player, data, mob);
                    break;
                }
                if (++data.acidTimer >= DevourConfig.ACID_INTERVAL.get()) {
                    data.acidTimer = 0;
                    float damage = (float) (double) DevourConfig.ACID_DAMAGE.get();
                    if (damage > 0f) player.hurt(player.damageSources().magic(), damage);
                }
                if (data.digest >= 1f) {
                    if (DevourConfig.LETHAL_DIGESTION.get()) {
                        player.hurt(player.damageSources().magic(), 1000f);
                        mob.reset();
                        data.reset();
                    } else {
                        player.setHealth(1f);
                        escape(player, data, mob);
                    }
                }
            }
            default -> { }
        }
        if (data.active() && player.tickCount % 4 == 0) DevourNetwork.syncPrey(player);
    }

    public static void escape(ServerPlayer player, PreyData data, AbstractSwallowerEntity mob) {
        data.reset();
        if (mob != null) mob.spitPlayer(player, true);
        else {
            if (player.getVehicle() != null) player.stopRiding();
            player.setInvisible(player.hasEffect(MobEffects.INVISIBILITY));
        }
        DevourNetwork.syncPrey(player);
    }
}
