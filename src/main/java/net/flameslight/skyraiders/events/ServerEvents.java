package net.flameslight.skyraiders.events;

import net.flameslight.skyraiders.handlers.SkyRaidersGyrodyneSpawnHandler;
import net.flameslight.skyraiders.handlers.SkyRaidersRaidSpawnHandler;
import net.flameslight.skyraiders.handlers.PilotsFollowRangeBonusHandler;
import net.flameslight.skyraiders.mobs.goals.ModGoalsRegistry;
import net.flameslight.skyraiders.handlers.SkyRaidersOutpostSpawnHandler;
import net.flameslight.skyraiders.SkyRaiders;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SkyRaiders.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEvents {
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof AbstractIllager illager)
                || !(event.getLevel() instanceof ServerLevel level))
            return;

        if (!event.loadedFromDisk()) {
            SkyRaidersRaidSpawnHandler.onRaiderJoin(level, illager);
            SkyRaidersGyrodyneSpawnHandler.onRaiderJoin(event, level, illager);

            if (event.isCanceled())
                return;
        }

        ModGoalsRegistry.addGoals(illager);
    }

    @SubscribeEvent
    public static void onEntityMountingChange(EntityMountEvent event) {
        PilotsFollowRangeBonusHandler.onMountChange(event);
    }


    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.isNewChunk() && event.getLevel() instanceof ServerLevel level)
            SkyRaidersOutpostSpawnHandler.onNewChunkLoad(event, level);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END)
            SkyRaidersOutpostSpawnHandler.onServerTick();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SkyRaidersOutpostSpawnHandler.onServerStopped();
    }
}
