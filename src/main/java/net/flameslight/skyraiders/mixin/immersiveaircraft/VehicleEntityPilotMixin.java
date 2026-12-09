package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.VehicleEntity;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.flameslight.skyraiders.mobs.ai.IllagerPilotAI;
import net.flameslight.skyraiders.types.PilotState;
import net.flameslight.skyraiders.types.PilotStateHolder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.AbstractIllager;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs the sky raider pilot AI every tick, keeps the pilot's state on the vehicle, sends clients the target the
 * rotary cannons turn toward, and holds the transform the pilot AI's shots fire from.
 */
@Mixin(value = VehicleEntity.class, remap = false)
public abstract class VehicleEntityPilotMixin implements PilotStateHolder {

    /* Created in VehicleEntity itself, before any vehicle type adds its own synced values. */
    @Unique
    private static final EntityDataAccessor<Integer> SKYRAIDERS_CANNON_TARGET =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);

    @Unique
    private PilotState skyraiders$pilotState;

    /* The transform the pilot AI's current shots fire from, set only during its fireWeapon calls. */
    @Unique
    @Nullable
    private Matrix4f skyraiders$shotTransform;

    /**
     * Returns the controller state, created on first use.
     *
     * @return the state
     */
    @Override
    public PilotState skyraiders$pilotState() {
        if (this.skyraiders$pilotState == null)
            this.skyraiders$pilotState = new PilotState();
        return this.skyraiders$pilotState;
    }

    /**
     * Returns the id of the target the rotary cannons turn toward.
     *
     * @return the target's id, or NO_CANNON_TARGET
     */
    @Override
    public int skyraiders$cannonTarget() {
        return ((Entity) (Object) this).getEntityData().get(SKYRAIDERS_CANNON_TARGET);
    }

    /**
     * Sets the id of the target the rotary cannons turn toward. Writes it only when it changes, so the same target is
     * not sent again.
     *
     * @param id the target's id, or NO_CANNON_TARGET
     */
    @Override
    public void skyraiders$setCannonTarget(int id) {
        SynchedEntityData data = ((Entity) (Object) this).getEntityData();

        if (data.get(SKYRAIDERS_CANNON_TARGET) != id)
            data.set(SKYRAIDERS_CANNON_TARGET, id);
    }

    /**
     * Returns the transform the pilot AI's current shots fire from.
     *
     * @return the shot transform, or null
     */
    @Override
    @Nullable
    public Matrix4f skyraiders$shotTransform() {
        return this.skyraiders$shotTransform;
    }

    /**
     * Sets the transform the pilot AI's next shots fire from.
     *
     * @param transform the shot transform, or null
     */
    @Override
    public void skyraiders$setShotTransform(@Nullable Matrix4f transform) {
        this.skyraiders$shotTransform = transform;
    }

    /**
     * Adds the cannon target to the vehicle's synced values, with no target at first.
     *
     * @param ci the callback info
     */
    @Inject(method = "defineSynchedData", at = @At("TAIL"), remap = true)
    private void skyraiders$defineCannonTarget(CallbackInfo ci) {
        ((Entity) (Object) this).getEntityData().define(SKYRAIDERS_CANNON_TARGET, NO_CANNON_TARGET);
    }

    /**
     * Runs the sky raider pilot AI on the server while a sky raider flies the vehicle. When a sky raider stops flying
     * it, clears the cannon target. Runs at the end of tickPilot, because tickPilot resets the controls when no
     * player flies the vehicle.
     *
     * @param ci the callback info
     */
    @Inject(method = "tickPilot", at = @At("TAIL"))
    private void skyraiders$tickIllagerPilot(CallbackInfo ci) {
        VehicleEntity self = (VehicleEntity) (Object) this;

        if (self.level().isClientSide)
            return;

        if (self.getControllingPassenger() instanceof AbstractIllager pilot
                && ImmersiveAircraftAccessor.isFlownByThisMod(self, pilot))
            IllagerPilotAI.tick(self, pilot);
        else if (this.skyraiders$pilotState != null)
            skyraiders$setCannonTarget(NO_CANNON_TARGET);
    }
}
