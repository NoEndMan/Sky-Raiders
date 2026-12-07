package net.flameslight.skyraiders.handlers;

import net.flameslight.skyraiders.PillagerAircraftFactory;
import net.flameslight.skyraiders.config.CommonConfig;
import net.flameslight.skyraiders.types.SkyRidersSpawningTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;

import javax.annotation.Nullable;

/**
 * Spawns Gyrodyne Sky Riders by replacement: by chance (gyrodyneReplaceChance), a natural, patrol or raid pillager
 * arrives instead as the riding partner of a Gyrodyne, flown by a new pillager pilot. Its join is cancelled, and the
 * Gyrodyne with both pillagers spawns one tick later at its position and heading, outside the join event. A raid
 * pillager keeps its raid and wave, and the new pilot joins them too.
 */
public final class SkyRaidersGyrodyneSpawnHandler {

    /**
     * By chance, makes a joining vanilla pillager the riding partner of a Gyrodyne (isReplacedWithGyrodyneSkyRaider).
     * Its join is cancelled, and the Gyrodyne group is spawned on the next tick.
     *
     * @param event  the join event, cancelled when the pillager is replaced
     * @param level  the level
     * @param raider the joining raider. Only pillagers can be replaced.
     */
    public static void onRaiderJoin(EntityJoinLevelEvent event, ServerLevel level, Raider raider) {
        if (!(raider instanceof Pillager pillager))
            return;

        Raid raid = pillager.getCurrentRaid();

        if (!isReplacedWithGyrodyneSkyRaider(level, pillager, raid))
            return;

        event.setCanceled(true);
        PillagerAircraftFactory.nextTick(level, () ->
                PillagerAircraftFactory.spawnGroup(level, SkyRidersSpawningTypes.GYRODYNE, pillager.getX(), pillager.getY(),
                        pillager.getZ(), pillager.getYRot(), pillager, raid, pillager.getWave()));
    }

    /**
     * Tells whether a joining pillager arrives as the riding partner of a Gyrodyne instead. It must be a vanilla
     * pillager on foot, not persistent (Sky Rider crew members are), not a patrol or raid captain, and spawned
     * naturally, by a patrol or by a raid. Then the configured chance is rolled, and it must see the sky one block
     * above its spawn position. The cheapest checks run first.
     *
     * @param level    the level
     * @param pillager the joining pillager
     * @param raid     its raid, or null
     * @return true when it is replaced
     */
    private static boolean isReplacedWithGyrodyneSkyRaider(ServerLevel level, Pillager pillager, @Nullable Raid raid) {
        if (pillager.getType() != EntityType.PILLAGER
                || pillager.isPassenger()
                || pillager.isPersistenceRequired()
                || pillager.isPatrolLeader())
            return false;

        MobSpawnType spawnType = pillager.getSpawnType();
        boolean isThisSpawningTypeIsAffected = spawnType == MobSpawnType.NATURAL
                || spawnType == MobSpawnType.PATROL
                || (spawnType == MobSpawnType.EVENT && raid != null);

        return isThisSpawningTypeIsAffected && level.random.nextFloat() < CommonConfig.GYRODYNE_REPLACE_CHANCE.get()
                && level.canSeeSky(pillager.blockPosition().above());
    }
}
