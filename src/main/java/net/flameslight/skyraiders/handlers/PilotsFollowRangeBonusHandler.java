package net.flameslight.skyraiders.handlers;

import immersive_aircraft.entity.VehicleEntity;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import net.flameslight.skyraiders.config.CommonConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.EntityMountEvent;

import java.util.UUID;

/**
 * Gives a pillager or a vindicator the followRangeBonus, an additional taget tracking distance, only while it rides
 * the matching Immersive Aircraft vehicle: added on mounting, removed on dismounting. The modifier is transient,
 * so it is never saved, and an illager loaded riding a vehicle gets it again from its mount on load.
 */
public final class PilotsFollowRangeBonusHandler {

    /* Same id as the old permanent modifier, so a modifier saved by an older version is replaced or removed too. */
    private static final UUID FOLLOW_RANGE_BONUS_ID = UUID.fromString("6b2c1f0e-4d7a-4b8e-9c51-3e8f2a7d9b14");

    /**
     * Adds or removes the follow range bonus when a pillager or a vindicator mounts or leaves an Immersive Aircraft
     * vehicle, on the server.
     */
    public static void onMountChange(EntityMountEvent event) {
        if (event.getLevel().isClientSide()
                || !(event.getEntityBeingMounted() instanceof VehicleEntity vehicle)
                || !(event.getEntityMounting() instanceof LivingEntity rider)
                || !ImmersiveAircraftAccessor.controlsPilot(rider))
            return;

        AttributeInstance followRange = rider.getAttribute(Attributes.FOLLOW_RANGE);

        if (followRange == null)
            return;

        followRange.removeModifier(FOLLOW_RANGE_BONUS_ID);

        /* Dismounting only removes the bonus, so the config is read only when mounting. */
        if (!event.isMounting())
            return;

        double bonus = CommonConfig.getPilotsFollowRangeBonus(ImmersiveAircraftAccessor.typeOf(vehicle));

        if (bonus > 0)
            followRange.addTransientModifier(new AttributeModifier(FOLLOW_RANGE_BONUS_ID, "SkyRiderFollowRange",
                    bonus, AttributeModifier.Operation.ADDITION));
    }
}
