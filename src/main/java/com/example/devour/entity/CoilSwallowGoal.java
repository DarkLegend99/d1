package com.example.devour.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import java.util.EnumSet;

public class CoilSwallowGoal extends Goal {
    private final AbstractSwallowerEntity mob;
    private int cooldown;
    public CoilSwallowGoal(AbstractSwallowerEntity mob) { this.mob = mob; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
    @Override public boolean canUse() {
        if (cooldown > 0) { cooldown--; return false; }
        LivingEntity target = mob.getTarget();
        return !mob.busy() && target != null && target.isAlive() && mob.fullness() < 0.3f;
    }
    @Override public boolean canContinueToUse() { return mob.busy() || (mob.getTarget() != null && mob.getTarget().isAlive()); }
    @Override public void start() { LivingEntity target = mob.getTarget(); if (target != null) mob.getNavigation().moveTo(target, 1.15); }
    @Override public void tick() {
        LivingEntity target = mob.getTarget(); if (target == null) return;
        mob.getLookControl().setLookAt(target, 30f, 30f);
        if (mob.busy()) { mob.getNavigation().stop(); return; }
        mob.getNavigation().moveTo(target, 1.15);
        if (mob.distanceTo(target) < 2.0f) { mob.beginGrab(target); cooldown = 100; }
    }
    @Override public void stop() { mob.getNavigation().stop(); }
}
