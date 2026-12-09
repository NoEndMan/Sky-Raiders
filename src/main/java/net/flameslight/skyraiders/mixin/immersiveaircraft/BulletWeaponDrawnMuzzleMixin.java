package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.VehicleEntity;
import immersive_aircraft.entity.weapon.BulletWeapon;
import net.flameslight.skyraiders.types.PilotStateHolder;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes Rotary Cannon bullets and Bomb Bay bombs by the sky raider pilot AI to start where vehicle is drawn on the
 * client, instead of where the server has it, by prediction: Clients draw a remote vehicle several ticks behind its
 * server position, so without this, the shots appear away from the vehicle.
 */
@Mixin(value = BulletWeapon.class, remap = false)
public abstract class BulletWeaponDrawnMuzzleMixin {

    /**
     * Picks the vehicle transform a shot starts from: the drawn transform the pilot AI set for its own shots, else
     * the vehicle's own transform, as Immersive Aircraft does. The muzzle smoke sent to clients follows it too.
     *
     * @param vehicle the weapon's vehicle
     * @return the transform the shot starts from
     */
    @Redirect(method = "fire", at = @At(value = "INVOKE",
            target = "Limmersive_aircraft/entity/VehicleEntity;getVehicleTransform()Lorg/joml/Matrix4f;"))
    private Matrix4f skyraiders$drawnTransform(VehicleEntity vehicle) {
        Matrix4f transform = ((PilotStateHolder) vehicle).skyraiders$shotTransform();

        return transform != null ? transform : vehicle.getVehicleTransform();
    }
}
