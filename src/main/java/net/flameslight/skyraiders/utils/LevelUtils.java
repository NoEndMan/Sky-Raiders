package net.flameslight.skyraiders.utils;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class LevelUtils {

    /**
     * Adds an entity to the level through the server's task queue.
     *
     * @param level  the level
     * @param entity the entity to add
     */
    public static void addEntity(ServerLevel level, Entity entity) {
        level.getServer().execute(() -> level.addFreshEntity(entity));
    }

    /**
     * Adds an entity and everything riding it to the level through the server's task queue.
     *
     * @param level  the level
     * @param entity the entity to add, with its passengers
     */
    public static void addEntityWithPassengers(ServerLevel level, Entity entity) {
        level.getServer().execute(() -> level.addFreshEntityWithPassengers(entity));
    }
}
