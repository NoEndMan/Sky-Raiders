package net.flameslight.skyraiders.mixin;

import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a pilot's attack goals off. Every 5 ticks vanilla (Mob.updateControlFlags) turns the move and look goals back
 * on, which would let the pilot use its crossbow, bow, gun or melee attack while it flies.
 */
@Mixin(Mob.class)
public abstract class MobMixin {

    /**
     * Turns off the move and look goals again after vanilla turned them on, while the mob pilots a vehicle this mod
     * flies.
     *
     */
    @Inject(method = "updateControlFlags", at = @At("TAIL"))
    private void skyraiders$keepPilotGoalsOff(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;

        if (ImmersiveAircraftAccessor.isFlyingPilot(self))
            ImmersiveAircraftAccessor.disablePilotGoals(self);
    }
}
