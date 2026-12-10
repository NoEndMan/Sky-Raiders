package net.flameslight.skyraiders.mobs.ai;

import immersive_aircraft.entity.AirplaneEntity;
import immersive_aircraft.entity.EngineVehicle;
import immersive_aircraft.entity.InventoryVehicleEntity;
import immersive_aircraft.entity.Rotorcraft;
import immersive_aircraft.entity.VehicleEntity;
import immersive_aircraft.entity.weapon.BombBay;
import immersive_aircraft.entity.weapon.RotaryCannon;
import immersive_aircraft.entity.weapon.Weapon;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.flameslight.skyraiders.config.CommonConfig;
import net.flameslight.skyraiders.logger.ModLogger;
import net.flameslight.skyraiders.mixin.NearestAttackableTargetGoalAccessor;
import net.flameslight.skyraiders.types.PilotState;
import net.flameslight.skyraiders.types.PilotStateHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The ai code for pillagers/vindicators that makes them able to fly and control an Immersive Aircraft vehicle, server side.
 * Called every tick by VehicleEntityPilotMixin.
 */
public final class IllagerPilotAI {

    /* Cannon timing, in ticks. */
    private static final int SHOT_INTERVAL = 3;
    private static final int BURST_SHOTS = 8;
    private static final int BURST_PAUSE = 40;

    /* Bomb attack: starts when the pilot is above its target, at any height, closer than 6 blocks sideways. */
    private static final int BOMB_DROP_DISTANCE_SQR = 6 * 6;
    /* Ticks between two volleys of one bomb attack. */
    private static final int BOMB_VOLLEY_INTERVAL = 5;

    /* Plane terrain check. */
    private static final int TERRAIN_CHECK_INTERVAL = 10;
    /* Blocks between two ground height reads ahead of the plane. */
    private static final int TERRAIN_READ_STEP = 2;
    /* Reads done after an obstructing height, in case higher terrain stands behind it. */
    private static final int READS_AFTER_OBSTRUCTION = 5;
    private static final int LOWEST_SAFE_HEIGHT_ABOVE_SURFACE = 15;
    /* Turns tried, in order, when the ground ahead is too high: 45 degrees to either side, then 90, then turning back. */
    private static final float[] TURNS = {45f, -45f, 90f, -90f, 180f};
    /* Returned by readTerrainAhead when nothing ahead blocks the plane. */
    private static final int NOT_BLOCKED = Integer.MAX_VALUE;
    private static final float TOTAL_TURN_AVOIDANCE_DEGREES = 10f;
    /* Shortest horizontal distance used for the pitch toward a target, so passes over it stay shallow. */
    private static final int TARGET_PITCH_MIN_DISTANCE = 16;
    /* Idle plane orbit: radius in blocks, and how far ahead on the circle the steering point is, in radians. */
    private static final int ORBIT_RADIUS = 40;
    private static final float ORBIT_LEAD_ANGLE = 40f * Mth.DEG_TO_RAD;
    /* A raid plane flies straight to its raid's center until it gets this close to it sideways. */
    private static final int RAID_CENTER_REACH_SQR = 6 * 6;
    /*
        Stuck recovery: a plane moving less than STUCK_SPEED blocks per tick for STUCK_TICKS ticks is turned around and
        pushed UNSTUCK_PUSH blocks per tick forward and UNSTUCK_LIFT up.
     */
    private static final float STUCK_SPEED = 0.05f;
    private static final int STUCK_TICKS = 60;
    private static final float UNSTUCK_PUSH = 0.4f;
    private static final float UNSTUCK_LIFT = 0.8f;

    /*
        Idle helicopter: height above the surface, how close it stays to its captain, and how often and how far it looks
        for a patrol captain.
     */
    private static final int HOVER_HEIGHT = 1;
    private static final int FOLLOW_DISTANCE_KEPT_FROM_TARGET_SQR = 6 * 6;
    private static final int CAPTAIN_SEARCH_INTERVAL = 40;
    private static final int CAPTAIN_SEARCH_RANGE = 48;

    /* Ticks between two isAlive checks of the followTarget or the attackerTarget. */
    private static final int IS_ALIVE_CHECK_COOLDOWN_IN_TICKS = 30;
    /* Ticks between two closestTarget searches. */
    private static final int CLOSEST_SEARCH_COOLDOWN_IN_TICKS = 30;
    /* Ticks between two open fire range checks of the targets in use (attackerTarget, followTarget, closestTarget). */
    private static final int OPEN_FIRE_RANGE_CHECK_COOLDOWN_IN_TICKS = 5;
    /* Ticks before a hit by a different attacker can replace the attackerTarget. */
    private static final int ATTACKER_SWITCH_COOLDOWN_IN_TICKS = 20;
    /* Ticks before an attacker can change the followTarget again. */
    private static final int FOLLOW_SWITCH_COOLDOWN_IN_TICKS = 300;

    /** Returned by surfaceAt when the chunk is not loaded. */
    public static final int NO_SURFACE = Integer.MIN_VALUE;
    /** Height above the ground that planes spawn at, and above the raided village that they fly to and circle at. */
    public static final int PLANES_SPAWN_HEIGHT = 26;

