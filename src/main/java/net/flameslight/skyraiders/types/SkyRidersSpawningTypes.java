package net.flameslight.skyraiders.types;

import net.flameslight.skyraiders.SkyRaiders;
import net.minecraft.resources.ResourceLocation;

/**
 * The Sky Rider variations, with their entity type names, whether their aircraft is a plane, and the loot table that fills
 * the aircraft's storage.
 */
public enum SkyRidersSpawningTypes {
    /** A Biplane with a pillager pilot. */
    BIPLANE("pillager_on_biplane", true, "biplane"),
    /** A Gyrodyne with a pillager pilot and a pillager riding partner. */
    GYRODYNE("pillager_on_gyrodyne", false, "gyrodyne"),
    /** A Bamboo Hopper armed with a rotary cannon and a bomb bay, with a pillager pilot. */
    BAMBOO_HOPPER("pillager_on_bamboohopper", true, "bamboo_hopper");

    /** Name of the entity type. */
    public final String name;
    /** True when the aircraft is a plane: it gets a launch velocity when spawned. */
    public final boolean plane;
    /** Loot table that fills the aircraft's storage, skyraiders:sky_riders/(vehicle). */
    public final ResourceLocation lootTable;

    SkyRidersSpawningTypes(String name, boolean plane, String vehicle) {
        this.name = name;
        this.plane = plane;
        this.lootTable = new ResourceLocation(SkyRaiders.MOD_ID, "sky_riders/" + vehicle);
    }
}
