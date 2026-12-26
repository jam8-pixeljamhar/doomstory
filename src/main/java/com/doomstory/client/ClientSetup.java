package com.doomstory.client;

import com.doomstory.DoomStory;
import com.doomstory.DoomVillain;
import com.doomstory.Registry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid = DoomStory.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientSetup {
    private static ResourceLocation id(String path) {
        return new ResourceLocation(DoomStory.MODID, path);
    }

    private static class DoomModel extends GeoModel<DoomVillain> {
        @Override
        public ResourceLocation getModelResource(DoomVillain e) {
            return id("geo/doom.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(DoomVillain e) {
            return id("textures/entity/doom.png");
        }

        @Override
        public ResourceLocation getAnimationResource(DoomVillain e) {
            return id("animations/doom.animation.json");
        }
    }

    private static class DoomRenderer extends GeoEntityRenderer<DoomVillain> {
        DoomRenderer(EntityRendererProvider.Context context) {
            super(context, new DoomModel());
        }
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Registry.DOOM.get(), DoomRenderer::new);
    }
}
