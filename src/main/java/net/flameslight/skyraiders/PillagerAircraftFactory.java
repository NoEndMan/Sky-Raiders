package net.flameslight.skyraiders;

import immersive_aircraft.Entities;
import immersive_aircraft.Items;
import immersive_aircraft.entity.InventoryVehicleEntity;
import immersive_aircraft.entity.inventory.VehicleInventoryDescription;
import immersive_aircraft.entity.inventory.slots.SlotDescription;
import net.flameslight.skyraiders.types.SkyRidersSpawningTypes;
import net.flameslight.skyraiders.utils.LevelUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Creates Sky Rider groups: the vehicle with its loadout (rotary cannon, a bomb bay on a Bamboo Hopper, fuel and loot)
 * and its vanilla pillager pilots. Used by the natural, raid and outpost spawns and by the Sky Rider spawner entities.
 */
public final class PillagerAircraftFactory {

    private static final float SPAWN_LAUNCH_SPEED = 1.2f;

    /**
     * Runs a task on the next server tick, so a group is spawned outside the event that caused it.
     *
     * @param level the level
     * @param task  the task
     */
    public static void nextTick(ServerLevel level, Runnable task) {
        MinecraftServer server = level.getServer();
        server.tell(new TickTask(server.getTickCount() + 1, task));
    }

    /**
     * Creates the vehicle for the pillager pilot with its loadout, not added to the level.
     * A plane also gets its launch velocity.
     *
     * @param level the level
     * @param type  the Sky Rider type
     * @param x     the X position
     * @param y     the Y position
     * @param z     the Z position
     * @param yaw   the heading in degrees
     * @return the vehicle, or null when its type could not create it
     */
    @Nullable
    private static InventoryVehicleEntity createVehicle(ServerLevel level, SkyRidersSpawningTypes type, double x, double y,
                                                        double z, float yaw) {
        InventoryVehicleEntity vehicle = switch (type) {
            case BIPLANE -> Entities.BIPLANE.get().create(level);
            case GYRODYNE -> Entities.GYRODYNE.get().create(level);
            case BAMBOO_HOPPER -> Entities.BAMBOO_HOPPER.get().create(level);
        };

        if (vehicle == null)
            return null;

        vehicle.moveTo(x, y, z, yaw, 0f);
        addVehicleLoadout(level, vehicle, type);

        if (type.plane) {
            double radians = Math.toRadians(yaw);
            vehicle.setDeltaMovement(-Math.sin(radians) * SPAWN_LAUNCH_SPEED, 0.0, Math.cos(radians) * SPAWN_LAUNCH_SPEED);
        }

        return vehicle;
    }

    /**
     * Puts the rotary cannon in the first weapon slot (and, on a Bamboo Hopper, the bomb bay in the second) and the loot
     * in the storage slots. No fuel: illager pilots fly without it (EngineVehicleFuelMixin).
     *
     * @param level   the level
     * @param vehicle the vehicle
     * @param type    the Sky Rider type
     */
    private static void addVehicleLoadout(ServerLevel level, InventoryVehicleEntity vehicle, SkyRidersSpawningTypes type) {
        SimpleContainer inventory = vehicle.getInventory();
        VehicleInventoryDescription description = vehicle.getInventoryDescription();
        List<SlotDescription> weapons = description.getSlots(VehicleInventoryDescription.WEAPON);

        if (!weapons.isEmpty())
            inventory.setItem(weapons.get(0).index(), new ItemStack(Items.ROTARY_CANNON.get()));
        if (type == SkyRidersSpawningTypes.BAMBOO_HOPPER && weapons.size() > 1)
            inventory.setItem(weapons.get(1).index(), new ItemStack(Items.BOMB_BAY.get()));

        addLoot(level, vehicle, inventory, description, type);
    }

    /**
     * Fills the vehicle's storage slots from the loot table of its type (skyraiders:sky_riders/(vehicle)), like a
     * chest, so datapacks can change it. Weapon, boiler and upgrade slots are never filled. A missing table gives no
     * loot, and items that do not fit are left out.
     *
     * @param level       the level
     * @param vehicle     the vehicle
     * @param inventory   its inventory
     * @param description its slot layout
     * @param type        the Sky Rider type
     */
    private static void addLoot(ServerLevel level, InventoryVehicleEntity vehicle, SimpleContainer inventory,
                                VehicleInventoryDescription description, SkyRidersSpawningTypes type) {
        List<SlotDescription> storage = description.getSlots(VehicleInventoryDescription.INVENTORY);

        if (storage.isEmpty())
            return;

        LootTable table = level.getServer().getLootData().getLootTable(type.lootTable);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, vehicle.position())
                .create(LootContextParamSets.CHEST);
        int next = 0;