    /**
     * Runs one tick of the pilot controller AI
     *
     * @param vehicle the vehicle
     * @param pilot   its illager pilot
     */
    public static void tick(VehicleEntity vehicle, AbstractIllager pilot) {
        if (!(vehicle.level() instanceof ServerLevel level))
            return;

        PilotState state = ((PilotStateHolder) vehicle).skyraiders$pilotState();

        /* Every tick, so the cannons and bomb bays can fire from the pose clients draw. */
        state.recordPose(vehicle);

        /*
            The anchor is the point the vehicle circles or idles around, at the height it flies at: the raided
            village's center while in a raid (and kept after it), else the spawn position.
         */
        Raid raid = pilot.getCurrentRaid();

        if (raid != null) {
            BlockPos center = raid.getCenter();
            state.anchorSet = true;
            state.anchorX = center.getX() + 0.5;
            state.anchorY = center.getY() + PLANES_SPAWN_HEIGHT;
            state.anchorZ = center.getZ() + 0.5;
        } else if (!state.anchorSet) {
            state.anchorSet = true;
            state.anchorX = vehicle.getX();
            state.anchorY = Mth.floor(vehicle.getY());
            state.anchorZ = vehicle.getZ();
        }

        if (state.lastPilotId != pilot.getId()) {
            state.lastPilotId = pilot.getId();
            state.fireCooldown = 0;
            state.burstLeft = 0;
            state.resetTargeting();
        }

        if (vehicle instanceof EngineVehicle engine && engine.getEngineTarget() < 1f)
            engine.setEngineTarget(1f);

        /* The switch cooldowns count down every tick, so they keep running between hits. */
        if (state.attackerSwitchCooldown > 0)
            state.attackerSwitchCooldown--;
        if (state.followSwitchCooldown > 0)
            state.followSwitchCooldown--;

        /*
            On a hit on the pilot, starves vanilla's HurtByTargetGoal, so only offerAttacker would make
            the attacker the followTarget, and nearby raiders are not alerted. The vehicle ticks before its passengers,
            and this runs before the followTarget read below, so a followTarget set here starts its cooldown this tick.
         */
        LivingEntity hurtBy = pilot.getLastHurtByMob();

        if (hurtBy != null) {
            pilot.setLastHurtByMob(null);
            offerAttacker(pilot, hurtBy, state);
        }

        /*
            The followTarget, the pilot's vanilla target. It is checked with isAlive once every
            IS_ALIVE_CHECK_COOLDOWN_IN_TICKS, starting that long after it changed, never on the tick it changed.
         */
        LivingEntity followTarget = pilot.getTarget();

        if (followTarget != state.followTargetCandidate) {
            state.followTargetCandidate = followTarget;
            state.followedIsAliveCheckCooldown = IS_ALIVE_CHECK_COOLDOWN_IN_TICKS;
            /* The new followTarget's open fire range is checked by this tick's cannon handling. */
            state.followTargetInOpenFireRange = false;
            state.openFireRangeCheckCooldown = 0;
        } else if (followTarget != null && --state.followedIsAliveCheckCooldown <= 0) {
            state.followedIsAliveCheckCooldown = IS_ALIVE_CHECK_COOLDOWN_IN_TICKS;

            if (!followTarget.isAlive()) {
                pilot.setTarget(null);
                state.followTargetCandidate = null;
                followTarget = null;
            }
        }

        if (vehicle instanceof Rotorcraft)
            tickHelicopter(level, vehicle, pilot, raid, followTarget, state);
        else if (vehicle instanceof AirplaneEntity)
            tickPlane(level, vehicle, raid, followTarget, state);

        if (!(vehicle instanceof InventoryVehicleEntity armed))
            return;

        tickCannon(armed, pilot, followTarget, state);

        if (state.bombVolleysLeft > 0) {
            if (--state.bombVolleyDelay <= 0)
                dropVolley(armed, state);
        } else if (state.bombCooldown > 0)
            state.bombCooldown--;
        else if (followTarget != null)
            tickBombBay(armed, pilot, followTarget, state);
    }

    /**
     * Takes an entity that hit the pilot or its vehicle as the attackerTarget, which the cannon shoots before any other
     * target. Runs only on a hit and never calls isAlive. Raiders (every illager included, raid or not) and players the
     * pilot cannot attack are ignored. Every accepted hit also makes the attacker the followTarget, at most once every
     * FOLLOW_SWITCH_COOLDOWN_IN_TICKS.
     *
     * @param pilot    the pilot
     * @param attacker the mob or player that hit the pilot or the vehicle
     * @param state    the vehicle's controller state
     */
    public static void offerAttacker(AbstractIllager pilot, LivingEntity attacker, PilotState state) {
        if (attacker != state.attackerTarget) {
            /*
                First checks if attacker can be switched, then checks for a valid attacker.
                AbstractIllager extends Raider, so this also ignores every illager.
            */
            if ((state.attackerTarget != null && state.attackerSwitchCooldown > 0)
                    || attacker instanceof Raider
                    || (attacker instanceof Player player
                            && (player.getAbilities().invulnerable
                                || player.isSpectator()
                                || pilot.level().getDifficulty() == Difficulty.PEACEFUL)))
                return;

            state.attackerTarget = attacker;
            state.attackerSwitchCooldown = ATTACKER_SWITCH_COOLDOWN_IN_TICKS;
            state.attackerIsAliveCheckCooldown = IS_ALIVE_CHECK_COOLDOWN_IN_TICKS;

            /* No search runs while there is an attacker. The next cannon tick checks its range before it fires. */
            state.closestTarget = null;
            state.attackTargetInOpenFireRange = false;
            state.openFireRangeCheckCooldown = 0;
        }

        if (state.followSwitchCooldown <= 0 && pilot.getTarget() != attacker) {
            pilot.setTarget(attacker);
            state.followSwitchCooldown = FOLLOW_SWITCH_COOLDOWN_IN_TICKS;
        }
    }

    /**
     * Steers a helicopter like vehicle (Gyrodyne). With a target, it flies at a point above the target without ever
     * stopping, so it makes passes instead of hovering in place. Without a target, tickHelicopterIdle steers it.
     *
     * @param level   the level
     * @param vehicle the rotorcraft
     * @param pilot   its pilot
     * @param raid    the pilot's raid, or null
     * @param target  the pilot's alive target, or null
     * @param state   the controller state
     */
    private static void tickHelicopter(ServerLevel level, VehicleEntity vehicle, AbstractIllager pilot,
                                       @Nullable Raid raid, LivingEntity target, PilotState state) {
        if (target == null) {
            tickHelicopterIdle(level, vehicle, pilot, raid, state);
            return;
        }

        int id = vehicle.getId();
        double goalX = target.getX();
        double goalY = target.getY() + (id * 0.7) % 1.0 * 4.0 + 1.0;
        double goalZ = target.getZ();

        double dx = goalX - vehicle.getX();
        double dy = goalY - vehicle.getY();
        double dz = goalZ - vehicle.getZ();
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length < 1.0E-4) {
            vehicle.setInputs(0f, 0f, 0f);
            return;
        }

