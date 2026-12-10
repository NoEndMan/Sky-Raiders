package net.flameslight.skyraiders.mobs.goals;

import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Vindicator;

/**
 * Adds three aircraft goals to every pillager and vindicator: block its own goals while it pilots (BlockPilotGoalsGoal),
 * leave an aircraft that can no longer fly once it lands, and, when it has no target, board a nearby empty plane or
 * helicopter like vehicle with a Rotary Cannon or Bomb Bay. Goals are not saved, so they are added on every join,
 * loads from disk too.
 */
public final class ModGoalsRegistry {

    /*
        Goal priorities. The blocker runs below FloatGoal's 0, so it starts even when a priority 0 goal holds one of its
        flags. Leaving has no flags, so it runs beside the blocker. Boarding runs before the raid pathing (3) and the
        patrol (4), so it may interrupt, and needs no target, so it never competes with the attack goals.
     */
    private static final int BLOCK_PRIORITY = -1;
    private static final int LEAVE_PRIORITY = 0;
    private static final int BOARD_PRIORITY = 2;

    /**
     * Adds the aircraft goals to a pillager or vindicator joining a server level.
     *
     * @param illager the joining illager
     */
    public static void addGoals(AbstractIllager illager) {
        if (!(illager instanceof Pillager || illager instanceof Vindicator))
            return;

        GoalSelector goals = illager.goalSelector;
        goals.addGoal(BLOCK_PRIORITY, new BlockPilotGoalsGoal(illager));
        goals.addGoal(LEAVE_PRIORITY, new LeaveGroundedAircraftGoal(illager));
        goals.addGoal(BOARD_PRIORITY, new BoardCannonAircraftGoal(illager));
    }
}
