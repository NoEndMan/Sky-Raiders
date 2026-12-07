package net.flameslight.skyraiders;

import net.flameslight.skyraiders.config.CommonConfig;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Entry point of Sky Raiders. Registers the config and the Sky Rider spawner entity types. Event listeners are in the
 * events package, and the Immersive Aircraft hooks are mixins.
 */
@Mod(SkyRaiders.MOD_ID)
public final class SkyRaiders {

    /** The mod id. */
    public static final String MOD_ID = "skyraiders";

    /**
     * Creates the mod, registers its config in a config folder named after the mod id, and its entity types.
     *
     * @param context the mod loading context Forge passes in
     */
    public SkyRaiders(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC, MOD_ID + "-common.toml");
        ModEntityTypesRegistry.register(context.getModEventBus());
    }
}