        for (ItemStack stack : table.getRandomItems(params)) {
            while (next < storage.size() && !inventory.getItem(storage.get(next).index()).isEmpty())
                next++;
            if (next >= storage.size())
                break;
            inventory.setItem(storage.get(next).index(), stack);
        }
    }

    /**
     * Creates a sky raider member with vanilla spawn equipment, not added to the level.
     *
     * @param level      the level
     * @param entityType the entity type
     * @param x          the X position
     * @param y          the Y position
     * @param z          the Z position
     * @param yaw        the heading in degrees
     * @param type       the Sky Rider type
     * @param <T>        the illager class
     * @return the illager, or null when it could not be created
     */
    @Nullable
    private static <T extends AbstractIllager> T createPilot(ServerLevel level, EntityType<T> entityType, double x,
                                                             double y, double z, float yaw,
                                                             SkyRidersSpawningTypes type) {
        T illager = entityType.create(level);
        if (illager == null)
            return null;

        illager.moveTo(x, y, z, yaw, 0f);
        ForgeEventFactory.onFinalizeSpawn(illager, level, level.getCurrentDifficultyAt(illager.blockPosition()),
                MobSpawnType.EVENT, null, null);
        preparePilot(illager);

        return illager;
    }

    /**
     * Gives a pillager a crossbow when its hand is empty, and makes it persistent so it never despawns. The pilots
     * follow range bonus is added only while it rides (PilotsFollowRangeBonusHandler).
     *
     * @param illager the illager to spawn with Immersive Aircraft vehicle.
     */
    private static void preparePilot(AbstractIllager illager) {
        if (illager instanceof Pillager && illager.getMainHandItem().isEmpty())
            illager.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.CROSSBOW));
        illager.setPersistenceRequired();
    }

    /**
     * Adds a new pilot member to a raid, when there is one.
     *
     * @param raid    the raid, or null
     * @param wave    the raid wave
     * @param illager the crew member
     */
    private static void joinRaid(@Nullable Raid raid, int wave, AbstractIllager illager) {
        if (raid != null)
            raid.joinRaid(wave, illager, null, false);
    }

    /**
     * Creates a whole Sky Rider group (the vehicle, a new pilot and, on a Gyrodyne, a riding partner) and adds it to the
     * level. The pilots join the raid only once the group is sure to be added, so no raider is lost.
     *
     * @param level  the level
     * @param type   the Sky Rider type
     * @param x      the X position
     * @param y      the Y position
     * @param z      the Z position
     * @param yaw    the heading in degrees
     * @param ridingPartner an existing pillager to seat as the riding partner, not in the level, or null for a new one on a Gyrodyne
     * @param raid   the raid the new crew join, or null
     * @param wave   the raid wave of the new crew
     */
    public static void spawnGroup(ServerLevel level, SkyRidersSpawningTypes type, double x, double y, double z, float yaw,
                                  @Nullable Pillager ridingPartner, @Nullable Raid raid, int wave) {
        Pillager second = ridingPartner;
        if (second != null)
            preparePilot(second);

        InventoryVehicleEntity vehicle = createVehicle(level, type, x, y, z, yaw);
        Pillager pilot = vehicle == null
                ? null
                : createPilot(level, EntityType.PILLAGER, x, y, z, yaw, type);

        if (pilot == null) {
            /* The existing riding partner may already be in a raid, so it is still added, standing. */
            if (second != null)
                LevelUtils.addEntity(level, second);
            return;
        }

        joinRaid(raid, wave, pilot);
        pilot.startRiding(vehicle, true);

        if (second == null && type == SkyRidersSpawningTypes.GYRODYNE) {
            second = createPilot(level, EntityType.PILLAGER, x, y, z, yaw, type);

            if (second != null)
                joinRaid(raid, wave, second);
        }

        boolean seated = second != null && second.startRiding(vehicle);

        LevelUtils.addEntityWithPassengers(level, vehicle);

        if (second != null && !seated)
            LevelUtils.addEntity(level, second);
    }

    /**
     * Creates a vehicle of a specific type with its loadout and adds it to the level, empty.
     * First step of a SkyRiderSpawner.
     *
     * @param level the level
     * @param type  the sky rider type
     * @param x     the X position
     * @param y     the Y position
     * @param z     the Z position
     * @param yaw   the heading in degrees
     * @return the vehicle, or null when it could not be created
     */
    @Nullable
    public static InventoryVehicleEntity spawnVehicle(ServerLevel level, SkyRidersSpawningTypes type, double x, double y,
                                                      double z, float yaw) {
        InventoryVehicleEntity vehicle = createVehicle(level, type, x, y, z, yaw);

        if (vehicle != null)
            LevelUtils.addEntity(level, vehicle);

        return vehicle;
    }

    /**
     * Seats a new vanilla pillager pilot and on a Gyrodyne, a pillager in a vehicle already in the level.
     * Second step of a SkyRiderSpawner. Each pilot is seated before it is added, and one that could not be
     * seated is added standing.
     *
     * @param level   the level
     * @param vehicle the vehicle, in the level
     * @param type    the sky rider type
     */
    public static void spawnPilots(ServerLevel level, InventoryVehicleEntity vehicle, SkyRidersSpawningTypes type) {
        Pillager pilot = createPilot(level, EntityType.PILLAGER, vehicle.getX(), vehicle.getY(), vehicle.getZ(),
                vehicle.getYRot(), type);

        if (pilot == null)
            return;

        pilot.startRiding(vehicle, true);
        LevelUtils.addEntity(level, pilot);

        if (type != SkyRidersSpawningTypes.GYRODYNE)
            return;

        Pillager ridingPartner = createPilot(level, EntityType.PILLAGER, vehicle.getX(), vehicle.getY(), vehicle.getZ(),
                vehicle.getYRot(), type);

        if (ridingPartner == null)
            return;

        ridingPartner.startRiding(vehicle);
        LevelUtils.addEntity(level, ridingPartner);
    }
}
