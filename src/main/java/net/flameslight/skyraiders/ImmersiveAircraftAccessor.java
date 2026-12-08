package net.flameslight.skyraiders;

import immersive_aircraft.entity.AirplaneEntity;
import immersive_aircraft.entity.BambooHopperEntity;
import immersive_aircraft.entity.GyrodyneEntity;
import immersive_aircraft.entity.InventoryVehicleEntity;
import immersive_aircraft.entity.Rotorcraft;
import immersive_aircraft.entity.VehicleEntity;
import immersive_aircraft.entity.weapon.RotaryCannon;
import immersive_aircraft.entity.weapon.Weapon;
import net.flameslight.skyraiders.config.CommonConfig;
import net.flameslight.skyraiders.mixin.immersiveaircraft.RotationalManagerAccessor;
import net.flameslight.skyraiders.types.SkyRidersSpawningTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.List;

/**
 * Shared Immersive Aircraft checks for the Sky Riders: who pilots, which vehicles they board, when a vehicle can still
 * fly, and which pilot goals stay off.
 */
public final class ImmersiveAircraftAccessor {

    /* Immersive Aircraft shows its DAMAGED caution under 20% health. */
    private static final float MIN_FLYING_HEALTH = 0.2f;

    private static final boolean IMMERSIVE_PILLAGERS_LOADED = ModList.get().isLoaded("immersive_pillagers");

    /*
        Where the rotary cannon's shots start, relative to the cannon.
        This value is not accessible from Immersive Aircraft api.
    */
    private static final Vector4f CANNON_MUZZLE_OFFSET = new Vector4f(0f, 0.825f, -0.375f, 1f);

    /**
     * Tells whether Immersive Pillagers' own controller flies a vehicle instead of this mod: only with Immersive
     * Pillagers installed, takeOverImmersivePillagersAircraft off and the vehicle a Gyrodyne.
     *
     * @param vehicle the vehicle
     * @return true when this mod must leave the vehicle to Immersive Pillagers
     */
    public static boolean isFlownByImmersivePillagers(VehicleEntity vehicle) {
        return IMMERSIVE_PILLAGERS_LOADED && vehicle instanceof GyrodyneEntity
                && !CommonConfig.TAKE_OVER_IMMERSIVE_PILLAGERS.get();
    }

    /**
     * Tells whether this mod flies a vehicle with this controlling passenger: a pilot this mod controls, on a vehicle
     * Immersive Pillagers does not fly.
     *
     * @param vehicle the vehicle
     * @param pilot   its controlling passenger, or null
     * @return true when this mod's controller runs for the vehicle
     */
    public static boolean isFlownByThisMod(VehicleEntity vehicle, @Nullable Entity pilot) {
        return controlsPilot(pilot) && !isFlownByImmersivePillagers(vehicle);
    }

    /**
     * Returns the Sky Rider variation whose config options apply to a vehicle. A Bamboo Hopper uses its own, any other
     * plane uses the Biplane's, and anything else (helicopters, airships) uses the Gyrodyne's.
     *
     * @param vehicle the vehicle
     * @return the variation
     */
    public static SkyRidersSpawningTypes typeOf(VehicleEntity vehicle) {
        if (vehicle instanceof BambooHopperEntity)
            return SkyRidersSpawningTypes.BAMBOO_HOPPER;
        return vehicle instanceof AirplaneEntity ? SkyRidersSpawningTypes.BIPLANE : SkyRidersSpawningTypes.GYRODYNE;
    }

    /**
     * Tells whether this mod flies for this controlling passenger: any pillager (modded ones that extend Pillager too)
     * or vindicator.
     *
     * @param pilot the controlling passenger, or null
     * @return true for a pillager or a vindicator
     */
    public static boolean controlsPilot(@Nullable Entity pilot) {
        return pilot instanceof Pillager || pilot instanceof Vindicator;
    }

