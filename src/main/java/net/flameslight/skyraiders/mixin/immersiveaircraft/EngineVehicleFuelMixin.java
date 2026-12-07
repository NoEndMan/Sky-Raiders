package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.EngineVehicle;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets pillager and vindicator pilots fly without burning fuel, so the fuel in the boilers stays there. While such a
 * pilot flies, no fuel item is taken from the boilers, no burn time is used, and the engine runs at full power with
 * no low fuel warning. Once a player pilots the vehicle, fuel works as usual.
 */
@Mixin(value = EngineVehicle.class, remap = false)
public abstract class EngineVehicleFuelMixin {

    /**
     * Tells whether a pillager or a vindicator pilots this vehicle.
     *
     * @return true for an illager pilot
     */
    @Unique
    private boolean skyraiders$illagerPilots() {
        return ImmersiveAircraftAccessor.controlsPilot(((EngineVehicle) (Object) this).getControllingPassenger());
    }

    /**
     * Takes no fuel item from the boilers while an illager pilots.
     *
     */
    @Inject(method = "refuel()V", at = @At("HEAD"), cancellable = true)
    private void skyraiders$noRefuel(CallbackInfo ci) {
        if (skyraiders$illagerPilots())
            ci.cancel();
    }

    /**
     * Uses no burn time while an illager pilots.
     *
     * @param amount the burn time to use
     * @param cir    the callback, set to the unused amount for illager pilots
     */
    @Inject(method = "consumeFuel", at = @At("HEAD"), cancellable = true)
    private void skyraiders$noFuelUse(float amount, CallbackInfoReturnable<Float> cir) {
        if (skyraiders$illagerPilots())
            cir.setReturnValue(amount);
    }

    /**
     * Runs the engine at full power while an illager pilots, on both sides.
     */
    @Inject(method = "getFuelUtilization", at = @At("HEAD"), cancellable = true)
    private void skyraiders$fullPower(CallbackInfoReturnable<Float> cir) {
        if (skyraiders$illagerPilots())
            cir.setReturnValue(1f);
    }

    /**
     * Never reports low fuel while an illager pilots, on both sides.
     *
     */
    @Inject(method = "isFuelLow", at = @At("HEAD"), cancellable = true)
    private void skyraiders$neverLow(CallbackInfoReturnable<Boolean> cir) {
        if (skyraiders$illagerPilots())
            cir.setReturnValue(false);
    }
}
