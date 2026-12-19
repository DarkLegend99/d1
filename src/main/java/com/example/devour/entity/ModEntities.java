package com.example.devour.entity;

import com.example.devour.DevourMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = DevourMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> REG = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DevourMod.MODID);
    public static final RegistryObject<EntityType<LamiaEntity>> LAMIA = REG.register("lamia",
            () -> EntityType.Builder.<LamiaEntity>of(LamiaEntity::new, MobCategory.MONSTER).sized(0.8f, 1.9f).clientTrackingRange(10).build("lamia"));
    public static final RegistryObject<EntityType<NagaEntity>> NAGA = REG.register("naga",
            () -> EntityType.Builder.<NagaEntity>of(NagaEntity::new, MobCategory.CREATURE).sized(0.8f, 1.8f).clientTrackingRange(10).build("naga"));
    public static final RegistryObject<EntityType<GluttonessEntity>> GLUTTONESS = REG.register("gluttoness",
            () -> EntityType.Builder.<GluttonessEntity>of(GluttonessEntity::new, MobCategory.CREATURE).sized(0.6f, 1.9f).clientTrackingRange(10).build("gluttoness"));

    @SubscribeEvent public static void attributes(EntityAttributeCreationEvent event) {
        event.put(LAMIA.get(), AbstractSwallowerEntity.attributes().build());
        event.put(NAGA.get(), AbstractSwallowerEntity.attributes().build());
        event.put(GLUTTONESS.get(), AbstractSwallowerEntity.attributes().build());
    }
    @SubscribeEvent public static void placements(SpawnPlacementRegisterEvent event) {
        event.register(LAMIA.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(NAGA.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(GLUTTONESS.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
