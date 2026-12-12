package net.flameslight.skyraiders.config;

import net.flameslight.skyraiders.types.SkyRidersSpawningTypes;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The mod's common config: general options, options for every illager pilot, and one section per Sky Rider variation
 * (pillager_on_biplane, pillager_on_gyrodyne, pillager_on_bamboohopper). Every getter returns its default until the
 * config has loaded.
 */
public class CommonConfig {
    /** Default of isDebugMod. */
    public static final boolean DEFAULT_DEBUG_MOD = false;

    /** The registered common config spec. */
    public static final ForgeConfigSpec SPEC;
    /** isDebugMod option. */
    public static final ForgeConfigSpec.BooleanValue DEBUG_MOD;
    /** Sky Riders: stop Immersive Pillagers' controller on illager-flown aircraft. */
    public static final ForgeConfigSpec.BooleanValue TAKE_OVER_IMMERSIVE_PILLAGERS;

    /** Sky Riders: how far ahead planes check the terrain. */
    public static final ForgeConfigSpec.DoubleValue LOOK_AHEAD_FAR;
    /** Sky Riders: climb rate the terrain check assumes for a plane. */
    public static final ForgeConfigSpec.DoubleValue MAX_CLIMB_PER_TICK;

    /** Biplane: Biplanes a raid gets at Bad Omen level 1. */
    public static final ForgeConfigSpec.IntValue RAID_PLANES_MIN;
    /** Biplane: Biplanes a raid gets at Bad Omen level 5 and above. */
    public static final ForgeConfigSpec.IntValue RAID_PLANES_MAX;
    /** Biplane: fewest Biplanes around a newly generated outpost. */
    public static final ForgeConfigSpec.IntValue OUTPOST_PLANES_MIN;
    /** Biplane: most Biplanes around a newly generated outpost. */
    public static final ForgeConfigSpec.IntValue OUTPOST_PLANES_MAX;
    /** Biplane: the cannon only fires at targets closer than this. */
    public static final ForgeConfigSpec.DoubleValue BIPLANE_CANNON_OPEN_FIRE_RANGE;
    /** Biplane: bullets the cannon fires before it must reload. */
    public static final ForgeConfigSpec.IntValue BIPLANE_CANNON_MAX_BULLETS;
    /** Biplane: ticks an empty cannon takes to reload. */
    public static final ForgeConfigSpec.IntValue BIPLANE_CANNON_RELOAD_TIME_IN_TICKS;
    /** Biplane: added to the follow range of an illager riding it. */
    public static final ForgeConfigSpec.DoubleValue BIPLANE_PILOTS_FOLLOW_RANGE_BONUS;

    /** Gyrodyne: chance that a natural, patrol or raid pillager arrives as the riding partner of a Gyrodyne. */
    public static final ForgeConfigSpec.DoubleValue GYRODYNE_REPLACE_CHANCE;
    /** Gyrodyne: the cannon only fires at targets closer than this. */
    public static final ForgeConfigSpec.DoubleValue GYRODYNE_CANNON_OPEN_FIRE_RANGE;
    /** Gyrodyne: bullets the cannon fires before it must reload. */
    public static final ForgeConfigSpec.IntValue GYRODYNE_CANNON_MAX_BULLETS;
    /** Gyrodyne: ticks an empty cannon takes to reload. */
    public static final ForgeConfigSpec.IntValue GYRODYNE_CANNON_RELOAD_TIME_IN_TICKS;
    /** Gyrodyne: added to the follow range of an illager riding it. */
    public static final ForgeConfigSpec.DoubleValue GYRODYNE_PILOTS_FOLLOW_RANGE_BONUS;

    /** Bamboo Hopper: Bamboo Hoppers a raid gets at Bad Omen level 1. */
    public static final ForgeConfigSpec.IntValue RAID_BAMBOO_HOPPERS_MIN;
    /** Bamboo Hopper: Bamboo Hoppers a raid gets at Bad Omen level 5 and above. */
    public static final ForgeConfigSpec.IntValue RAID_BAMBOO_HOPPERS_MAX;
    /** Bamboo Hopper: the cannon only fires at targets closer than this. */
    public static final ForgeConfigSpec.DoubleValue BAMBOO_HOPPER_CANNON_OPEN_FIRE_RANGE;
    /** Bamboo Hopper: bullets the cannon fires before it must reload. */
    public static final ForgeConfigSpec.IntValue BAMBOO_HOPPER_CANNON_MAX_BULLETS;
    /** Bamboo Hopper: ticks an empty cannon takes to reload. */
    public static final ForgeConfigSpec.IntValue BAMBOO_HOPPER_CANNON_RELOAD_TIME_IN_TICKS;
    /** Bamboo Hopper: added to the follow range of an illager riding it. */
    public static final ForgeConfigSpec.DoubleValue BAMBOO_HOPPER_PILOTS_FOLLOW_RANGE_BONUS;