        float yawDiff = Mth.wrapDegrees((float) Mth.atan2(dz, dx) * Mth.RAD_TO_DEG - vehicle.getYRot() - 90f);
        /* Always flying forward, so it passes the target and turns back instead of hovering. */
        float forward = (float) ((id * 1.7) % 1.0 * 0.5 + 0.5);
        vehicle.setInputs(Mth.clamp(-yawDiff / 90f, -1f, 1f), (float) (dy / length), forward);
    }

    /**
     * Steers a helicopter like vehicle (Gyrodyne) with no target. It follows its captain (findCaptain), or else flies to
     * the raided village in a raid, else it hovers where it is. It stays 1 block higher above ground under it,
     * and keep 1 block vertical distance from the ground under it, so it does not hit a hill on the way.
     * It flies at full speed and stops once it is close to its goal.
     *
     * @param level   the level
     * @param vehicle the rotorcraft
     * @param pilot   its pilot
     * @param raid    the pilot's raid, or null
     * @param state   the controller state
     */
    private static void tickHelicopterIdle(ServerLevel level, VehicleEntity vehicle, AbstractIllager pilot,
                                           @Nullable Raid raid, PilotState state) {
        Raider captain = findCaptain(level, vehicle, pilot, raid, state);

        double goalX;
        double goalZ;
        boolean hoverInPlace = false;

        if (captain != null) {
            goalX = captain.getX();
            goalZ = captain.getZ();
        } else if (raid != null) {
            goalX = state.anchorX;
            goalZ = state.anchorZ;
        } else {
            goalX = vehicle.getX();
            goalZ = vehicle.getZ();
            hoverInPlace = true;
        }

        /* In an unloaded chunk, the ground is taken as HOVER_HEIGHT below the vehicle, so it keeps its height. */
        double fallbackGround = vehicle.getY() - HOVER_HEIGHT;
        double hoverY = getHeightAboveSurfaceAt(level, vehicle.getX(), vehicle.getZ(), fallbackGround, HOVER_HEIGHT);

        /* Hovering in place, the goal is the vehicle's own column: no second chunk lookup. */
        if (!hoverInPlace)
            hoverY = Math.max(hoverY, getHeightAboveSurfaceAt(level, goalX, goalZ, fallbackGround, HOVER_HEIGHT));

        double dx = goalX - vehicle.getX();
        double dz = goalZ - vehicle.getZ();
        double dy = hoverY - vehicle.getY();
        float vertical = Mth.clamp((float) dy * 0.5f, -1f, 1f);

        if (dx * dx + dz * dz <= FOLLOW_DISTANCE_KEPT_FROM_TARGET_SQR) {
            vehicle.setInputs(0f, vertical, 0f);
            return;
        }

        float yawDiff = Mth.wrapDegrees((float) Mth.atan2(dz, dx) * Mth.RAD_TO_DEG - vehicle.getYRot() - 90f);

        vehicle.setInputs(Mth.clamp(-yawDiff / 90f, -1f, 1f), vertical, 1f);
    }

    /**
     * Returns the captain a helicopter with no target follows. In a raid, it is the raid leader of the pilot's wave.
     * Outside a raid, it is the nearest patrol leader within 48 blocks, looked for every 2 seconds and kept while it is
     * alive. A captain riding the same vehicle is never followed.
     *
     * @param level   the level
     * @param vehicle the rotorcraft
     * @param pilot   its pilot
     * @param raid    the pilot's raid, or null
     * @param state   the controller state, which keeps the found patrol leader
     * @return the captain, or null when there is none
     */
    @Nullable
    private static Raider findCaptain(ServerLevel level, VehicleEntity vehicle, AbstractIllager pilot,
                                      @Nullable Raid raid, PilotState state) {
        if (raid != null) {
            Raider leader = raid.getLeader(pilot.getWave());
            return isFollowable(leader, vehicle) ? leader : null;
        }

        if (isFollowable(state.captain, vehicle))
            return state.captain;

        state.captain = null;

        long gameTime = level.getGameTime();

        if (gameTime < state.nextCaptainSearchTick)
            return null;

        state.nextCaptainSearchTick = gameTime + CAPTAIN_SEARCH_INTERVAL;

        List<Raider> leaders = level.getEntitiesOfClass(Raider.class,
                vehicle.getBoundingBox().inflate(CAPTAIN_SEARCH_RANGE),
                raider -> raider.isPatrolLeader() && isFollowable(raider, vehicle));
        double nearestSqr = Double.MAX_VALUE;

        for (Raider leader : leaders) {
            double distanceSqr = leader.distanceToSqr(vehicle);

            if (distanceSqr < nearestSqr) {
                nearestSqr = distanceSqr;
                state.captain = leader;
            }
        }

        return state.captain;
    }

    /**
     * Tells whether a captain can be followed: alive and not riding the follower's own vehicle.
     *
     * @param captain the captain, or null
     * @param vehicle the follower's vehicle
     * @return true when it can be followed
     */
    private static boolean isFollowable(@Nullable Raider captain, VehicleEntity vehicle) {
        return captain != null && captain.isAlive() && captain.getVehicle() != vehicle;
    }

    /**
     * Steers a plane toward its target, or else circles the raided village or its spawn point, and keeps it above the
     * terrain ahead. In a raid, the plane first flies straight to the raid's center and does not chase targets on the
     * way (its cannon and bombs still fire at them). Once within 16 blocks of the center, it fights and circles as
     * usual. A stuck plane is pushed out first (tickStuckRecovery).
     *
     * @param level   the level
     * @param vehicle the airplane
     * @param raid    the pilot's raid, or null
     * @param target  the pilot's alive target, or null
     * @param state   the controller state
     */
    private static void tickPlane(ServerLevel level,
                                  VehicleEntity vehicle,
                                  @Nullable Raid raid,
                                  LivingEntity target,
                                  PilotState state) {
        if (tickStuckRecovery(vehicle, state))
            return;

        long gameTime = level.getGameTime();

        if (gameTime >= state.nextTerrainCheckTick || vehicle.horizontalCollision)
            checkTerrain(level, vehicle, state, gameTime);

        boolean flyingToRaidCenter = raid != null && !state.raidGoalReached;

        if (flyingToRaidCenter) {
            double centerDx = state.anchorX - vehicle.getX();
            double centerDz = state.anchorZ - vehicle.getZ();

            if (centerDx * centerDx + centerDz * centerDz <= RAID_CENTER_REACH_SQR) {
                state.raidGoalReached = true;
                flyingToRaidCenter = false;
            }
        }
        /* The target the plane steers after: none while it still flies to its raid's center. */
        LivingEntity steerTarget = flyingToRaidCenter ? null : target;

        double goalX;
        double goalY;
        double goalZ;

        if (flyingToRaidCenter) {
            goalX = state.anchorX;
            goalY = state.anchorY;
            goalZ = state.anchorZ;
        } else if (steerTarget != null) {
            /* Close in on the target's height, but never below the lowest safe height above the terrain. */
            goalX = steerTarget.getX();
            goalY = Math.max(steerTarget.getY(), state.minY);
            goalZ = steerTarget.getZ();
        } else {
            /* Idle: circle the anchor, steering to a point ahead on the circle. */
            float angle = (float) Mth.atan2(vehicle.getZ() - state.anchorZ, vehicle.getX() - state.anchorX)
                    + ORBIT_LEAD_ANGLE;

            goalX = state.anchorX + Mth.cos(angle) * ORBIT_RADIUS;
            goalY = state.anchorY;
            goalZ = state.anchorZ + Mth.sin(angle) * ORBIT_RADIUS;
        }

        double dx = goalX - vehicle.getX();
        double dy = goalY - vehicle.getY();
        double dz = goalZ - vehicle.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float inputYaw = !Float.isNaN(state.avoidHeading)
                ? getSteeringStrength(state.avoidHeading - vehicle.getYRot())
                : getSteeringStrength((float) Mth.atan2(dz, dx) * Mth.RAD_TO_DEG - 90f - vehicle.getYRot());
        float elevator;

        if (vehicle.getY() < state.minY)
            elevator = getElevator(-30f, vehicle.getXRot());
        else if (steerTarget != null) {
            /*
                Pitch toward the goal height. The horizontal distance is at least TARGET_PITCH_MIN_DISTANCE, so the
                pitch stays moderate while passing over the target instead of diving or climbing steeply.
            */
            double pitchDistance = Math.max(horizontal, TARGET_PITCH_MIN_DISTANCE);
            elevator = getElevator(Mth.clamp((float) -Mth.atan2(dy, pitchDistance) * Mth.RAD_TO_DEG, -30f, 30f),
                    vehicle.getXRot());
        } else {
            elevator = getElevator(Mth.clamp((float) -Mth.atan2(dy, horizontal) * Mth.RAD_TO_DEG, -25f, 10f),
                    vehicle.getXRot());
        }

        /* Every 40 ticks. The arguments are only built when isDebugMod is on. */
        if (vehicle.tickCount % 40 == 0 && CommonConfig.isDebugMod()) {
            EngineVehicle engine = (EngineVehicle) vehicle;
            ModLogger.debug("Plane {} pilot={} local={} mode={} target={} goal=({}, {}, {}) yaw={} pitch={} turn={}"
                            + " inputYaw={} elevator={} y={} minY={} onGround={} speed={} engineTarget={} enginePower={}"
                            + " fuelUtilization={}",
                    vehicle.getId(), vehicle.getControllingPassenger(), vehicle.isControlledByLocalInstance(),
                    flyingToRaidCenter ? "raidCenter" : steerTarget != null ? "target" : "orbit", target, Math.round(goalX),
                    Math.round(goalY),
                    Math.round(goalZ), Math.round(vehicle.getYRot()), Math.round(vehicle.getXRot()), state.avoidHeading,
                    inputYaw, elevator, Math.round(vehicle.getY()), state.minY, vehicle.onGround(),
                    vehicle.getDeltaMovement().length(), engine.getEngineTarget(), engine.getEnginePower(),
                    engine.getFuelUtilization());
        }

        vehicle.setInputs(inputYaw, 0f, elevator);
    }

    /**
     * Frees a stuck plane. A plane needs forward speed to fly, so one stuck on the ground against a slope or under a
     * tree cannot take off by itself. When it has barely moved for 3 seconds, it is turned around and pushed forward
     * and up, so it gets clear and can fly again.
     *
     * @param vehicle the plane
     * @param state   the controller state
     * @return true when the plane was pushed this tick, so no other input is given
     */
    private static boolean tickStuckRecovery(VehicleEntity vehicle, PilotState state) {
        double movedX = vehicle.getX() - state.lastX;
        double movedZ = vehicle.getZ() - state.lastZ;

        state.lastX = vehicle.getX();
        state.lastZ = vehicle.getZ();

        if (movedX * movedX + movedZ * movedZ >= STUCK_SPEED * STUCK_SPEED) {
            state.stuckTicks = 0;
            return false;
        }
        if (++state.stuckTicks < STUCK_TICKS)
            return false;

        state.stuckTicks = 0;

        float yaw = Mth.wrapDegrees(vehicle.getYRot() + 180f);
        float radians = yaw * Mth.DEG_TO_RAD;

        vehicle.setYRot(yaw);
        vehicle.setDeltaMovement(-Mth.sin(radians) * UNSTUCK_PUSH, UNSTUCK_LIFT, Mth.cos(radians) * UNSTUCK_PUSH);
        /* The old terrain turn belonged to the old heading, the next tick looks again along the new one. */
        state.avoidHeading = Float.NaN;
        state.nextTerrainCheckTick = 0;
        ModLogger.debug("Plane {}: stuck, pushed out", vehicle.getId());

        return true;
    }

    /**
     * Turns "how far the plane still has to turn" into the strength of its left/right steering.
     *
     * @param yawDiff the angle between where the plane points now and where it should point, in degrees.
     * @return the yaw input
     */
    private static float getSteeringStrength(float yawDiff) {
        return -Mth.clamp(Mth.wrapDegrees(yawDiff) / 60f, -0.8f, 0.8f);
    }

    /**
     * Turns a wanted pitch into the plane's elevator input - What makes a plane climb or dive.
     * Limited so the plane never points too steeply up or down.
     *
     * @param targetPitch the wanted pitch in degrees, negative is nose up
     * @param pitch       the current pitch in degrees
     * @return the elevator input
     */
    private static float getElevator(float targetPitch, float pitch) {
        float elevator = (targetPitch - pitch) * 0.04f;
        if (pitch < -45f)
            elevator = Math.max(elevator, 0.1f);
        if (pitch > 45f)
            elevator = Math.min(elevator, -0.3f);
        return Mth.clamp(elevator, -0.8f, 0.8f);
    }

    /**
     * Reads the ground ahead along the plane's heading (readTerrainAhead). The lowest safe height is set above the
     * highest ground read, so the plane climbs over it. When the plane cannot climb over an obstructing height before
     * it gets there, or it hit a wall, it turns instead (pickTurnWhenBlockedByTerrain).
     *
     * @param level    the level
     * @param vehicle  the plane
     * @param state    the controller state
     * @param gameTime the current game time
     */
    private static void checkTerrain(ServerLevel level, VehicleEntity vehicle, PilotState state, long gameTime) {
        state.nextTerrainCheckTick = gameTime + TERRAIN_CHECK_INTERVAL;

        int maxHeight = level.getMaxBuildHeight() - 8;
        float far = CommonConfig.LOOK_AHEAD_FAR.get().floatValue();
        float heading = Float.isNaN(state.avoidHeading) ? vehicle.getYRot() : state.avoidHeading;
        /* Height the plane can climb for every block it flies forward. */
        float climbPerBlock = (float) (CommonConfig.MAX_CLIMB_PER_TICK.get()
                / Math.max(vehicle.getDeltaMovement().horizontalDistance(), 0.1));
        int blockedAt = readTerrainAhead(level, vehicle, heading, far, maxHeight, climbPerBlock, state);

        if (!vehicle.horizontalCollision && blockedAt == NOT_BLOCKED) {
            /* A turn in progress is ended only once the plane has turned to it. */
            if (!Float.isNaN(state.avoidHeading)
                    && Math.abs(Mth.wrapDegrees(vehicle.getYRot() - state.avoidHeading)) < TOTAL_TURN_AVOIDANCE_DEGREES)
                state.avoidHeading = Float.NaN;
            return;
        }

        /* A turn in progress is finished first, the next check looks along the new heading. */
        if (Float.isNaN(state.avoidHeading)
                || Math.abs(Mth.wrapDegrees(vehicle.getYRot() - state.avoidHeading)) < TOTAL_TURN_AVOIDANCE_DEGREES)
            state.avoidHeading = Mth.wrapDegrees(heading
                    + pickTurnWhenBlockedByTerrain(level, vehicle, heading, far, maxHeight, climbPerBlock));
    }

    /**
     * Reads the ground height every 2 blocks along a heading, up to the far look-ahead distance. A ground height is
     * obstructing when it is higher than the plane. After the first obstructing height, the reading goes on for 5 more reads, in case a higher pillar or terrain stands behind it.
     * Each higher obstructing height found starts the 5 reads again, then the reading stops. Reads in unloaded chunks
     * are skipped.
     *
     * @param level         the level
     * @param vehicle       the plane
     * @param heading       the heading to read along, in degrees
     * @param far           the far look-ahead distance
     * @param maxHeight     the highest height a plane may fly at
     * @param climbPerBlock the height the plane can climb for every block it flies forward
     * @param state         the controller state to set the lowest safe height in, above the highest ground read and
     *                      the ground below the plane, or null to leave it unchanged
     * @return the distance of the first obstructing height the plane cannot climb over before it gets there, or
     * NOT_BLOCKED when there is none
     */
    private static int readTerrainAhead(ServerLevel level, VehicleEntity vehicle, float heading, float far,
                                        int maxHeight, float climbPerBlock, @Nullable PilotState state) {
        float radians = heading * Mth.DEG_TO_RAD;
        float stepX = -Mth.sin(radians) * TERRAIN_READ_STEP;
        float stepZ = Mth.cos(radians) * TERRAIN_READ_STEP;
        double x = vehicle.getX();
        double y = vehicle.getY();
        double z = vehicle.getZ();

        int blockedAt = NOT_BLOCKED;
        int highestAhead = NO_SURFACE;
        /* Reads left after an obstructing height, -1 while none was found. The reading stops at 0. */
        int readsLeft = -1;

        for (int distance = TERRAIN_READ_STEP; distance <= far && readsLeft != 0; distance += TERRAIN_READ_STEP) {
            x += stepX;
            z += stepZ;

            if (readsLeft > 0)
                readsLeft--;

            int surface = getSurfaceHeightAt(level, x, z);

            if (surface == NO_SURFACE)
                continue;

            boolean obstructing = surface + LOWEST_SAFE_HEIGHT_ABOVE_SURFACE > y;

            if (surface > highestAhead) {
                highestAhead = surface;

                if (obstructing)
                    readsLeft = READS_AFTER_OBSTRUCTION;
            }
            if (obstructing && blockedAt == NOT_BLOCKED && isBlocked(surface, maxHeight, y, distance * climbPerBlock))
                blockedAt = distance;
        }

        if (state != null) {
            int highest = Math.max(getSurfaceHeightAt(level, vehicle.getX(), vehicle.getZ()), highestAhead);

            if (highest != NO_SURFACE)
                state.minY = Math.min(highest + LOWEST_SAFE_HEIGHT_ABOVE_SURFACE, maxHeight);
        }

        return blockedAt;
    }

    /**
     * Picks the direction to turn when the ground ahead blocks the plane. Runs the same height reading as the terrain
     * check (readTerrainAhead) along each turn in TURNS, in order. The first turn with no blocking ground is picked
     * right away. When every turn is blocked, the one whose blocking ground is farthest away is picked.
     *
     * @param level         the level
     * @param vehicle       the plane
     * @param heading       the current heading in degrees
     * @param far           the far look-ahead distance
     * @param maxHeight     the highest height a plane may fly at
     * @param climbPerBlock the height the plane can climb for every block it flies forward
     * @return the picked turn, in degrees
     */
    private static float pickTurnWhenBlockedByTerrain(ServerLevel level, VehicleEntity vehicle, float heading,
                                                      float far, int maxHeight, float climbPerBlock) {
        float picked = TURNS[0];
        int pickedBlockedAt = 0;

        for (float turn : TURNS) {
            int blockedAt = readTerrainAhead(level, vehicle, heading + turn, far, maxHeight, climbPerBlock, null);

            if (blockedAt == NOT_BLOCKED)
                return turn;
            if (blockedAt > pickedBlockedAt) {
                picked = turn;
                pickedBlockedAt = blockedAt;
            }
        }

        return picked;
    }

    /**
     * Tells whether the plane cannot fly over the ground ahead: the safe height above it is over the highest height a
     * plane may fly at, or the plane cannot climb that high before it gets there.
     *
     * @param surface   the surface height ahead
     * @param maxHeight the highest height a plane may fly at
     * @param y         the plane's height
     * @param maxClimb  the height the plane can climb before it gets there
     * @return true when the plane must turn away from it
     */
    private static boolean isBlocked(int surface, int maxHeight, double y, float maxClimb) {
        int safeHeight = surface + LOWEST_SAFE_HEIGHT_ABOVE_SURFACE;

        return safeHeight > maxHeight || safeHeight - y > maxClimb;
    }

    /**
     * Returns the height of the first free block above the ground at a point. Only reads chunks that are already
     * loaded, so no chunk is ever loaded or generated.
     *
     * @param level the level
     * @param x     the point X
     * @param z     the point Z
     * @return the surface height, NO_SURFACE when the chunk is not loaded
     */
    public static int getSurfaceHeightAt(ServerLevel level, double x, double z) {
        int blockX = Mth.floor(x);
        int blockZ = Mth.floor(z);
        LevelChunk chunk = level.getChunkSource().getChunkNow(blockX >> 4, blockZ >> 4);

        return chunk == null
                ? NO_SURFACE
                : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, blockX & 15, blockZ & 15) + 1;
    }

    /**
     * Returns the height that is the number of blocks above the surface at a point. When the point's chunk is not
     * loaded, the given fallback surface height is used instead.
     *
     * @param level          the level
     * @param x              the point X
     * @param z              the point Z
     * @param fallbackGround the surface height to use when the point's chunk is not loaded
     * @param heightAbove    the number of blocks above the surface
     * @return the height above the surface
     */
    public static double getHeightAboveSurfaceAt(ServerLevel level,
                                                 double x,
                                                 double z,
                                                 double fallbackGround,
                                                 int heightAbove) {
        int surface = getSurfaceHeightAt(level, x, z);

        return (surface == NO_SURFACE ? fallbackGround : surface) + heightAbove;
    }

    /**
     * Picks the cannon target by priority (attackerTarget, then followTarget in open fire range, then closestTarget),
     * turns the rotary cannons toward it, and fires them in bursts when it is in open fire range and in sight. Shots
     * start from the drawn pose once it is known (BulletWeaponDrawnMuzzleMixin) and use no ammo (BulletWeaponAmmoMixin).
     *
     * @param vehicle      the vehicle
     * @param pilot        its pilot
     * @param followTarget the pilot's followTarget, or null
     * @param state        the pilot's state
     */
    private static void tickCannon(InventoryVehicleEntity vehicle, AbstractIllager pilot,
                                   @Nullable LivingEntity followTarget, PilotState state) {
        /* Each tick either counts the cooldown down or may fire. The cannon target is updated every tick. */
        boolean canFire = state.fireCooldown <= 0;

        if (!canFire)
            state.fireCooldown--;

        boolean drawn = state.hasDrawnPose();
        boolean openFireRangeTick = --state.openFireRangeCheckCooldown <= 0;
        double openFireRangeSqr = -1.0;

        if (openFireRangeTick)
            state.openFireRangeCheckCooldown = OPEN_FIRE_RANGE_CHECK_COOLDOWN_IN_TICKS;
        if (state.closestSearchCooldown > 0)
            state.closestSearchCooldown--;

        LivingEntity attacker = state.attackerTarget;

        if (attacker != null) {
            boolean keep = true;

            if (openFireRangeTick) {
                openFireRangeSqr = getOpenFireRangeSqr(vehicle);
                state.attackTargetInOpenFireRange = getDistanceSqrFromDrawnPose(attacker, vehicle, state, drawn) <= openFireRangeSqr;
                keep = state.attackTargetInOpenFireRange;
            }

            if (keep && --state.attackerIsAliveCheckCooldown <= 0) {
                state.attackerIsAliveCheckCooldown = IS_ALIVE_CHECK_COOLDOWN_IN_TICKS;
                keep = attacker.isAlive();
            }

            /* The existing sight gate, on the same ticks as before, now clearing the attacker. */
            if (keep && canFire && state.attackTargetInOpenFireRange && !pilot.getSensing().hasLineOfSight(attacker))
                keep = false;

            if (!keep) {
                attacker = null;
                state.attackerTarget = null;
                state.attackTargetInOpenFireRange = false;
                /* The followTarget's range is checked, and the closestTarget searched when it is needed, this tick. */
                openFireRangeTick = true;
                state.openFireRangeCheckCooldown = OPEN_FIRE_RANGE_CHECK_COOLDOWN_IN_TICKS;
                state.closestSearchCooldown = 0;
            }
        }

        LivingEntity cannonTarget = attacker;
        boolean inOpenFireRange = state.attackTargetInOpenFireRange;

        if (attacker == null) {
            if (followTarget != null && openFireRangeTick) {
                if (openFireRangeSqr < 0.0)
                    openFireRangeSqr = getOpenFireRangeSqr(vehicle);

                state.followTargetInOpenFireRange = getDistanceSqrFromDrawnPose(followTarget, vehicle, state, drawn) <= openFireRangeSqr;
            }

            if (followTarget != null && state.followTargetInOpenFireRange) {
                cannonTarget = followTarget;
                inOpenFireRange = true;
            } else {
                /* The closestTarget, searched and range checked only while it is the one in use. */
                LivingEntity closest = state.closestTarget;

                if (state.closestSearchCooldown <= 0) {
                    state.closestSearchCooldown = CLOSEST_SEARCH_COOLDOWN_IN_TICKS;

                    if (openFireRangeSqr < 0.0)
                        openFireRangeSqr = getOpenFireRangeSqr(vehicle);

                    closest = findClosestInOpenFireRange(pilot, vehicle.level(),
                            drawn ? state.drawnX() : vehicle.getX(),
                            drawn ? state.drawnY() : vehicle.getY(),
                            drawn ? state.drawnZ() : vehicle.getZ(), openFireRangeSqr);
                    state.closestTarget = closest;
                    /* A target found by the search was in range at pick time, so it needs no extra distance check. */
                    state.attackTargetInOpenFireRange = closest != null;
                } else if (closest != null && openFireRangeTick) {
                    if (openFireRangeSqr < 0.0)
                        openFireRangeSqr = getOpenFireRangeSqr(vehicle);
                    state.attackTargetInOpenFireRange = getDistanceSqrFromDrawnPose(closest, vehicle, state, drawn) <= openFireRangeSqr;
                }

                cannonTarget = closest;
                inOpenFireRange = state.attackTargetInOpenFireRange;
            }
        }

        PilotStateHolder holder = (PilotStateHolder) vehicle;

        if (cannonTarget == null) {
            holder.skyraiders$setCannonTarget(PilotStateHolder.NO_CANNON_TARGET);
            return;
        }

        holder.skyraiders$setCannonTarget(cannonTarget.getId());

        /* A closestTarget out of open fire range is kept but not shot. The attacker's sight was checked above. */
        if (!canFire
                || !inOpenFireRange
                || (attacker == null && !pilot.getSensing().hasLineOfSight(cannonTarget)))
            return;

        Matrix4f transform = null;
        Vec3 speed = null;
        float spreadX = 0f;
        float spreadY = 0f;
        float spreadZ = 0f;
        boolean fired = false;

        try {
            for (Map.Entry<Integer, List<Weapon>> slot : vehicle.getWeapons().entrySet()) {
                List<Weapon> weapons = slot.getValue();

                for (int index = 0; index < weapons.size(); index++) {
                    if (!(weapons.get(index) instanceof RotaryCannon cannon))
                        continue;

                    if (transform == null) {
                        if (drawn) {
                            transform = state.drawnTransform();
                            /* Read by BulletWeaponDrawnMuzzleMixin during the fireWeapon calls below. */
                            holder.skyraiders$setShotTransform(transform);
                        } else
                            transform = vehicle.getVehicleTransform();

                        speed = vehicle.getSpeedVector();
                        RandomSource random = pilot.getRandom();
                        /* One random offset per shot, as a fraction of the distance, so every cannon spreads the same way. */
                        spreadX = (random.nextFloat() - 0.5f) * 0.1f;
                        spreadY = (random.nextFloat() - 0.5f) * 0.1f;
                        spreadZ = (random.nextFloat() - 0.5f) * 0.1f;
                    }

                    Vector4f muzzle = ImmersiveAircraftAccessor.cannonMuzzle(cannon, transform);
                    double dx = cannonTarget.getX() - muzzle.x();
                    double dy = cannonTarget.getEyeY() - muzzle.y();
                    double dz = cannonTarget.getZ() - muzzle.z();
                    double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

                    if (distance < 1.0E-4)
                        continue;

                    /* Unit aim with spread, at bullet speed, minus the vehicle velocity the bullet inherits. */
                    Vector3f direction = new Vector3f(
                            (float) (dx / distance + spreadX),
                            (float) (dy / distance + spreadY),
                            (float) (dz / distance + spreadZ))
                            .normalize()
                            .mul(cannon.getVelocity())
                            .sub((float) speed.x, (float) speed.y, (float) speed.z).normalize();

                    vehicle.fireWeapon(slot.getKey(), index, direction);
                    fired = true;
                }
            }
        } finally {
            if (drawn)
                holder.skyraiders$setShotTransform(null);
        }

        if (!fired)
            return;

        if (state.burstLeft <= 0)
            state.burstLeft = BURST_SHOTS;
        state.burstLeft--;
        /* Minus one: the tick that counts the cooldown down to 0 is not a firing tick. */
        state.fireCooldown = (state.burstLeft > 0 ? SHOT_INTERVAL : BURST_PAUSE) - 1;
    }

    /**
     * Finds the closest mob or player within open fire range that the pilot's own target goals
     * (NearestAttackableTargetGoal, modded ones included) would attack. The entity search filter runs lock-free checks
     * only, distance first and type second. A nearest-first scan with no sort then tests each candidate with its goal's
     * vanilla targeting conditions (alive, canAttack and sight), usually only the first one.
     *
     * @param pilot            the pilot
     * @param level            the level
     * @param x                the search centre X, the drawn pose, or the vehicle before the drawn pose is known
     * @param y                the search centre Y, the drawn pose, or the vehicle before the drawn pose is known
     * @param z                the search centre Z, the drawn pose, or the vehicle before the drawn pose is known
     * @param openFireRangeSqr the open fire range, squared
     * @return the closest valid target, or null when there is none
     */
    @Nullable
    private static LivingEntity findClosestInOpenFireRange(AbstractIllager pilot, Level level, double x, double y,
                                                           double z, double openFireRangeSqr) {
        Set<WrappedGoal> goals = pilot.targetSelector.getAvailableGoals();
        Class<?>[] types = new Class<?>[goals.size()];
        TargetingConditions[] conditions = new TargetingConditions[goals.size()];
        int count = 0;

        for (WrappedGoal wrapped : goals)
            if (wrapped.getGoal() instanceof NearestAttackableTargetGoalAccessor goal) {
                types[count] = goal.skyraiders$targetType();
                conditions[count] = goal.skyraiders$targetConditions();
                count++;
            }

        if (count == 0)
            return null;

        int typeCount = count;
        double openFireRange = Math.sqrt(openFireRangeSqr);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(x - openFireRange, y - openFireRange, z - openFireRange,
                        x + openFireRange, y + openFireRange, z + openFireRange),
                entity -> entity.distanceToSqr(x, y, z) <= openFireRangeSqr
                        && typeIndex(entity, types, typeCount) >= 0);

        for (int left = candidates.size(); left > 0; left--) {
            int nearest = -1;
            double nearestSqr = Double.MAX_VALUE;

            for (int i = 0; i < candidates.size(); i++) {
                LivingEntity candidate = candidates.get(i);

                if (candidate == null)
                    continue;

                double distanceSqr = candidate.distanceToSqr(x, y, z);

                if (distanceSqr < nearestSqr) {
                    nearestSqr = distanceSqr;
                    nearest = i;
                }
            }

            LivingEntity candidate = candidates.get(nearest);

            if (conditions[typeIndex(candidate, types, typeCount)].test(pilot, candidate))
                return candidate;

            candidates.set(nearest, null);
        }

        return null;
    }

    private static double getOpenFireRangeSqr(InventoryVehicleEntity vehicle) {
        double openFireRange = CommonConfig.cannonOpenFireRange(ImmersiveAircraftAccessor.typeOf(vehicle));
        return openFireRange * openFireRange;
    }

    /**
     * Returns an entity's squared distance from the vehicle's drawn pose, or from the vehicle itself before the drawn
     * pose is known.
     *
     * @param entity  the entity
     * @param vehicle the vehicle
     * @param state   the vehicle's controller state
     * @param drawn   whether the drawn pose is known
     * @return the squared distance
     */
    private static double getDistanceSqrFromDrawnPose(LivingEntity entity, InventoryVehicleEntity vehicle,
                                                      PilotState state, boolean drawn) {
        return drawn
                ? entity.distanceToSqr(state.drawnX(), state.drawnY(), state.drawnZ())
                : entity.distanceToSqr(vehicle);
    }

    /**
     * Returns the index of the first target type an entity is an instance of.
     * findClosestInOpenFireRange helper.
     *
     * @param entity the entity
     * @param types  the target types
     * @param count  how many entries of types are set
     * @return the index, or -1 when it matches none
     */
    private static int typeIndex(LivingEntity entity, Class<?>[] types, int count) {
        for (int i = 0; i < count; i++)
            if (types[i].isInstance(entity))
                return i;

        return -1;
    }

    /**
     * Starts a bomb attack when the pilot is above its target (at any height), less than 6 blocks from it sideways,
     * and the vehicle has a bomb bay. Once the drawn pose is known, the aiming is from where clients draw the vehicle,
     * since the bombs drop from there. An attack drops bombVolleysPerAttack volleys from every bomb bay, a quarter
     * second apart. Ammo is not used (BulletWeaponAmmoMixin).
     *
     * @param vehicle the armed vehicle
     * @param pilot   its pilot
     * @param target  the pilot's alive target
     * @param state   the controller state
     */
    private static void tickBombBay(InventoryVehicleEntity vehicle, AbstractIllager pilot, LivingEntity target,
                                    PilotState state) {
        boolean drawn = state.hasDrawnPose();
        double dx = target.getX() - (drawn ? state.drawnX() : pilot.getX());
        double dz = target.getZ() - (drawn ? state.drawnZ() : pilot.getZ());
        double y = drawn ? state.drawnY() : pilot.getY();

        if (y <= target.getY() || dx * dx + dz * dz >= BOMB_DROP_DISTANCE_SQR || !hasBombBay(vehicle))
            return;

        int volleys = CommonConfig.BOMB_VOLLEYS_PER_ATTACK.get();

        ModLogger.debug("Bombs {}: attack started, {} volleys, sideways distance {}", vehicle.getId(), volleys,
                Math.sqrt(dx * dx + dz * dz));
        state.bombVolleysLeft = volleys;
        dropVolley(vehicle, state);
    }

    /**
     * Tells whether a vehicle has a bomb bay mounted.
     *
     * @param vehicle the vehicle
     * @return true when one of its weapons is a bomb bay
     */
    private static boolean hasBombBay(InventoryVehicleEntity vehicle) {
        for (List<Weapon> weapons : vehicle.getWeapons().values())
            for (Weapon weapon : weapons)
                if (weapon instanceof BombBay)
                    return true;
        return false;
    }

    /**
     * Drops one bomb from every bomb bay of the vehicle. Once the drawn pose is known, the bombs drop from where
     * clients draw the vehicle (BulletWeaponDrawnMuzzleMixin), else from the vehicle itself. After the attack's last
     * volley, waits bombCooldownSeconds before the next attack.
     *
     * @param vehicle the armed vehicle
     * @param state   the controller state
     */
    private static void dropVolley(InventoryVehicleEntity vehicle, PilotState state) {
        PilotStateHolder holder = (PilotStateHolder) vehicle;
        boolean drawn = state.hasDrawnPose();

        /* Read by BulletWeaponDrawnMuzzleMixin during the fireWeapon calls below. */
        if (drawn)
            holder.skyraiders$setShotTransform(state.drawnTransform());

        /*
            A bomb bay drops straight down, the direction only scales its zero launch velocity. A new vector per bomb,
            because firing changes the vector it is given.
         */
        try {
            for (Map.Entry<Integer, List<Weapon>> slot : vehicle.getWeapons().entrySet()) {
                List<Weapon> weapons = slot.getValue();

                for (int index = 0; index < weapons.size(); index++)
                    if (weapons.get(index) instanceof BombBay)
                        vehicle.fireWeapon(slot.getKey(), index, new Vector3f(0f, -1f, 0f));
            }
        } finally {
            if (drawn)
                holder.skyraiders$setShotTransform(null);
        }

        state.bombVolleysLeft--;
        state.bombVolleyDelay = BOMB_VOLLEY_INTERVAL;
        /* Minus one: the tick that counts the cooldown down to 0 is not a drop tick. */

        if (state.bombVolleysLeft <= 0)
            state.bombCooldown = CommonConfig.BOMBS_ATTACK_COOLDOWN_IN_SECONDS.get() * 20 - 1;
    }
}
