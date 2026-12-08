package net.flameslight.skyraiders.types;

/**
 * Added to every Immersive Aircraft vehicle by VehicleEntityPilotMixin. Holds the sky raider pilot's state and the
 * target the rotary cannons turn toward.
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
}
