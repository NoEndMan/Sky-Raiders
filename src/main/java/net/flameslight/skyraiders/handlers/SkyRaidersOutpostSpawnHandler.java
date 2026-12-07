package net.flameslight.skyraiders.handlers;

import net.flameslight.skyraiders.PillagerAircraftFactory;
import net.flameslight.skyraiders.config.CommonConfig;
import net.flameslight.skyraiders.mobs.ai.IllagerPilotAI;
import net.flameslight.skyraiders.types.SkyRidersSpawningTypes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.level.ChunkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Spawns Biplanes that circle a newly generated pillager outpost. When a new chunk that holds
 * the start of an outpost loads, the outpost is queued once, and then its planes spawn when all the outpost's chunks are
 * loaded. Outposts generated before never get planes.
 */
public final class SkyRaidersOutpostSpawnHandler {

    /* Ticks between two checks of the queued outposts. */
    private static final int CHECK_INTERVAL_TICKS = 40;
    /* Radius of the circle the planes spawn on, around the outpost center. */
    private static final int SPAWN_RADIUS = 24;

    /* Outposts waiting for their chunks to be fully loaded, server thread only. */
    private static final List<PendingOutpost> PENDING = new ArrayList<>();
    private static int checkCountdown = CHECK_INTERVAL_TICKS;

    /* The registries the outpost structure was looked up in, and the structure found there (null when missing). */
    @Nullable
    private static RegistryAccess cachedRegistries;
    @Nullable
    private static Structure cachedOutpost;

    /**
     * An outpost waiting for its planes.
     *
     * @param level the outpost's level
     * @param box   the outpost's bounding box
     */
    private record PendingOutpost(ServerLevel level, BoundingBox box) {}

    public static void onServerStopped() {
        cachedRegistries = null;
        cachedOutpost = null;
        PENDING.clear();
    }

    /**
     * Queues the outpost whose structure start is in a newly generated chunk.
     */
    public static void onNewChunkLoad(ChunkEvent.Load event, ServerLevel level) {
        RegistryAccess registries = level.registryAccess();

        /* Looked up once per world: every level of a world shares its registries, a newly opened world has new ones. */
        if (registries != cachedRegistries) {
            cachedRegistries = registries;
            cachedOutpost = registries.registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.PILLAGER_OUTPOST);
        }

        Structure outpost = cachedOutpost;

        if (outpost == null)
            return;

        StructureStart start = event.getChunk().getAllStarts().get(outpost);
        if (start == null || !start.isValid() || start.getBoundingBox().equals(BoundingBox.infinite()))
            return;

        PENDING.add(new PendingOutpost(level, start.getBoundingBox()));
    }

    /**
     * Spawns the planes of every queued outpost whose chunks are all fully loaded.
     */
    public static void onServerTick() {
        if (PENDING.isEmpty() || --checkCountdown > 0)
            return;

        checkCountdown = CHECK_INTERVAL_TICKS;

        Iterator<PendingOutpost> iterator = PENDING.iterator();
        while (iterator.hasNext()) {
            PendingOutpost outpost = iterator.next();

            if (areChunksLoaded(outpost.level(), outpost.box())) {
                iterator.remove();
                spawnPlanes(outpost.level(), outpost.box());
            }
        }
    }

    /**
     * Tells whether every chunk of a bounding box is loaded and full, without loading any.
     *
     * @param level the level
     * @param box   the bounding box
     * @return true when all its chunks are full
     */
    private static boolean areChunksLoaded(ServerLevel level, BoundingBox box) {
        ServerChunkCache chunks = level.getChunkSource();

        for (int chunkX = box.minX() >> 4; chunkX <= box.maxX() >> 4; chunkX++)
            for (int chunkZ = box.minZ() >> 4; chunkZ <= box.maxZ() >> 4; chunkZ++)
                if (chunks.getChunkNow(chunkX, chunkZ) == null)
                    return false;

        return true;
    }

    /**
     * Spawns between outpostPlanesMin and outpostPlanesMax planes, evenly spaced on a circle around the outpost
     * center, 26 blocks above the ground. Each circles its spawn point, so they stay over the outpost.
     *
     * @param level the level
     * @param box   the outpost's bounding box
     */
    private static void spawnPlanes(ServerLevel level, BoundingBox box) {
        int min = CommonConfig.OUTPOST_PLANES_MIN.get();
        int count = min + level.random.nextInt(Math.max(CommonConfig.OUTPOST_PLANES_MAX.get() - min, 0) + 1);
        float start = level.random.nextFloat() * Mth.TWO_PI;
        double centerX = box.getCenter().getX() + 0.5;
        double centerZ = box.getCenter().getZ() + 0.5;

        for (int i = 0; i < count; i++) {
            float angle = start + Mth.TWO_PI * i / count;
            double x = centerX + Mth.cos(angle) * SPAWN_RADIUS;
            double z = centerZ + Mth.sin(angle) * SPAWN_RADIUS;
            double y = IllagerPilotAI.getHeightAboveSurfaceAt(level, x, z, box.minY(),
                    IllagerPilotAI.PLANES_SPAWN_HEIGHT);
            float yaw = Mth.wrapDegrees(angle * Mth.RAD_TO_DEG);

            PillagerAircraftFactory.spawnGroup(level, SkyRidersSpawningTypes.BIPLANE, x, y, z,
                    yaw, null, null, 0);
        }
    }
}
