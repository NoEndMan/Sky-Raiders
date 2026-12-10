package net.flameslight.skyraiders.types;

import immersive_aircraft.entity.VehicleEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.raid.Raider;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Controller state of one illager-flown vehicle, kept on the vehicle by VehicleEntityPilotMixin and never saved.
 * Also keeps the vehicle's last poses, so the cannons and bomb bays fire from where clients draw the vehicle.
 */
public final class PilotState {
    /**
     * Ticks between the vehicle's server pose and the pose clients draw. Clients smooth a remote vehicle toward each
     * position update over 10 ticks, and the pilot AI reads the pose one tick late.
     */
    public static final int DRAWN_DELAY_TICKS = 9;

    /* Floats per recorded pose: x, y, z, yRot, xRot, roll. */
    private static final int POSE_STRIDE = 6;
    private static final int POSE_ENTRIES = DRAWN_DELAY_TICKS + 1;

    /* Ring buffer of the last POSE_ENTRIES poses. */
    private final float[] poses = new float[POSE_ENTRIES * POSE_STRIDE];
    /* Next entry to write. Once the buffer is full, it is also the oldest entry, the drawn pose. */
    private int poseHead;
    /* Consecutive poses recorded, up to POSE_ENTRIES. */
    private int poseCount;
    /* Vehicle tickCount of the last recorded pose. */
    private int poseTick = Integer.MIN_VALUE;
    /* Reused drawn transform, and the poseTick it was built for. */
    private final Matrix4f drawnTransform = new Matrix4f();
    private int drawnTransformTick = Integer.MIN_VALUE;

    /** Ticks until the cannon may fire again. */
    public int fireCooldown;
    /** Cannon shots left in the current burst. */
    public int burstLeft;
    /** Ticks until the bomb bay may start a new attack. */
    public int bombCooldown;
    /** Bomb bay volleys left in the current attack. */
    public int bombVolleysLeft;
    /** Ticks until the next volley of the current attack. */
    public int bombVolleyDelay;
    /**
     * Entity id of the pilot the state belongs to, Integer.MIN_VALUE when it has no pilot. A different pilot resets the
     * burst and the targeting state.
     */
    public int lastPilotId = Integer.MIN_VALUE;
    /** Whether the anchor was set. */
    public boolean anchorSet;
    /**
     * The anchor is the point the vehicle circles or idles around: the raided village's center while in a
     * raid (kept after the raid is gone), else the spawn position.
     */
    public double anchorX;
    public double anchorZ;
    /** Anchor Y, the height planes fly at around the anchor: 26 blocks above the raided village, else the spawn height. */
    public int anchorY;
    /** Lowest safe height from the last terrain check (planes). */
    public int minY = Integer.MIN_VALUE;
    /** Game time of the next terrain check (planes). */
    public long nextTerrainCheckTick;
    /** Heading in degrees of an active terrain turn, NaN when no turn is active (planes). */
    public float avoidHeading = Float.NaN;
    /** Whether a raid plane has reached its raid's center, after which it fights and circles as usual (planes). */
    public boolean raidGoalReached;
    /** Ticks in a row the plane has barely moved, for the stuck recovery (planes). */
    public int stuckTicks;
    /** Plane X at the previous controller tick, for the stuck recovery. */
    public double lastX = Double.NaN;
    /** Plane Z at the previous controller tick, for the stuck recovery. */
    public double lastZ = Double.NaN;
    /** The captain a helicopter follows when idle, or null. */
    @Nullable
    public Raider captain;
    /** Game time of the next search for a patrol captain (helicopters out of a raid). */
    public long nextCaptainSearchTick;

    /** The followTarget (the pilot's vanilla target) the isAlive cooldown belongs to, or null. */
    @Nullable
    public LivingEntity followTargetCandidate;
    /** Ticks until the followTarget's next isAlive check. */
    public int followedIsAliveCheckCooldown;
    /** Ticks until an attacker can change the followTarget again. */
    public int followSwitchCooldown;
    /** The last mob or player that hit the pilot or the vehicle, shot instead of closestTarget, or null. */
    @Nullable
    public LivingEntity attackerTarget;
    /** Ticks until a hit by a different attacker can replace attackerTarget. */
    public int attackerSwitchCooldown;
    /** Ticks until attackerTarget's next isAlive check. */
    public int attackerIsAliveCheckCooldown;
    /** The closest mob or player in open fire range that the pilot's target goals would attack, or null. */
    @Nullable
    public LivingEntity closestTarget;
    /** Ticks until the next closestTarget search. 0, so the first search runs on the pilot's first tick. */
    public int closestSearchCooldown;
    /** Ticks until the next open fire range check of the targets in use. */
    public int openFireRangeCheckCooldown;
    /** Whether the attack target in use (attackerTarget or closestTarget) was in open fire range at its last check. */
    public boolean attackTargetInOpenFireRange;
    /** Whether the followTarget was in open fire range at its last check. The cannon prefers it to closestTarget. */
    public boolean followTargetInOpenFireRange;

