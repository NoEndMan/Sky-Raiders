package net.flameslight.skyraiders.types;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Added to every Immersive Aircraft vehicle by VehicleEntityPilotMixin. Holds the sky raider pilot's state, the
 * target the rotary cannons turn toward, and the transform the pilot AI's shots fire from.
 */
public interface PilotStateHolder {

    /** The cannon has no target, so it turns as Immersive Aircraft normally does. */
    int NO_CANNON_TARGET = -1;

    /**
     * Returns the vehicle's controller state, created on first use.
     *
     * @return the state
     */
    PilotState skyraiders$pilotState();

    /**
     * Returns the id of the target the rotary cannons turn toward. Clients get it from the server.
     *
     * @return the target's id, or NO_CANNON_TARGET
     */
    int skyraiders$cannonTarget();

    /**
     * Server side only, sets the id of the target the rotary cannons turn toward and sends it to
     * clients only when it changes.
     *
     * @param id the target's id, or NO_CANNON_TARGET
     */
    void skyraiders$setCannonTarget(int id);

    /**
     * Server side only, returns the vehicle transform the pilot AI's current shots fire from. Set only during the
     * AI's own fireWeapon calls, null otherwise (BulletWeaponDrawnMuzzleMixin then uses the vehicle's own transform).
     *
     * @return the shot transform, or null
     */
    @Nullable
    Matrix4f skyraiders$shotTransform();

    /**
     * Server side only, sets the vehicle transform the pilot AI's next shots fire from.
     *
     * @param transform the shot transform, or null to fire from the vehicle's own transform again
     */
    void skyraiders$setShotTransform(@Nullable Matrix4f transform);
}
