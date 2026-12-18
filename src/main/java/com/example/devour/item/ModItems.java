package com.example.devour.item;

import com.example.devour.DevourMod;
import com.example.devour.entity.ModEntities;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = DevourMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModItems {
    public static final DeferredRegister<Item> REG = DeferredRegister.create(ForgeRegistries.ITEMS, DevourMod.MODID);
    public static final RegistryObject<Item> LAMIA_EGG = REG.register("lamia_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.LAMIA, 0x6A3F86, 0x3E7F63, new Item.Properties()));
    public static final RegistryObject<Item> NAGA_EGG = REG.register("naga_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAGA, 0x2E7F8C, 0x123A44, new Item.Properties()));
    public static final RegistryObject<Item> GLUTTONESS_EGG = REG.register("gluttoness_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.GLUTTONESS, 0xB05A3C, 0x5A3A22, new Item.Properties()));
    @SubscribeEvent public static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(LAMIA_EGG.get()); event.accept(NAGA_EGG.get()); event.accept(GLUTTONESS_EGG.get());
        }
    }
}
