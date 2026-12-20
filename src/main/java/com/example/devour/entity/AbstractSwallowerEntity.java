package com.example.devour.entity;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.network.DevourNetwork;
import com.example.devour.prey.PreyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import java.util.ArrayList;
import java.util.List;

/** Server-authoritative mob state machine: GRAB -> MOUTH -> THROAT -> STOMACH -> SPIT. */
public abstract class AbstractSwallowerEntity extends PathfinderMob {
    public static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(AbstractSwallowerEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Float> FULLNESS = SynchedEntityData.defineId(AbstractSwallowerEntity.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Integer> PHASE_TICK = SynchedEntityData.defineId(AbstractSwallowerEntity.class, EntityDataSerializers.INT);
    public static final int COIL_TICKS = 70, MOUTH_TICKS = 30, THROAT_TICKS = 40, SPIT_TICKS = 30;

    private int stateTick;
    private final List<CompoundTag> preyTags = new ArrayList<>();
    private float preyMass;
    private int digestTick, digestLength = 600;

    protected AbstractSwallowerEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 3.0).add(Attributes.FOLLOW_RANGE, 24.0).add(Attributes.ARMOR, 2.0);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, 0);
        entityData.define(FULLNESS, 0f);
        entityData.define(PHASE_TICK, 0);
    }

    protected abstract boolean serpentine();
    public boolean isSerpentine() { return serpentine(); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new CoilSwallowGoal(this));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    public int phase() { return entityData.get(PHASE); }
    public void setPhase(int phase) {
        entityData.set(PHASE, phase);
        stateTick = 0;
        entityData.set(PHASE_TICK, 0);
    }
    public int phaseTick() { return entityData.get(PHASE_TICK); }
    public float phaseProgress() {
        int length = switch (phase()) {
            case PreyData.GRAB -> serpentine() ? COIL_TICKS : 20;
            case PreyData.MOUTH -> MOUTH_TICKS;
            case PreyData.THROAT -> THROAT_TICKS;
            case PreyData.STOMACH -> digestLength;
            case PreyData.SPIT -> SPIT_TICKS;
            default -> 1;
        };
        return net.minecraft.util.Mth.clamp(phaseTick() / (float) Math.max(1, length), 0f, 1f);
    }
    public float fullness() { return entityData.get(FULLNESS); }
    private void setFullness(float value) { entityData.set(FULLNESS, Math.max(0f, Math.min(1.4f, value))); }
    public boolean busy() { return phase() != 0; }
    public boolean coiling() { return phase() == PreyData.GRAB; }
    public float swallowProgress() { return net.minecraft.util.Mth.clamp(phaseTick() / (float) THROAT_TICKS, 0f, 1f); }

    private void syncPlayerPhase(ServerPlayer player, int phase, int length) {
        player.getCapability(DevourCapabilities.PREY).ifPresent(data -> {
            data.phase = phase;
            data.phaseTick = 0;
            data.phaseLength = Math.max(1, length);
            if (phase != PreyData.STOMACH) data.digest = 0f;
        });
        DevourNetwork.syncPrey(player);
    }

    public void beginGrab(LivingEntity target) {
        if (level().isClientSide || busy() || !target.isAlive()) return;
        setPhase(PreyData.GRAB);
        setTarget(target);
        if (target instanceof ServerPlayer player) {
            player.getCapability(DevourCapabilities.PREY).ifPresent(data -> {
                data.predatorId = getId();
                data.phase = PreyData.GRAB;
                data.phaseTick = 0;
                data.phaseLength = serpentine() ? COIL_TICKS : 20;
                data.struggle = 0f;
                data.digest = 0f;
                data.held = false;
            });
            DevourNetwork.syncPrey(player);
            playSound(SoundEvents.HONEY_DRINK, 1.0f, 0.6f);
        } else {
            // Non-player prey rides the mob during the visible lift/reach animation.
            if (target.startRiding(this, true) && target instanceof Mob capturedMob) {
                capturedMob.setNoAi(true);
            }
        }
    }

    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        int currentPhase = phase();
        if (currentPhase == 0) {
            if (fullness() > 0) setFullness(fullness() - 0.002f);
            return;
        }
        stateTick++;
        entityData.set(PHASE_TICK, stateTick);
        LivingEntity target = getTarget();
        boolean playerPrey = getFirstPassenger() instanceof ServerPlayer;
        switch (currentPhase) {
            case PreyData.GRAB -> {
                if (target == null || !target.isAlive() || (!playerPrey && getFirstPassenger() != target && distanceTo(target) > 3.5f)) {
                    reset();
                    break;
                }
                if (getFirstPassenger() instanceof LivingEntity captured && !(captured instanceof ServerPlayer)) {
                    captured.setInvisible(false);
                    captured.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                }
                int required = serpentine() ? COIL_TICKS : 20;
                if (stateTick >= required) {
                    setPhase(PreyData.MOUTH);
                    if (target instanceof ServerPlayer player) {
                        player.startRiding(this, true);
                        player.setInvisible(true);
                        syncPlayerPhase(player, PreyData.MOUTH, MOUTH_TICKS);
                    }
                    playSound(SoundEvents.GENERIC_EAT, 1.0f, 0.6f);
                }
            }
            case PreyData.MOUTH -> {
                setFullness(Math.min(1.2f, fullness() + 0.015f));
                if (getFirstPassenger() instanceof LivingEntity passenger) {
                    // Let the passenger remain visible for the first few frames, then move them out of view.
                    boolean hidden = passenger instanceof ServerPlayer || stateTick > 5;
                    passenger.setInvisible(hidden);
                    passenger.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                }
                if (stateTick >= MOUTH_TICKS) {
                    setPhase(PreyData.THROAT);
                    if (getFirstPassenger() instanceof ServerPlayer player) syncPlayerPhase(player, PreyData.THROAT, THROAT_TICKS);
                }
            }
            case PreyData.THROAT -> {
                if (getFirstPassenger() instanceof LivingEntity passenger) {
                    passenger.setInvisible(true);
                    passenger.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                }
                if (stateTick >= THROAT_TICKS) {
                    setTarget(null);
                    setPhase(PreyData.STOMACH);
                    digestTick = 0;
                    digestLength = 600;
                    if (!playerPrey && target != null && target.isAlive()) {
                        CompoundTag tag = new CompoundTag();
                        target.saveWithoutId(tag);
                        preyTags.add(tag);
                        preyMass += target.getBbWidth() * target.getBbWidth() * target.getBbHeight();
                        target.discard();
                    }
                    if (getFirstPassenger() instanceof ServerPlayer player) syncPlayerPhase(player, PreyData.STOMACH, digestLength);
                    playSound(SoundEvents.PLAYER_BURP, 0.9f, 0.8f);
                }
            }
            case PreyData.STOMACH -> {
                digestTick++;
                float remaining = 1f - digestTick / (float) digestLength;
                setFullness(Math.max(playerPrey ? 0.75f : 0f, remaining * 1.1f));
                if (!playerPrey && digestTick >= digestLength) {
                    preyTags.clear();
                    preyMass = 0f;
                    setFullness(0f);
                    setPhase(PreyData.SPIT);
                }
            }
            case PreyData.SPIT -> {
                setFullness(Math.max(0f, fullness() - 0.04f));
                if (stateTick >= SPIT_TICKS) {
                    setFullness(0f);
                    setPhase(0);
                }
            }
            default -> reset();
        }
    }

    public void spitPlayer(ServerPlayer player, boolean escaped) {
        player.getCapability(DevourCapabilities.PREY).ifPresent(PreyData::reset);
        if (player.getVehicle() == this) player.stopRiding();
        player.setInvisible(player.hasEffect(MobEffects.INVISIBILITY));
        double dx = Math.sin(getYRot() * Math.PI / 180.0) * -1.4;
        double dz = Math.cos(getYRot() * Math.PI / 180.0) * 1.4;
        player.teleportTo(getX() + dx, getY() + 0.2, getZ() + dz);
        player.setDeltaMovement(dx * 0.25, 0.3, dz * 0.25);
        DevourNetwork.syncPrey(player);
        setPhase(PreyData.SPIT);
        setTarget(null);
        playSound(SoundEvents.PLAYER_BURP, 1.0f, 0.6f);
        if (escaped) hurt(damageSources().mobAttack(player), 4.0f);
    }

    public void reset() {
        if (getFirstPassenger() instanceof ServerPlayer player) {
            spitPlayer(player, false);
        } else if (getFirstPassenger() instanceof LivingEntity captured) {
            captured.stopRiding();
            captured.setInvisible(captured.hasEffect(MobEffects.INVISIBILITY));
            if (captured instanceof Mob capturedMob) capturedMob.setNoAi(false);
        }
        setTarget(null);
        setFullness(0f);
        setPhase(0);
    }

    @Override protected boolean canAddPassenger(Entity entity) {
        return getPassengers().isEmpty() && entity instanceof LivingEntity && entity != this;
    }
    @Override public LivingEntity getControllingPassenger() { return null; }
    @Override public void onPassengerTurned(Entity entity) { }

    @Override public double getPassengersRidingOffset() {
        return switch (phase()) {
            case PreyData.GRAB -> getBbHeight() * (0.52f + 0.24f * phaseProgress());
            case PreyData.MOUTH -> getBbHeight() * 0.92;
            case PreyData.THROAT -> getBbHeight() * (0.85f - 0.4f * swallowProgress());
            case PreyData.STOMACH -> getBbHeight() * 0.42;
            default -> getBbHeight() * 0.6;
        };
    }

    @Override
    public void positionRider(Entity passenger) {
        super.positionRider(passenger);
        if (passenger == getFirstPassenger()) {
            // Slightly offset the lifted target towards the creature's face.
            float forward = phase() == PreyData.GRAB ? 0.20f : phase() == PreyData.MOUTH ? 0.12f : 0.02f;
            float yaw = getYRot() * net.minecraft.util.Mth.DEG_TO_RAD;
            passenger.setPos(passenger.getX() - net.minecraft.util.Mth.sin(yaw) * forward,
                    passenger.getY(), passenger.getZ() + net.minecraft.util.Mth.cos(yaw) * forward);
        }
    }

    @Override public boolean removeWhenFarAway(double distance) { return !busy() && super.removeWhenFarAway(distance); }
    @Override protected void dropCustomDeathLoot(net.minecraft.world.damagesource.DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        reset();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phase());
        tag.putInt("PhaseTick", stateTick);
        tag.putFloat("Fullness", fullness());
        tag.putInt("DigestTick", digestTick);
        tag.putInt("DigestLength", digestLength);
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (CompoundTag prey : preyTags) list.add(prey.copy());
        tag.put("PreyTags", list);
        tag.putFloat("PreyMass", preyMass);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPhase(tag.getInt("Phase"));
        stateTick = Math.max(0, tag.getInt("PhaseTick"));
        entityData.set(PHASE_TICK, stateTick);
        setFullness(tag.getFloat("Fullness"));
        digestTick = tag.getInt("DigestTick");
        digestLength = Math.max(1, tag.getInt("DigestLength"));
        preyTags.clear();
        net.minecraft.nbt.ListTag list = tag.getList("PreyTags", 10);
        for (int i = 0; i < list.size(); i++) preyTags.add(list.getCompound(i).copy());
        preyMass = tag.getFloat("PreyMass");
    }
}
