package net.flameslight.skyraiders.handlers;

import net.flameslight.skyraiders.PillagerAircraftFactory;
import net.flameslight.skyraiders.config.CommonConfig;
import net.flameslight.skyraiders.mobs.ai.IllagerPilotAI;
import net.flameslight.skyraiders.types.RaidPlanes;
import net.flameslight.skyraiders.types.SkyRidersSpawningTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Spawns the Sky Riders of raids: Biplanes and Bamboo Hoppers come with wave 1 and then every 2 waves (3, 5 and so on),
 * when the wave's first raider joins. Each of those waves gets a share of the configured planes equal to its wave
 * number out of the raid's total waves (by the difficulty, without the bonus wave). The planes spawn one tick later,
 * outside the join event.
 */
public final class SkyRaidersRaidSpawnHandler {

    /* Distance between two raid planes in their row, wider than a Bamboo Hopper's wingspan. */
    private static final int RAID_PLANE_SPACING = 16;
    /* How far behind the raid's spawn point, away from the village, the raid planes' row is. */
    private static final int RAID_PLANE_BACK_OFFSET = 32;
    /* Bad Omen levels of the fewest and the most raid planes. Higher levels count as the highest. */
    private static final int MIN_BAD_OMEN = 1;
    private static final int MAX_BAD_OMEN = 5;

    /* The planes of each raid. Weak, so ended raids are dropped. */
    private static final Map<Raid, RaidPlanes> RAID_PLANES = new WeakHashMap<>();

    /**
     * Adds the planes of a raid wave when the wave's first raider joins. Only wave 1 and then every 2 waves (3, 5 and
     * so on) get planes. The wave gets a share of the configured Biplanes and Bamboo Hoppers equal to its wave number
     * out of the raid's total waves, the bonus wave not included, rounded down. For example, wave 3 of 5 gets
     * 3 / 5 = 60% of them. The configured counts come from the raid's Bad Omen level (getPlanesByBadOmen). The total
     * waves are read once per raid, at its first plane wave.
     *
     * @param level  the level
     * @param raider the joining raider
     */
    public static void onRaiderJoin(ServerLevel level, Raider raider) {
        Raid raid = raider.getCurrentRaid();
        int wave = raider.getWave();

        if (raid == null || wave % 2 == 0)
            return;

        RaidPlanes planes = RAID_PLANES.get(raid);

        if (planes == null) {
            planes = new RaidPlanes(getTotalWaves(level.getDifficulty()));
            RAID_PLANES.put(raid, planes);
        } else if (planes.getLastWave() >= wave)
            return;

        planes.setLastWave(wave);

        /* At least the wave number, so the share is never above 100% and never divides by 0. */
        int totalWaves = Math.max(planes.totalWaves, wave);
        int biplanes = getPlanesByBadOmen(raid, CommonConfig.RAID_PLANES_MIN.get(), CommonConfig.RAID_PLANES_MAX.get());
        int hoppers = getPlanesByBadOmen(raid, CommonConfig.RAID_BAMBOO_HOPPERS_MIN.get(), CommonConfig.RAID_BAMBOO_HOPPERS_MAX.get());
        /* Whole number division, so the counts are rounded down. */
        int biplanesToSpawn = biplanes * wave / totalWaves;
        int hoppersPlanesToSpawn = hoppers * wave / totalWaves;

        if (biplanesToSpawn + hoppersPlanesToSpawn <= 0)
            return;

        /* The first raider of a wave joins at the wave spawn point, where the wave's other raiders spawn too. */
        Vec3 spawn = raider.position();
        Vec3 center = Vec3.atBottomCenterOf(raid.getCenter());
        PillagerAircraftFactory.nextTick(level, () ->
                spawnPlanesAt(level, spawn, center, biplanesToSpawn, hoppersPlanesToSpawn, raid, wave));
    }

