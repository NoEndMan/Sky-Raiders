package net.flameslight.skyraiders.mixin;

import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads a NearestAttackableTargetGoal's target type and targeting conditions, so the pilot AI's closest target search
 * attacks exactly what the pilot's own target goals attack, modded goals included.
 */
@Mixin(NearestAttackableTargetGoal.class)
public interface NearestAttackableTargetGoalAccessor {

    /**
     * Returns the class of entities the goal targets.
     *
     * @return the target type
     */
    @Accessor("targetType")
    Class<?> skyraiders$targetType();

    /**
     * Returns the conditions a target must pass, with alive, canAttack and sight included.
     *
     * @return the targeting conditions
     */
    @Accessor("targetConditions")
    TargetingConditions skyraiders$targetConditions();
}
