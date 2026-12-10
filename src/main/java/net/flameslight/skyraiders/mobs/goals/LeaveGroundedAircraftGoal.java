package net.flameslight.skyraiders.mobs.goals;

import immersive_aircraft.entity.VehicleEntity;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.AbstractIllager;

/**
 * Leaves an Immersive Aircraft vehicle that can no longer fly (ImmersiveAircraftAccessor.canFly) once it is on the ground or
 * in water. It has no flags, so it keeps running beside BlockPilotGoalsGoal while its illager is the main pilot.
 */
public final class LeaveGroundedAircraftGoal extends Goal {

    private final AbstractIllager illager;

    LeaveGroundedAircraftGoal(AbstractIllager illager) {
        this.illager = illager;
    }

    /**
     * Tells whether the illager rides a grounded aircraft that can no longer fly.
     *
     * @return true when it should leave
     */
    @Override
    public boolean canUse() {
        return this.illager.getVehicle() instanceof VehicleEntity vehicle
                && (vehicle.onGround() || vehicle.isInWater())
                && !ImmersiveAircraftAccessor.canFly(vehicle);
    }

    /**
     * Leaves the aircraft.
     */
    @Override
    public void start() {
        this.illager.stopRiding();
    }

    /**
     * Runs once, the illager is off the aircraft.
     *
     * @return false
     */
    @Override
    public boolean canContinueToUse() {
        return false;
    }
}
