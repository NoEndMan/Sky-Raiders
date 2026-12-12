package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.EngineVehicle;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets pillager and vindicator pilots fly without fuel. While such a pilot flies, the engine runs at full power with no
 * low fuel warning, whatever is in the boilers. Fuel itself works as usual: fuel items in the boilers are burned and
 * their burn time is used, and with empty boilers nothing is used. Once a player pilots the vehicle, fuel works as usual.
 */
@Mixin(value = EngineVehicle.class, remap = false)
public abstract class EngineVehicleFuelMixin {

    /**
     * Tells whether a pillager or a vindicator pilots this vehicle.
     *
     * @return true for an illager pilot
     */
    @Unique
    private boolean skyraiders$isAIllagerPilot() {
        return ImmersiveAircraftAccessor.controlsPilot(((EngineVehicle) (Object) this).getControllingPassenger());
    }

    /**
     * Runs the engine at full power while an illager pilots, on both sides.
     */
    @Inject(method = "getFuelUtilization", at = @At("HEAD"), cancellable = true)
    private void skyraiders$setAlwaysFullPower(CallbackInfoReturnable<Float> cir) {
        if (skyraiders$isAIllagerPilot())
            cir.setReturnValue(1f);
    }

    /**
     * Never reports low fuel while an illager pilots, on both sides.
     *
     */
    @Inject(method = "isFuelLow", at = @At("HEAD"), cancellable = true)
    private void skyraiders$disableLowFuelReport(CallbackInfoReturnable<Boolean> cir) {
        if (skyraiders$isAIllagerPilot())
            cir.setReturnValue(false);
    }
}