    /** Bomb Relay: every bomb bay drops its bombs down with a small forward drift, not only the Sky Riders' ones. */
    public static final ForgeConfigSpec.BooleanValue BOMBS_DROPPED_DOWN_FOR_EVERYONE;
    /** Bomb Relay: seconds between two bomb attacks. */
    public static final ForgeConfigSpec.IntValue BOMBS_ATTACK_COOLDOWN_IN_SECONDS;
    /** Bomb Relay: bomb bay volleys in one bomb attack. */
    public static final ForgeConfigSpec.IntValue BOMB_VOLLEYS_PER_ATTACK;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("common mod configuration.").push("General Mod Settings");
        TAKE_OVER_IMMERSIVE_PILLAGERS = builder
                .comment("With Immersive Pillagers installed: When on, this mod flies every aircraft piloted by a",
                        "pillager or a vindicator. When off, Immersive Pillagers' own controller flies the Gyrodynes and",
                        "this mod flies every other vehicle.",
                        "Default value: true.")
                .define("takeOverImmersivePillagersAircraft", true);
        builder.pop();
        DEBUG_MOD = builder
                .comment("Enables this mod's own [DEBUG] log lines.",
                        "Default value: false.")
                .define("isDebugMod", DEFAULT_DEBUG_MOD);

        builder.comment("General settings that applies for every pillager or vindicator piloting an Immersive Aircraft vehicle.")
                .push("General Sky Raiders Settings");
        LOOK_AHEAD_FAR = builder
                .comment("How far ahead planes check the terrain, in blocks. They read the ground height every 2 blocks",
                        "up to this distance, then climb over ground that is too high, or turn away when they cannot",
                        "climb over it in time.",
                        "Default value: 96.")
                .defineInRange("lookAheadFar", 96.0, 8.0, 512.0);
        MAX_CLIMB_PER_TICK = builder
                .comment("Climb rate the terrain check assumes for a plane, in blocks per tick. It decides whether a",
                        "plane can climb over high ground in time, or must turn away from it.",
                        "Default value: 0.3.")
                .defineInRange("maxClimbPerTick", 0.3, 0.01, 4.0);
        builder.pop();

        builder.comment("pillager_on_gyrodyne, a pillager pilot with a pillager riding partner. Its options also apply to",
                        "illagers flying any other helicopter like vehicles. Loot table: skyraiders:sky_riders/gyrodyne")
                .push("Gyrodyne Sky Raider Settings");
        GYRODYNE_REPLACE_CHANCE = builder
                .comment("Chance that a pillager spawning naturally, with a patrol or with a raid wave, spawn instead as",
                        "the riding partner of a Gyrodyne sky raider, flown by a new pillager pilot. Only vanilla pillagers",
                        "that are not a patrol/raid captain, and not under some terrain, could be replaced by the mod.",
                        "Default value: 0.1.")
                .defineInRange("gyrodyneReplaceChance", 0.1, 0.0, 1.0);
        GYRODYNE_CANNON_OPEN_FIRE_RANGE = builder
                .comment("Gyrodyne sky raider would only fire the rotary cannon at a target closer than this many blocks.",
                        "Default value: 16.")
                .defineInRange("cannonOpenFireRange", 16.0, 1.0, 128.0);
        GYRODYNE_CANNON_MAX_BULLETS = defineCannonMaxBullets(builder, 8);
        GYRODYNE_CANNON_RELOAD_TIME_IN_TICKS = defineCannonReloadTime(builder);
        GYRODYNE_PILOTS_FOLLOW_RANGE_BONUS = builder
                .comment("Added to the follow range of an illager while it rides Gyrodyne. The vanilla follow",
                        "range is 32 for pillagers and 12 for vindicators.",
                        "Default value: 16.")
                .defineInRange("followRangeBonus", 16.0, 0.0, 256.0);
        builder.pop();

