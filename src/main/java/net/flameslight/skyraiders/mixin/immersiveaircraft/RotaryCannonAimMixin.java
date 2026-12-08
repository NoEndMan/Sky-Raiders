package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.VehicleEntity;
import immersive_aircraft.entity.weapon.RotaryCannon;
import immersive_aircraft.entity.weapon.RotationalManager;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.flameslight.skyraiders.types.PilotStateHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Turns the rotary cannons of a vehicle used by a sky raider towards the pilot's target instead of where the pilot faces.
 */
@Mixin(value = RotaryCannon.class, remap = false)
public abstract class RotaryCannonAimMixin {

    /**
     * Picks how the cannon turns each tick.
     * <ul>
     *     <li>On the client, when the pilot has a target that this client knows: turns toward the target.</li>
     *     <li>On the server, when a sky raider flies the vehicle: does not turn, since nothing on the server uses it.</li>
     *     <li>In every other case: turns where the rider faces, as Immersive Aircraft does.</li>
     * </ul>
     *
     * @param manager the cannon's rotation
     * @param vehicle the cannon's vehicle
     */
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Limmersive_aircraft/entity/weapon/RotationalManager;pointTo(Limmersive_aircraft/entity/VehicleEntity;)V"))
    private void skyraiders$pointAtTarget(RotationalManager manager, VehicleEntity vehicle) {
        Level level = vehicle.level();

        if (level.isClientSide) {
            int id = ((PilotStateHolder) vehicle).skyraiders$cannonTarget();
            Entity target = id == PilotStateHolder.NO_CANNON_TARGET ? null : level.getEntity(id);

            if (target != null) {
                ImmersiveAircraftAccessor.pointCannonAt(
                        (RotaryCannon) (Object) this,
                        vehicle,
                        target,
                        (RotationalManagerAccessor) manager);
                return;
            }
        } else if (ImmersiveAircraftAccessor.isFlownByThisMod(vehicle, vehicle.getControllingPassenger()))
            return;

        manager.pointTo(vehicle);
    }
}
