package net.flameslight.skyraiders.mobs.goals;

import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Keeps a main pilot from using its own attacks while it pilots a vehicle this mod flies
 * (ImmersiveAircraftAccessor.isFlyingPilot). It holds the MOVE, LOOK and JUMP flags and cannot be interrupted, so
 * vanilla stops every running goal that needs one of them when this goal runss.
 * Goals with no flags, such as LeaveGroundedAircraftGoal, keep running beside it.
 */
public final class BlockPilotGoalsGoal extends Goal {

    private final Mob mob;

    BlockPilotGoalsGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    /**
     * Tells whether the mob is the main pilot of a vehicle this mod flies.
     *
     * @return true while it pilots
     */
    @Override
    public boolean canUse() {
        return ImmersiveAircraftAccessor.isFlyingPilot(this.mob);
    }

    /**
     * Tells whether the mob is still the main pilot of a vehicle this mod flies.
     *
     * @return true while it pilots
     */
    @Override
    public boolean canContinueToUse() {
        return ImmersiveAircraftAccessor.isFlyingPilot(this.mob);
    }

    /**
     * Never lets another goal take the blocker's flags, whatever its priority.
     *
     * @return false
     */
    @Override
    public boolean isInterruptable() {
        return false;
    }
}
