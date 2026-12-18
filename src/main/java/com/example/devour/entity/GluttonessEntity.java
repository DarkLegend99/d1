package com.example.devour.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.level.Level;

public class GluttonessEntity extends AbstractSwallowerEntity {
    public GluttonessEntity(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }
    @Override protected boolean serpentine() { return false; }
    @Override protected void registerGoals() { super.registerGoals(); targetSelector.addGoal(1, new HurtByTargetGoal(this)); }
}
