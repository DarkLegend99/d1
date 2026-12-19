package com.example.devour.capability;

import com.example.devour.prey.PreyData;
import com.example.devour.stomach.StomachData;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;

public final class DevourCapabilities {
    public static final Capability<StomachData> STOMACH = CapabilityManager.get(new CapabilityToken<StomachData>() {});
    public static final Capability<PreyData> PREY = CapabilityManager.get(new CapabilityToken<PreyData>() {});
    public static void register(IEventBus bus) {
        bus.addListener((RegisterCapabilitiesEvent e) -> {
            e.register(StomachData.class);
            e.register(PreyData.class);
        });
    }
}
