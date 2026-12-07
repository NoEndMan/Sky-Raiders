package net.flameslight.skyraiders.events;

import net.flameslight.skyraiders.ModEntityTypesRegistry;
import net.flameslight.skyraiders.SkyRaiders;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SkyRaiders.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientEvents {
    /**
     * Draws nothing for the sky rider spawner entity types, which only live for two ticks.
     *
     * @param event the renderer registration event
     */
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntityTypesRegistry.PILLAGER_ON_BIPLANE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntityTypesRegistry.PILLAGER_ON_GYRODYNE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntityTypesRegistry.PILLAGER_ON_BAMBOOHOPPER.get(), NoopRenderer::new);
    }
}
