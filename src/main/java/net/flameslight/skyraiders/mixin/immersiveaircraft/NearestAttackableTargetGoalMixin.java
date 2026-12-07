package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.VehicleEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets illagers riding an Immersive Aircraft vehicle find villagers and iron golems below them. Vanilla only searches
 * 4 blocks up and down for them, so an illager flying 26 blocks up would only ever target players. For an illager
 * riding a vehicle, the search reaches the full follow range up and down too.
 */
@Mixin(NearestAttackableTargetGoal.class)
public abstract class NearestAttackableTargetGoalMixin extends TargetGoal {

    /**
     * Not called. Needed to extend TargetGoal, whose mob field the injection reads.
     *
     * @param mob     the mob
     * @param mustSee whether the target must be in sight
     */
    private NearestAttackableTargetGoalMixin(Mob mob, boolean mustSee) {
        super(mob, mustSee);
    }

    /**
     * Returns a search box that reaches the follow range up and down for an illager riding an aircraft.
     *
     * @param distance the follow range
     * @param cir      the callback, set to the taller box for Sky Riders
     */
    @Inject(method = "getTargetSearchArea", at = @At("HEAD"), cancellable = true)
    private void skyraiders$skyRiderSearchArea(double distance, CallbackInfoReturnable<AABB> cir) {
        if (this.mob instanceof AbstractIllager && this.mob.getVehicle() instanceof VehicleEntity)
            cir.setReturnValue(this.mob.getBoundingBox().inflate(distance, distance, distance));
    }
}
