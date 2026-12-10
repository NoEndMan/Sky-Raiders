package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.VehicleEntity;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.flameslight.skyraiders.mobs.ai.IllagerPilotAI;
import net.flameslight.skyraiders.types.PilotState;
import net.flameslight.skyraiders.types.PilotStateHolder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractIllager;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Runs the sky raider pilot AI every tick, keeps the pilot's state on the vehicle, sends clients the target the
 * rotary cannons turn toward, holds the transform the pilot AI's shots fire from, and passes whoever damages the
 * vehicle to the pilot AI as an attacker.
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

    /*
        Server side, the last cannon target id written to the synced data. Only skyraiders$setCannonTarget writes that
        value, so this always matches it, and an unchanged id is skipped without reading the synced data.
     */
    @Unique
    private int skyraiders$sentCannonTarget = NO_CANNON_TARGET;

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
     * not sent again. The change is found by comparing with the last id written, so an unchanged id costs one int
     * compare, with no synced data read (that read takes a lock in 1.20.1).
     *
     * @param id the target's id, or NO_CANNON_TARGET
     */
    @Override
    public void skyraiders$setCannonTarget(int id) {
        if (this.skyraiders$sentCannonTarget != id) {
            this.skyraiders$sentCannonTarget = id;
            ((Entity) (Object) this).getEntityData().set(SKYRAIDERS_CANNON_TARGET, id);
        }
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
     * it, clears the cannon target and the targeting state once (PilotState.resetTargeting), then marks the state as
     * having no pilot, so later ticks without a pilot cost one int compare. Runs at the end of tickPilot, because
     * tickPilot resets the controls when no player flies the vehicle.
     *
     * @param ci the callback info
     */
    @Inject(method = "tickPilot", at = @At("TAIL"))
    private void skyraiders$tickIllagerPilot(CallbackInfo ci) {
        VehicleEntity self = (VehicleEntity) (Object) this;

        if (self.level().isClientSide)
            return;

        PilotState state = this.skyraiders$pilotState;

        if (self.getControllingPassenger() instanceof AbstractIllager pilot
                && ImmersiveAircraftAccessor.isFlownByThisMod(self, pilot))
            IllagerPilotAI.tick(self, pilot);
        else if (state != null && state.lastPilotId != Integer.MIN_VALUE) {
            skyraiders$setCannonTarget(NO_CANNON_TARGET);
            state.resetTargeting();
            state.lastPilotId = Integer.MIN_VALUE;
        }
    }

    /**
     * Passes whoever damaged the vehicle to the pilot AI (IllagerPilotAI.offerAttacker), while a sky raider flies it.
     * Checks run cheapest first: the damage was applied, the damage came from a living entity (the vehicle's own cannon
     * bullets are owned by the vehicle, so they stop here), the server side, then the pilot.
     *
     * @param source the damage source
     * @param amount the damage amount
     * @param cir    the callback, holding whether the damage was applied
     */
    @Inject(method = "hurt", at = @At("RETURN"), remap = true)
    private void skyraiders$offerAttacker(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || !(source.getEntity() instanceof LivingEntity attacker))
            return;

        VehicleEntity self = (VehicleEntity) (Object) this;

        if (!self.level().isClientSide
                && self.getControllingPassenger() instanceof AbstractIllager pilot
                && ImmersiveAircraftAccessor.isFlownByThisMod(self, pilot))
            IllagerPilotAI.offerAttacker(pilot, attacker, skyraiders$pilotState());
    }
}
