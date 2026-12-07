package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.VehicleEntity;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns off Immersive Pillagers' aircraft controller on vehicles this mod flies, so only one controller steers a
 * vehicle: every vehicle when takeOverImmersivePillagersAircraft is on, every vehicle but the Gyrodyne when it is off.
 * Pseudo, so it is skipped without Immersive Pillagers.
 */
@Pseudo
@Mixin(targets = "net.conczin.immersive_pillagers.controllers.AircraftController", remap = false)
public abstract class ImmersivePillagersControllerMixin {

    /**
     * Skips Immersive Pillagers' pilot tick when this mod flies the vehicle (ImmersiveAircraftAccessor.isFlownByThisMod).
     *
     * @param vehicle the vehicle
     * @param ci      the callback info
     */
    @Inject(method = "tickPilot", at = @At("HEAD"), cancellable = true, require = 0)
    private static void skyraiders$takeOver(VehicleEntity vehicle, CallbackInfo ci) {
        if (ImmersiveAircraftAccessor.isFlownByThisMod(vehicle, vehicle.getControllingPassenger()))
            ci.cancel();
    }
}
