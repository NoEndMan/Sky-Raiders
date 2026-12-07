package net.flameslight.skyraiders;

import net.flameslight.skyraiders.mobs.SkyRiderSpawner;
import net.flameslight.skyraiders.types.SkyRidersSpawningTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The sky rider entity types, one per sky rider type: spawners that put an aircraft and its vanilla pillager crew in
 * the level and remove themselves, for /summon, spawners and other mods' spawn lists.
 */
public final class ModEntityTypesRegistry {

    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SkyRaiders.MOD_ID);

    /** Spawns a Biplane with a pillager pilot. */
    public static final RegistryObject<EntityType<SkyRiderSpawner>> PILLAGER_ON_BIPLANE = register(SkyRidersSpawningTypes.BIPLANE);
    /** Spawns a Gyrodyne with a pillager pilot and a pillager riding partner. */
    public static final RegistryObject<EntityType<SkyRiderSpawner>> PILLAGER_ON_GYRODYNE = register(SkyRidersSpawningTypes.GYRODYNE);
    /** Spawns a Bamboo Hopper, armed with a rotary cannon and a bomb bay, with a pillager pilot. */
    public static final RegistryObject<EntityType<SkyRiderSpawner>> PILLAGER_ON_BAMBOOHOPPER =
            register(SkyRidersSpawningTypes.BAMBOO_HOPPER);

    /**
     * Registers the spawner entity type of a sky rider type: small, never saved and rendered as nothing.
     *
     * @param type the sky rider type
     * @return the registry object
     */
    private static RegistryObject<EntityType<SkyRiderSpawner>> register(SkyRidersSpawningTypes type) {
        return ENTITY_TYPES.register(type.name, () -> EntityType.Builder
                .<SkyRiderSpawner>of((entityType, level) -> new SkyRiderSpawner(entityType, level, type),
                        MobCategory.MISC)
                .sized(0.5f, 0.5f)
                .noSave()
                .clientTrackingRange(4)
                .build(SkyRaiders.MOD_ID + ":" + type.name));
    }

    /**
     * Adds the entity type register to the mod event bus.
     *
     * @param modBus the mod event bus
     */
    static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
    }
}
