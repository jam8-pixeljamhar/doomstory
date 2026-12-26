package com.doomstory;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class Registry {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DoomStory.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, DoomStory.MODID);

    public static final RegistryObject<EntityType<DoomVillain>> DOOM = ENTITIES.register("doom",
            () -> EntityType.Builder.of(DoomVillain::new, MobCategory.MISC)
                    .sized(0.8f, 2.3f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("doom"));

    // One sound slot per spoken line of scene 1
    static {
        for (int i = 1; i <= 4; i++) {
            String name = "voice.s1_line" + i;
            SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                    new ResourceLocation(DoomStory.MODID, name)));
        }
    }

    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(DOOM.get(), DoomVillain.attributes().build());
    }
}
