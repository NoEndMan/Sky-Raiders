package net.flameslight.skyraiders.types;

/**
 * Added to Immersive Aircraft's VehicleEntity by VehicleEntityPilotMixin: gives the vehicle's pilot controller state.
 */
public interface PilotStateHolder {

    /**
     * Returns the vehicle's controller state, created on first use.
     *
     * @return the state
     */
    PilotState skyraiders$pilotState();
}
