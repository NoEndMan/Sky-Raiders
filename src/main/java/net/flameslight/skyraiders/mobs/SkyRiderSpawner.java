package net.flameslight.skyraiders.mobs;

import immersive_aircraft.entity.InventoryVehicleEntity;
import net.flameslight.skyraiders.PillagerAircraftFactory;
import net.flameslight.skyraiders.types.SkyRidersSpawningTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The entity of the sky rider entity types (pillager_on_biplane, pillager_on_gyrodyne, pillager_on_bamboohopper): a
 * placeholder for /summon, spawners and other mods' spawn lists. On its first server tick it spawns the aircraft of
 * its type, on the second it seats vanilla pillagers in it, then it removes itself. It is never saved.
 */
public final class SkyRiderSpawner extends Entity {

    private final SkyRidersSpawningTypes type;
    @Nullable
    private InventoryVehicleEntity vehicle;

    /**
     * Creates a spawner.
     *
     * @param entityType  the entity type
     * @param level the level
     * @param type  the sky rider type it spawns
     */
    public SkyRiderSpawner(EntityType<?> entityType, Level level, SkyRidersSpawningTypes type) {
        super(entityType, level);
        this.type = type;
    }

    /**
     * First server tick: spawns the aircraft. Second: seats the crew and removes the spawner. Also removes it when the
     * aircraft could not be spawned or is already gone.
     */
    @Override
    public void tick() {
        if (!(this.level() instanceof ServerLevel level))
            return;
        if (this.vehicle == null) {
            this.vehicle = PillagerAircraftFactory.spawnVehicle(level, this.type, getX(), getY(), getZ(), getYRot());
            if (this.vehicle == null)
                discard();
            return;
        }
        if (this.vehicle.isAlive())
            PillagerAircraftFactory.spawnPilots(level, this.vehicle, this.type);
        discard();
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