    /**
     * Records the vehicle's pose of this tick. Starts the history over when the previous tick was not recorded, so
     * the drawn pose is always DRAWN_DELAY_TICKS consecutive ticks old.
     *
     * @param vehicle the vehicle, recorded once per tick
     */
    public void recordPose(VehicleEntity vehicle) {
        int tick = vehicle.tickCount;

        if (tick != this.poseTick + 1)
            this.poseCount = 0;

        this.poseTick = tick;

        int i = this.poseHead * POSE_STRIDE;
        float[] p = this.poses;

        p[i] = (float) vehicle.getX();
        p[i + 1] = (float) vehicle.getY();
        p[i + 2] = (float) vehicle.getZ();
        p[i + 3] = vehicle.getYRot();
        p[i + 4] = vehicle.getXRot();
        p[i + 5] = vehicle.getRoll();

        this.poseHead = this.poseHead == POSE_ENTRIES - 1
                ? 0
                : this.poseHead + 1;

        if (this.poseCount < POSE_ENTRIES)
            this.poseCount++;
    }

    /**
     * Tells whether the drawn pose is known: DRAWN_DELAY_TICKS + 1 consecutive ticks were recorded.
     *
     * @return true when the drawn pose can be read
     */
    public boolean hasDrawnPose() {
        return this.poseCount == POSE_ENTRIES;
    }

    /**
     * Returns the drawn pose's x. Only valid when hasDrawnPose is true.
     *
     * @return the x the clients draw the vehicle at
     */
    public float drawnX() {
        return this.poses[this.poseHead * POSE_STRIDE];
    }

    /**
     * Returns the drawn pose's y. Only valid when hasDrawnPose is true.
     *
     * @return the y the clients draw the vehicle at
     */
    public float drawnY() {
        return this.poses[this.poseHead * POSE_STRIDE + 1];
    }

    /**
     * Returns the drawn pose's z. Only valid when hasDrawnPose is true.
     *
     * @return the z the clients draw the vehicle at
     */
    public float drawnZ() {
        return this.poses[this.poseHead * POSE_STRIDE + 2];
    }

    /**
     * Clears the targeting state a new pilot must not inherit, and drops the entity references so they do not keep
     * removed entities around. Called when the pilot changes or leaves. The isAlive and range check cooldowns are not
     * reset: the isAlive ones are set whenever their target is set, and the range one is set to 0 whenever a new
     * followTarget or attackerTarget is set.
     */
    public void resetTargeting() {
        this.followTargetCandidate = null;
        this.attackerTarget = null;
        this.closestTarget = null;
        this.attackTargetInOpenFireRange = false;
        this.followTargetInOpenFireRange = false;
        this.attackerSwitchCooldown = 0;
        this.followSwitchCooldown = 0;
        this.closestSearchCooldown = 0;
    }

    /**
     * Returns the vehicle transform of the drawn pose, built the same way as VehicleEntity.getVehicleTransform.
     * Built at most once per recorded tick into a reused matrix, so callers must only read it. Only valid when
     * hasDrawnPose is true.
     *
     * @return the drawn vehicle transform
     */
    public Matrix4f drawnTransform() {
        if (this.drawnTransformTick != this.poseTick) {
            int i = this.poseHead * POSE_STRIDE;
            float[] p = this.poses;

            this.drawnTransform.translation(p[i], p[i + 1], p[i + 2])
                    .rotateY(-p[i + 3] * Mth.DEG_TO_RAD)
                    .rotateX(p[i + 4] * Mth.DEG_TO_RAD)
                    .rotateZ(p[i + 5] * Mth.DEG_TO_RAD);
            this.drawnTransformTick = this.poseTick;
        }
        return this.drawnTransform;
    }
}
