package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.VehicleEntity;
import immersive_aircraft.entity.weapon.BombBay;
import immersive_aircraft.entity.weapon.BulletWeapon;
import immersive_aircraft.entity.weapon.Weapon;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.flameslight.skyraiders.config.CommonConfig;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Makes bomb bays drop their bombs down with a small drift in the flight direction. Immersive Aircraft adds the full
 * vehicle speed to every shot, so bombs are shot far ahead of the plane. This make bomb bays keep only 20% of the
 * plane's horizontal speed, and none of its climb or dive. Applies to every bomb bay usage when
 * bombsDroppedDownForEveryone is on, else only to the Sky Riders' bomb bays.
 */
@Mixin(value = BulletWeapon.class, remap = false)
public abstract class BombDropVelocityMixin {

    /* Share of the plane's horizontal speed a dropped bomb keeps. */
    @Unique
    private static final double SKYRAIDERS_FORWARD_SPEED_SHARE = 0.2;

    /**
     * Replaces the vehicle speed in a bomb's starting velocity with a small share of its horizontal speed.
     *
     * @param velocity the shot's own velocity plus the vehicle speed vector
     * @return the velocity the bomb starts with
     */
    @ModifyArg(method = "fire", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private Vec3 skyraiders$bombDropVelocity(Vec3 velocity) {
        if (!((Object) this instanceof BombBay))
            return velocity;

        VehicleEntity vehicle = ((Weapon) (Object) this).getEntity();

        if (!CommonConfig.BOMBS_DROPPED_DOWN_FOR_EVERYONE.get()
                && !ImmersiveAircraftAccessor.isFlownByThisMod(vehicle, vehicle.getControllingPassenger()))
            return velocity;

        Vec3 speed = vehicle.getSpeedVector();

        return velocity.subtract(speed).add(speed.x * SKYRAIDERS_FORWARD_SPEED_SHARE, 0.0, speed.z * SKYRAIDERS_FORWARD_SPEED_SHARE);
    }
}
