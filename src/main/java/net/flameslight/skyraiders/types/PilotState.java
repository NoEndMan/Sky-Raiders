package net.flameslight.skyraiders.types;

import net.minecraft.world.entity.raid.Raider;
import org.jetbrains.annotations.Nullable;

/**
 * Controller state of one illager-flown vehicle, kept on the vehicle by VehicleEntityPilotMixin and never saved.
 */
public final class PilotState {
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
    /** Entity id of the pilot the state belongs to. A different pilot resets the burst. */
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
}
