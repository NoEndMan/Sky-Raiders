package net.flameslight.skyraiders.mobs.goals;

import immersive_aircraft.entity.VehicleEntity;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * Makes an illager with no target walk to a nearby empty plane or helicopter that has a rotary cannon and can still
 * fly, and board it as its pilot. The cheapest checks run first: on foot with no target, then a random roll about
 * every 2 seconds, then the search, and a path is worked out only to the nearest aircraft found.
 */
public final class BoardCannonAircraftGoal extends Goal {

    /* Search range and interval, the reach to board, and how long the walk may take. */
    private static final double SEARCH_RANGE = 16.0;
    private static final int SEARCH_INTERVAL = 40;
    private static final double BOARD_REACH = 1.0;
    private static final int MAX_WALK_TICKS = 300;

    private final AbstractIllager illager;
    @Nullable
    private VehicleEntity aircraft;
    @Nullable
    private Path path;
    private int walkTicks;

    /**
     * Creates the goal.
     *
     * @param illager the illager
     */
    BoardCannonAircraftGoal(AbstractIllager illager) {
        this.illager = illager;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /**
     * Tells whether the illager may look for an aircraft: on foot and with no target.
     *
     * @return true when it is free to board
     */
    private boolean isFree() {
        return !this.illager.isPassenger() && this.illager.getTarget() == null;
    }

    /**
     * Looks for a reachable boardable aircraft about every 2 seconds, while the illager is free.
     *
     * @return true when one was found
     */
    @Override
    public boolean canUse() {
        if (!isFree() || this.illager.getRandom().nextInt(reducedTickDelay(SEARCH_INTERVAL)) != 0)
            return false;
        VehicleEntity nearest = findAircraft();
        if (nearest == null)
            return false;
        Path found = this.illager.getNavigation().createPath(nearest, 1);
        if (found == null || !found.canReach())
            return false;
        this.aircraft = nearest;
        this.path = found;
        return true;
    }

    /**
     * Returns the nearest boardable aircraft in range.
     *
     * @return the aircraft, or null
     */
    @Nullable
    private VehicleEntity findAircraft() {
        List<VehicleEntity> vehicles = this.illager.level().getEntitiesOfClass(VehicleEntity.class,
                this.illager.getBoundingBox().inflate(SEARCH_RANGE),
                BoardCannonAircraftGoal::isBoardable);
        VehicleEntity nearest = null;
        double nearestSqr = Double.MAX_VALUE;
        for (VehicleEntity vehicle : vehicles) {
            double distanceSqr = this.illager.distanceToSqr(vehicle);
            if (distanceSqr < nearestSqr) {
                nearest = vehicle;
                nearestSqr = distanceSqr;
            }
        }
        return nearest;
    }

    /**
     * Tells whether a vehicle is an empty plane or helicopter with a rotary cannon that can still fly.
     *
     * @param vehicle the vehicle
     * @return true when an illager may board it
     */
    private static boolean isBoardable(VehicleEntity vehicle) {
        return !vehicle.isVehicle() && ImmersiveAircraftAccessor.isCannonAircraft(vehicle) && ImmersiveAircraftAccessor.canFly(vehicle);
    }

    /**
     * Starts walking to the aircraft on the path found by canUse.
     */
    @Override
    public void start() {
        this.walkTicks = 0;
        this.illager.getNavigation().moveTo(this.path, 1.0);
    }

    /**
     * Keeps going while the illager is free, the aircraft is still boardable and the walk is not too long.
     *
     * @return true to continue
     */
    @Override
    public boolean canContinueToUse() {
        return this.aircraft != null && isFree() && this.walkTicks < MAX_WALK_TICKS && isBoardable(this.aircraft);
    }

    /**
     * Looks at the aircraft, boards it once its box is in reach, and walks to it again when the path ended.
     */
    @Override
    public void tick() {
        if (this.aircraft == null)
            return;
        this.walkTicks++;
        this.illager.getLookControl().setLookAt(this.aircraft, 30f, 30f);
        if (this.illager.getBoundingBox().inflate(BOARD_REACH).intersects(this.aircraft.getBoundingBox()))
            this.illager.startRiding(this.aircraft);
        else if (this.illager.getNavigation().isDone())
            this.illager.getNavigation().moveTo(this.aircraft, 1.0);
    }

    /**
     * Stops walking and forgets the aircraft and the path.
     */
    @Override
    public void stop() {
        this.illager.getNavigation().stop();
        this.aircraft = null;
        this.path = null;
    }
}
