package com.example.devour.logic;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.config.DevourConfig;
import com.example.devour.network.DevourNetwork;
import com.example.devour.stomach.StomachContent;
import com.example.devour.stomach.StomachData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.Optional;

public final class SwallowHandler {
    public static float mass(LivingEntity e) {
        float w = e.getBbWidth(), h = e.getBbHeight();
        return Math.max(0.05f, w * w * h);
    }

    public static LivingEntity findTarget(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        List<Entity> list = player.level().getEntities(player, box,
                e -> e instanceof LivingEntity && e != player && e.isPickable() && e.isAlive());
        LivingEntity best = null;
        double bestDist = range * range;
        for (Entity e : list) {
            Optional<Vec3> clip = e.getBoundingBox().inflate(0.35).clip(eye, end);
            if (clip.isEmpty()) continue;
            double d = eye.distanceToSqr(clip.get());
            if (d < bestDist) { bestDist = d; best = (LivingEntity) e; }
        }
        return best;
    }

    public static void trySwallow(ServerPlayer player, int targetId) {
        player.getCapability(DevourCapabilities.STOMACH).ifPresent(st -> {
            if (st.cooldown() > 0) return;
            Entity raw = player.level().getEntity(targetId);
            if (!(raw instanceof LivingEntity target) || target == player || !target.isAlive()) return;
            double range = DevourConfig.SWALLOW_RANGE.get();
            if (player.distanceTo(target) > range + 1.0 || !player.hasLineOfSight(target)) return;
            Vec3 look = player.getLookAngle();
            Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(player.getEyePosition()).normalize();
            if (look.dot(to) < 0.7) return;

            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
            if (target instanceof Player && !DevourConfig.ALLOW_PLAYERS.get()) { deny(player, "msg.devour.protected"); return; }
            if (DevourConfig.BLACKLIST.get().contains(key.toString())) { deny(player, "msg.devour.protected"); return; }
            if (DevourConfig.PROTECT_TAMED.get() && target instanceof TamableAnimal t && t.isTame()) { deny(player, "msg.devour.protected"); return; }

            float mass = mass(target);
            if (mass > DevourConfig.MAX_SINGLE_MASS.get()) { deny(player, "msg.devour.too_big"); return; }
            if (!st.canFit(mass)) { deny(player, "msg.devour.no_room"); return; }
            if (DevourConfig.REQUIRE_WEAKENED.get() && mass > DevourConfig.SMALL_MOB_MASS.get()
                    && target.getHealth() / target.getMaxHealth() > DevourConfig.WEAKENED_THRESHOLD.get()) {
                deny(player, "msg.devour.too_strong"); return;
            }

            CompoundTag snapshot = new CompoundTag();
            target.saveWithoutId(snapshot);
            StomachContent c = new StomachContent();
            c.type = key;
            c.name = target.getDisplayName().getString();
            c.snapshot = snapshot;
            c.mass = mass;
            double factor = target instanceof Monster ? DevourConfig.HOSTILE_FACTOR.get() : 1.0;
            c.nutrition = Math.max(2, Math.round(mass * (float) (double) DevourConfig.NUTRITION_PER_MASS.get() * (float) factor));
            c.saturation = (float) (double) DevourConfig.SATURATION.get();
            c.stage = StomachContent.Stage.TRANSIT;
            c.tick = 0;
            c.length = DigestionHandler.transitLength(mass);
            st.contents().add(c);
            if (DevourConfig.CINE_ENABLED.get() && DevourConfig.CINE_MOBS.get().contains(key.toString())) {
                DevourNetwork.CHANNEL.send(
                        net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                        new DevourNetwork.StartCinePacket(key, c.name));
            }
            st.setCooldown(DevourConfig.COOLDOWN.get());
            target.discard();
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0f, 0.7f);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8f, 0.8f);
            player.displayClientMessage(Component.translatable("msg.devour.swallowed", c.name), true);
            DevourNetwork.syncToTrackers(player);
        });
    }

    public static void spitLast(ServerPlayer player) {
        player.getCapability(DevourCapabilities.STOMACH).ifPresent(st -> {
            if (st.contents().isEmpty() || st.cooldown() > 0) return;
            StomachContent c = st.contents().remove(st.contents().size() - 1);
            spawn(player, c);
            st.setCooldown(DevourConfig.COOLDOWN.get());
            player.displayClientMessage(Component.translatable("msg.devour.spit", c.name), true);
            DevourNetwork.syncToTrackers(player);
        });
    }

    public static void releaseAll(ServerPlayer player, StomachData st) {
        for (StomachContent c : st.contents()) spawn(player, c);
        st.contents().clear();
        DevourNetwork.syncToTrackers(player);
    }

    private static void spawn(ServerPlayer player, StomachContent c) {
        Level level = player.level();
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(c.type).orElse(null);
        if (type == null) return;
        Entity e = type.create(level);
        if (e == null) return;
        CompoundTag tag = c.snapshot.copy();
        for (String k : new String[]{"Pos", "Motion", "Rotation", "UUID", "Dimension", "Passengers"}) tag.remove(k);
        e.load(tag);
        if (e instanceof LivingEntity le) {
            le.setHealth(Mth.clamp(le.getMaxHealth() * 0.5f, 1f, le.getMaxHealth()));
            le.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0));
        }
        if (e instanceof Mob mob) {
            mob.setNoAi(false);
        }
        Vec3 look = player.getLookAngle();
        e.moveTo(player.getX() + look.x * 1.3, player.getY() + 0.6, player.getZ() + look.z * 1.3, player.getYRot(), 0f);
        e.setDeltaMovement(look.scale(0.35).add(0, 0.25, 0));
        level.addFreshEntity(e);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 1.0f, 0.7f);
    }
    private static void deny(ServerPlayer p, String key) {
        p.displayClientMessage(Component.translatable(key), true);
    }
}
