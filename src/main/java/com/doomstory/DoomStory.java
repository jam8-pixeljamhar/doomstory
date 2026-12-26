package com.doomstory;

import com.doomstory.net.Net;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(DoomStory.MODID)
public class DoomStory {
    public static final String MODID = "doomstory";

    public DoomStory() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        Registry.ENTITIES.register(modBus);
        Registry.SOUNDS.register(modBus);
        modBus.addListener(Registry::attributes);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Timing.SPEC);
        Net.register();
    }
}