        builder.comment("pillager_on_biplane sky raider settings. Its options also apply to illagers flying any other",
                        "plane like vehicle, expect for Bamboo Hopper sky raider, which use its own settings.",
                        "Loot table: skyraiders:sky_riders/biplane")
                .push("Biplane Sky Raider Settings");
        RAID_PLANES_MIN = builder
                .comment("Total amount of Biplanes sky raiders in a raid at Bad Omen level 1. Levels 2 to 4 get more up",
                        "to raidMaxCount, and at level 5, the used amount is set to raidMaxCount. Planes come in waves of",
                        "1, 3, 5 and so on, and each of those waves gets a share of the used count.",
                        "For example, wave 3 of 5 gets 60%. For a raid started a Level 1 Bad Omen and raidMinCount=5,",
                        "the 60% results of 3 Biplanes sky raiders to spawn on that wave.",
                        "Default value: 5")
                .defineInRange("raidMinCount", 5, 0, 32);
        RAID_PLANES_MAX = builder
                .comment("Biplanes sky raiders of a raid at Bad Omen level 5 and above.",
                        "Default value: 12.")
                .defineInRange("raidMaxCount", 12, 0, 32);
        OUTPOST_PLANES_MIN = builder
                .comment("Fewest Biplanes sky raiders spawned around a newly generated pillager outpost.",
                        "Default value: 3.")
                .defineInRange("outpostMinCount", 3, 0, 32);
        OUTPOST_PLANES_MAX = builder
                .comment("Most Biplanes sky raiders spawned around a newly generated pillager outpost. Chosen at random",
                        "between min and max.",
                        "Default value: 6.")
                .defineInRange("outpostMaxCount", 6, 0, 32);
        BIPLANE_CANNON_OPEN_FIRE_RANGE = builder
                .comment("Biplanes sky raiders only fires the rotary cannon at a target closer than this many blocks.",
                        "Default value: 34.")
                .defineInRange("cannonOpenFireRange", 34.0, 1.0, 128.0);
        BIPLANE_CANNON_MAX_BULLETS = defineCannonMaxBullets(builder, 12);
        BIPLANE_CANNON_RELOAD_TIME_IN_TICKS = defineCannonReloadTime(builder);
        BIPLANE_PILOTS_FOLLOW_RANGE_BONUS = builder
                .comment("Added to the follow range of an illager while it rides a Biplane. The vanilla follow",
                        "range is 32 for pillagers and 12 for vindicators.",
                        "Default value: 64.")
                .defineInRange("followRangeBonus", 64.0, 0.0, 256.0);
        builder.pop();

        builder.comment("pillager_on_bamboohopper sky raider settings.",
                        "Loot table: skyraiders:sky_riders/bamboo_hopper")
                .push("Bamboo Hopper Sky Raider settings");
        RAID_BAMBOO_HOPPERS_MIN = builder
                .comment("Total amount of Bamboo-Hopper sky raiders in a raid at Bad Omen level 1. Levels 2 to 4 get more up",
                        "to raidMaxCount, and at level 5, the used amount is set to raidMaxCount. Planes come in waves of",
                        "1, 3, 5 and so on, and each of those waves gets a share of the used count.",
                        "For example, wave 3 of 5 gets 60%. For a raid started a Level 1 Bad Omen and raidMinCount=5,",
                        "the 60% results of 3 Biplanes sky raiders to spawn on that wave.",
                        "Default value: 1.")
                .defineInRange("raidMinCount", 1, 0, 32);
        RAID_BAMBOO_HOPPERS_MAX = builder
                .comment("Bamboo Hoppers of a raid at Bad Omen level 5 and above.",
                        "Default value: 4.")
                .defineInRange("raidMaxCount", 4, 0, 32);
        BAMBOO_HOPPER_CANNON_OPEN_FIRE_RANGE = builder
                .comment("The rotary cannon only fires at a target closer than this many blocks.",
                        "Default value: 38.")
                .defineInRange("cannonOpenFireRange", 38.0, 1.0, 128.0);
        BAMBOO_HOPPER_CANNON_MAX_BULLETS = defineCannonMaxBullets(builder, 16);
        BAMBOO_HOPPER_CANNON_RELOAD_TIME_IN_TICKS = defineCannonReloadTime(builder);
        BAMBOO_HOPPER_PILOTS_FOLLOW_RANGE_BONUS = builder
                .comment("Added to the follow range of an illager while it rides this vehicle. The vanilla follow",
                        "range is 32 for pillagers and 12 for vindicators.",
                        "Default value: 64.")
                .defineInRange("followRangeBonus", 64.0, 0.0, 256.0);
        builder.pop();