    /**
     * Returns the number of waves a raid has on a difficulty, without the bonus wave. Same as vanilla.
     *
     * @param difficulty the world's difficulty
     * @return the number of waves
     */
    private static int getTotalWaves(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 3;
            case NORMAL -> 5;
            case HARD -> 7;
            default -> 0;
        };
    }

    /**
     * Returns the configured number of planes of one type for a raid, by its Bad Omen level: minCount at level 1, max at
     * level 5 and above, and evenly more in between.
     *
     * @param raid     the raid
     * @param minCount      the configured planes at Bad Omen level 1
     * @param maxCount the configured planes at Bad Omen level 5 and above
     * @return the configured number of planes
     */
    private static int getPlanesByBadOmen(Raid raid, int minCount, int maxCount) {
        int max = Math.max(maxCount, minCount);
        int omen = Mth.clamp(raid.getBadOmenLevel(), MIN_BAD_OMEN, MAX_BAD_OMEN);
        return minCount + Math.round((max - minCount) * (omen - MIN_BAD_OMEN) / (float) (MAX_BAD_OMEN - MIN_BAD_OMEN));
    }

    /**
     * Spawns raid planes behind the raid's spawnPosition point (away from the village), 26 blocks above the ground and all
     * heading to the raided village's villageCenter. The Biplanes form a row across their flight direction RAID_PLANE_BACK_OFFSET blocks behind
     * the spawnPosition point, and the Bamboo Hoppers form a second row RAID_PLANE_BACK_OFFSET + RAID_PLANE_SPACING behind the Biplane row.
     */
    private static void spawnPlanesAt(ServerLevel level,
                                      Vec3 spawnPosition,
                                      Vec3 villageCenter,
                                      int biplanesCount,
                                      int hoppersCount,
                                      Raid raid,
                                      int wave) {
        float yaw = Mth.wrapDegrees((float) Mth.atan2(villageCenter.z - spawnPosition.z,
                villageCenter.x - spawnPosition.x) * Mth.RAD_TO_DEG - 90f);
        float radians = yaw * Mth.DEG_TO_RAD;
        /* Unit vector backward, away from the village (Minecraft yaw: forward is (-sin, cos)). */
        float backX = Mth.sin(radians);
        float backZ = -Mth.cos(radians);
        spawnRow(level, SkyRidersSpawningTypes.BIPLANE, biplanesCount, spawnPosition, RAID_PLANE_BACK_OFFSET, backX, backZ, yaw, raid, wave);
        spawnRow(level, SkyRidersSpawningTypes.BAMBOO_HOPPER, hoppersCount, spawnPosition, RAID_PLANE_BACK_OFFSET + RAID_PLANE_SPACING,
                backX, backZ, yaw, raid, wave);
    }

    /**
     * Spawns one row of raid planes of a single type.
     *
     * @param level the level
     * @param type  the type of the planes
     * @param count the number of planes in the row
     * @param spawnPosition the raid's spawnPosition point
     * @param distanceBehindSpawnPosition  how far behind the spawnPosition point the row is
     * @param backX X of the unit vector away from the village
     * @param backZ Z of the unit vector away from the village
     * @param yaw   the planes' heading in degrees
     * @param raid  the raid the crews join
     * @param wave  the raid wave of the crews
     */
    private static void spawnRow(ServerLevel level,
                                 SkyRidersSpawningTypes type,
                                 int count,
                                 Vec3 spawnPosition,
                                 int distanceBehindSpawnPosition,
                                 float backX,
                                 float backZ,
                                 float yaw,
                                 Raid raid,
                                 int wave) {
        double rowX = spawnPosition.x + backX * distanceBehindSpawnPosition;
        double rowZ = spawnPosition.z + backZ * distanceBehindSpawnPosition;

        for (int i = 0; i < count; i++) {
            float offset = (i - (count - 1) / 2f) * RAID_PLANE_SPACING;
            /* The side vector is the distanceBehindSpawnPosition vector turned 90 degrees. */
            double x = rowX - backZ * offset;
            double z = rowZ + backX * offset;
            double y = IllagerPilotAI.getHeightAboveSurfaceAt(level, x, z, spawnPosition.y,
                    IllagerPilotAI.PLANES_SPAWN_HEIGHT);

            PillagerAircraftFactory.spawnGroup(level, type, x, y, z, yaw, null, raid, wave);
        }
    }
}