    /**
     * Tells whether a mob is the pilot of a vehicle this mod flies. Checks first whether it rides anything, since most
     * mobs ride nothing.
     *
     * @param mob the mob
     * @return true for a pilot this mod flies
     */
    public static boolean isFlyingPilot(Mob mob) {
        return mob.getVehicle() instanceof VehicleEntity vehicle && isFlownByThisMod(vehicle, mob)
                && vehicle.getControllingPassenger() == mob;
    }

    /**
     * Turns off a pilot's move and look goals. This also stops its attack goals (crossbow, bow, melee and most modded
     * gun goals), so it only uses the vehicle's weapons. Its target goals keep running, so it still picks targets.
     * Vanilla turns the goals back on (Mob.updateControlFlags) once it stops piloting.
     *
     * @param pilot the pilot
     */
    public static void disablePilotGoals(Mob pilot) {
        pilot.goalSelector.disableControlFlag(Goal.Flag.MOVE);
        pilot.goalSelector.disableControlFlag(Goal.Flag.LOOK);
    }

    /**
     * Tells whether an illager can still fly a vehicle: at least 20% health (below that, Immersive Aircraft shows it as
     * damaged). Fuel does not matter, since illager pilots fly without it (EngineVehicleFuelMixin).
     *
     * @param vehicle the vehicle
     * @return true when it can fly
     */
    public static boolean canFly(VehicleEntity vehicle) {
        return vehicle.isAlive() && vehicle.getHealth() >= MIN_FLYING_HEALTH;
    }

    /**
     * Tells whether a vehicle is a plane or a helicopter (Biplane, Gyrodyne, Quadrocopter, airships) with at least one
     * rotary cannon mounted.
     *
     * @param vehicle the vehicle
     * @return true for an airplane or rotorcraft with a rotary cannon mounted
     */
    public static boolean isCannonAircraft(VehicleEntity vehicle) {
        if (!(vehicle instanceof AirplaneEntity || vehicle instanceof Rotorcraft)
                || !(vehicle instanceof InventoryVehicleEntity armed))
            return false;
        for (List<Weapon> weapons : armed.getWeapons().values())
            for (Weapon weapon : weapons)
                if (weapon instanceof RotaryCannon)
                    return true;
        return false;
    }

    /**
     * Returns where a rotary cannon's shots start in the world, the same way Immersive Aircraft works it out.
     *
     * @param cannon    the rotary cannon
     * @param transform the vehicle's position and rotation this tick
     * @return the world position the shots start from
     */
    public static Vector4f cannonMuzzle(Weapon cannon, Matrix4f transform) {
        return new Vector4f(CANNON_MUZZLE_OFFSET).mul(cannon.getMount().transform()).mul(transform);
    }

    /**
     * Turns a rotary cannon toward a target on the client, along the same aim the server fires, without the
     * random spread.
     *
     * @param cannon   the rotary cannon
     * @param vehicle  its vehicle
     * @param target   the target
     * @param rotation the cannon's rotation
     */
    public static void pointCannonAt(RotaryCannon cannon, VehicleEntity vehicle, Entity target,
                                     RotationalManagerAccessor rotation) {
        Vector4f muzzle = cannonMuzzle(cannon, vehicle.getVehicleTransform());
        double dx = target.getX() - muzzle.x();
        double dy = target.getEyeY() - muzzle.y();
        double dz = target.getZ() - muzzle.z();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (distance < 1.0E-4)
            return;

        double speed = cannon.getVelocity() / distance;
        Vec3 vehicleSpeed = vehicle.getSpeedVector();
        Vector3f aim = new Vector3f((float) (dx * speed - vehicleSpeed.x), (float) (dy * speed - vehicleSpeed.y),
                (float) (dz * speed - vehicleSpeed.z))
                .mulTranspose(vehicle.getVehicleNormalTransform())
                .mulTransposeDirection(cannon.getMount().transform());

        rotation.skyraiders$setYaw((float) -Math.atan2(aim.x, aim.z));
        rotation.skyraiders$setPitch((float) -Math.atan2(aim.y, Math.sqrt(aim.x * aim.x + aim.z * aim.z)));
    }
}
