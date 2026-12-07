package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.VehicleEntity;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.flameslight.skyraiders.mobs.ai.IllagerPilotAI;
import net.flameslight.skyraiders.types.PilotState;
import net.flameslight.skyraiders.types.PilotStateHolder;
import net.minecraft.world.entity.monster.AbstractIllager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs the illager pilot controller from Immersive Aircraft's per-tick pilot input step, and keeps the controller
 * state on the vehicle.
 */
@Mixin(value = VehicleEntity.class, remap = false)
public abstract class VehicleEntityPilotMixin implements PilotStateHolder {

    @Unique
    private PilotState skyraiders$pilotState;

    /**
     * Returns the controller state, created on first use.
     *
     * @return the state
     */
    @Override
    public PilotState skyraiders$pilotState() {
        if (this.skyraiders$pilotState == null)
            this.skyraiders$pilotState = new PilotState();
        return this.skyraiders$pilotState;
    }

    /**
     * Flies the vehicle on the server when this mod flies it (ImmersiveAircraftAccessor.isFlownByThisMod). Runs at
     * TAIL, because tickPilot ends by setting every input to 0 when no local player pilots the vehicle.
     *
     * @param ci the callback info
     */
    @Inject(method = "tickPilot", at = @At("TAIL"))
    private void skyraiders$tickIllagerPilot(CallbackInfo ci) {
        VehicleEntity self = (VehicleEntity) (Object) this;
        if (!self.level().isClientSide
                && self.getControllingPassenger() instanceof AbstractIllager pilot
                && ImmersiveAircraftAccessor.isFlownByThisMod(self, pilot))
            IllagerPilotAI.tick(self, pilot);
    }
}