        builder.comment("Applies to every vehicle with a bomb bay.")
                .push("Bomb Bay Settings");
        BOMBS_DROPPED_DOWN_FOR_EVERYONE = builder
                .comment("Immersive Aircraft's Bomb Bays shoot their bombs ahead at the plane's full speed.",
                        "This mod makes Bomb Bays drop their bombs down, with a small drift in the flight direction.",
                        "When on, this applies to everyone, including players.",
                        "When off, it applies only to vehicles piloted by a pillager or a vindicator.",
                        "Default value: true.")
                .define("bombsDroppedDownForEveryone", true);
        BOMBS_ATTACK_COOLDOWN_IN_SECONDS = builder
                .comment("Seconds between two bomb attacks by a sky raider.",
                        "Default value: 20.")
                .defineInRange("bombsAttackCooldownInSeconds", 20, 1, 600);
        BOMB_VOLLEYS_PER_ATTACK = builder
                .comment("How many times a sky raider drops bombs in a single bomb attack by a sky raider.",
                        "A bomb is dropped per bomb bay on the vehicle. For example, a Bamboo Hopper has 2",
                        "bomb bays, so with bombVolleysPerAttack=4, a sky raider Bamboo Hopper would drop 8 bombs",
                        "per attack. The time between attacks (bombCooldownSeconds) starts after the last drop.",
                        "Default value: 4.")
                .defineInRange("bombVolleysPerAttack", 4, 1, 16);
        builder.pop();

        SPEC = builder.build();
    }

    private static ForgeConfigSpec.IntValue defineCannonMaxBullets(ForgeConfigSpec.Builder builder, int defaultBullets) {
        return builder
                .comment("How many bullets the rotary cannon fires before it must reload. Changes of this option applies",
                        "from the next pillager/vindicator that takes over a supported Immersive Aircraft vehicle.",
                        "Default value: " + defaultBullets + ".")
                .defineInRange("cannonMaxBullets", defaultBullets, 1, 256);
    }

    private static ForgeConfigSpec.IntValue defineCannonReloadTime(ForgeConfigSpec.Builder builder) {
        return builder
                .comment("How long an empty rotary cannon takes to reload, in ticks (20 ticks are 1 second).",
                        "Sky raiders reloads while no target is in cannonOpenFireRange, and each reload time is relative",
                        "to how much bullets the sky raider is missing. Changes of this option applies from the next",
                        "pilot that takes over a vehicle.",
                        "Default value: 40.")
                .defineInRange("cannonReloadTimeInTicks", 40, 1, 1200);
    }

    public static boolean isDebugMod() {
        return SPEC.isLoaded() ? DEBUG_MOD.get() : DEFAULT_DEBUG_MOD;
    }

    public static double getCannonOpenFireRange(SkyRidersSpawningTypes type) {
        return switch (type) {
            case BIPLANE -> BIPLANE_CANNON_OPEN_FIRE_RANGE.get();
            case GYRODYNE -> GYRODYNE_CANNON_OPEN_FIRE_RANGE.get();
            case BAMBOO_HOPPER -> BAMBOO_HOPPER_CANNON_OPEN_FIRE_RANGE.get();
        };
    }

    public static int getCannonMaxBullets(SkyRidersSpawningTypes type) {
        return switch (type) {
            case BIPLANE -> BIPLANE_CANNON_MAX_BULLETS.get();
            case GYRODYNE -> GYRODYNE_CANNON_MAX_BULLETS.get();
            case BAMBOO_HOPPER -> BAMBOO_HOPPER_CANNON_MAX_BULLETS.get();
        };
    }

    public static int getCannonReloadTimeInTicks(SkyRidersSpawningTypes type) {
        return switch (type) {
            case BIPLANE -> BIPLANE_CANNON_RELOAD_TIME_IN_TICKS.get();
            case GYRODYNE -> GYRODYNE_CANNON_RELOAD_TIME_IN_TICKS.get();
            case BAMBOO_HOPPER -> BAMBOO_HOPPER_CANNON_RELOAD_TIME_IN_TICKS.get();
        };
    }

    public static double getPilotsFollowRangeBonus(SkyRidersSpawningTypes type) {
        return switch (type) {
            case BIPLANE -> BIPLANE_PILOTS_FOLLOW_RANGE_BONUS.get();
            case GYRODYNE -> GYRODYNE_PILOTS_FOLLOW_RANGE_BONUS.get();
            case BAMBOO_HOPPER -> BAMBOO_HOPPER_PILOTS_FOLLOW_RANGE_BONUS.get();
        };
    }
}
