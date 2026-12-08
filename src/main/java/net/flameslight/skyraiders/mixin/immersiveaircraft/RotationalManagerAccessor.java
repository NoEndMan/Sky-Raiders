package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.weapon.RotationalManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Lets this mod set a rotary cannon's angles, which Immersive Aircraft keeps private.
 */
@Mixin(value = RotationalManager.class, remap = false)
public interface RotationalManagerAccessor {

    /**
     * @param yaw the angle in radians
     */
    @Accessor("yaw")
    void skyraiders$setYaw(float yaw);

    /**
     * @param pitch the angle in radians
     */
    @Accessor("pitch")
    void skyraiders$setPitch(float pitch);
}
