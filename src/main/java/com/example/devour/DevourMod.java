package com.example.devour;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.config.DevourConfig;
import com.example.devour.entity.ModEntities;
import com.example.devour.item.ModItems;
import com.example.devour.network.DevourNetwork;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(DevourMod.MODID)
public class DevourMod {
    public static final String MODID = "devour";
    public DevourMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, DevourConfig.SPEC, "devour-common.toml");
        DevourCapabilities.register(modBus);
        ModEntities.REG.register(modBus);
        ModItems.REG.register(modBus);
        DevourNetwork.register();
        MinecraftForge.EVENT_BUS.register(CommonEvents.class);
    }
}
