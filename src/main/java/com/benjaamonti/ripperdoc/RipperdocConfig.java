package com.benjaamonti.ripperdoc;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server settings, stored per world in {@code serverconfig/ripperdoc-server.toml}.
 */
public final class RipperdocConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue MAX_HUMANITY;
    public static final ModConfigSpec.IntValue HUMANITY_CAP;
    public static final ModConfigSpec.IntValue ENGRAM_HUMANITY;
    public static final ModConfigSpec.IntValue MOUNTED_UPGRADE_HUMANITY;

    public static final ModConfigSpec.EnumValue<PsychosisMode> PSYCHOSIS_MODE;
    public static final ModConfigSpec.BooleanValue LAST_STAGE_DEATH;
    public static final ModConfigSpec.IntValue LAST_STAGE_SECONDS;
    public static final ModConfigSpec.IntValue LEVEL_1_BELOW;
    public static final ModConfigSpec.IntValue LEVEL_2_BELOW;
    public static final ModConfigSpec.IntValue LEVEL_3_BELOW;
    public static final ModConfigSpec.DoubleValue REJECTION_DAMAGE;
    public static final ModConfigSpec.IntValue REJECTION_INTERVAL;

    public static final ModConfigSpec.IntValue BASE_ENERGY_CAPACITY;
    public static final ModConfigSpec.IntValue CHARGE_CAPSULE_ENERGY;
    public static final ModConfigSpec.BooleanValue SLEEP_FILLS_BATTERY;
    public static final ModConfigSpec.IntValue ENERGY_PER_FOOD_EATEN;
    public static final ModConfigSpec.DoubleValue UNPOWERED_ARM_MINING;
    public static final ModConfigSpec.DoubleValue UNPOWERED_ARM_DAMAGE;

    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_IMPLANTS;

    public static final ModConfigSpec.DoubleValue ENGINEERING_CHANCE;
    public static final ModConfigSpec.DoubleValue SCANNER_CHANCE;
    public static final ModConfigSpec.DoubleValue SCANNER_CHANCE_PER_EXTRA;
    public static final ModConfigSpec.IntValue SCANNER_TIME;
    public static final ModConfigSpec.IntValue CHARGER_FE_PER_ENERGY;

    public static final ModConfigSpec.EnumValue<DeathMode> DEATH_MODE;
    public static final ModConfigSpec.BooleanValue DEATH_KEEP_INVENTORY;
    public static final ModConfigSpec.DoubleValue DEATH_DAMAGE_CHANCE;
    public static final ModConfigSpec.IntValue WEAR_INTERVAL;

    public static final ModConfigSpec.BooleanValue CYBERZOMBIES;
    public static final ModConfigSpec.DoubleValue CYBERZOMBIE_DROP_CHANCE;
    public static final ModConfigSpec.BooleanValue WORN_DROPS;
    public static final ModConfigSpec.DoubleValue BRUTE_CHANCE;
    public static final ModConfigSpec.BooleanValue ZOMBIE_CLOTHES;
    public static final ModConfigSpec.BooleanValue CYBERZOMBIE_KATANAS;
    public static final ModConfigSpec.BooleanValue IMPLANTED_MOBS;
    public static final ModConfigSpec.DoubleValue ELITE_BRUTE_CHANCE;
    public static final ModConfigSpec.DoubleValue CHROMED_WARDEN_CHANCE;
    public static final ModConfigSpec.DoubleValue EXTRA_IMPLANT_DROP_CHANCE;
    public static final ModConfigSpec.DoubleValue CYBER_HUSK_CHANCE;
    public static final ModConfigSpec.DoubleValue CYBER_DROWNED_CHANCE;
    public static final ModConfigSpec.DoubleValue CHROMED_WITHER_SKELETON_CHANCE;
    public static final ModConfigSpec.DoubleValue BIOHACKER_WITCH_CHANCE;
    public static final ModConfigSpec.DoubleValue MANTIS_VINDICATOR_CHANCE;
    public static final ModConfigSpec.DoubleValue NETRUNNER_EVOKER_CHANCE;
    public static final ModConfigSpec.DoubleValue CHROMED_HOGLIN_CHANCE;
    public static final ModConfigSpec.DoubleValue SCRAP_PIGLIN_CHANCE;
    public static final ModConfigSpec.DoubleValue CHROMED_ZOMBIFIED_PIGLIN_CHANCE;
    public static final ModConfigSpec.DoubleValue CHROMED_POLAR_BEAR_CHANCE;
    public static final ModConfigSpec.DoubleValue IRIDIUM_GOLEM_CHANCE;
    public static final ModConfigSpec.DoubleValue BUNKER_IRIDIUM_GOLEM_CHANCE;
    public static final ModConfigSpec.IntValue MONOWIRE_RANGE;
    public static final ModConfigSpec.IntValue MONOWIRE_ENERGY;
    public static final ModConfigSpec.DoubleValue MONOWIRE_DAMAGE;
    public static final ModConfigSpec.DoubleValue MONOWIRE_PULL_SPEED;
    public static final ModConfigSpec.IntValue ARM_CANNON_ENERGY;
    public static final ModConfigSpec.DoubleValue ARM_CANNON_NUGGET_DAMAGE;
    public static final ModConfigSpec.IntValue ARM_CANNON_RANGE;
    public static final ModConfigSpec.IntValue ARM_CANNON_COOLDOWN;
    public static final ModConfigSpec.IntValue ARM_CANNON_HEAVY_COOLDOWN;
    public static final ModConfigSpec.IntValue MACHINE_GUN_ENERGY;
    public static final ModConfigSpec.IntValue MACHINE_GUN_ARROW_INTERVAL;
    public static final ModConfigSpec.IntValue MACHINE_GUN_MISSILE_INTERVAL;
    public static final ModConfigSpec.DoubleValue MACHINE_GUN_ARROW_DAMAGE;
    public static final ModConfigSpec.DoubleValue MISSILE_POWER;
    public static final ModConfigSpec.DoubleValue MINI_MISSILE_POWER;
    public static final ModConfigSpec.DoubleValue MINI_MISSILE_HIT_DAMAGE;
    public static final ModConfigSpec.DoubleValue MINI_MISSILE_BLAST_DAMAGE;
    public static final ModConfigSpec.BooleanValue MINI_MISSILES_BREAK_BLOCKS;
    public static final ModConfigSpec.BooleanValue MISSILES_BREAK_BLOCKS;
    public static final ModConfigSpec.BooleanValue MISSILES_HURT_SHOOTER;
    public static final ModConfigSpec.IntValue ARC_CANNON_ENERGY;
    public static final ModConfigSpec.DoubleValue ARC_CANNON_DAMAGE;
    public static final ModConfigSpec.IntValue ARC_CANNON_RANGE;
    public static final ModConfigSpec.IntValue SANDEVISTAN_DURATION;
    public static final ModConfigSpec.IntValue SANDEVISTAN_COOLDOWN;
    public static final ModConfigSpec.IntValue SANDEVISTAN_RADIUS;
    public static final ModConfigSpec.IntValue SANDEVISTAN_SLOWDOWN;
    public static final ModConfigSpec.IntValue SANDEVISTAN_ENERGY;
    public static final ModConfigSpec.BooleanValue SANDEVISTAN_SLOWS_PLAYERS;
    public static final ModConfigSpec.IntValue ARC_CANNON_COOLDOWN;
    public static final ModConfigSpec.BooleanValue NETRUN_PVP;
    public static final ModConfigSpec.BooleanValue GIVE_FIELD_MANUAL;
    public static final ModConfigSpec.BooleanValue RIPPERDOC_VISITS;
    public static final ModConfigSpec.IntValue RIPPERDOC_VISIT_MINUTES;
    public static final ModConfigSpec.IntValue RIPPERDOC_VISIT_CHANCE;
    public static final ModConfigSpec.DoubleValue RIPPERDOC_PRICE_MULTIPLIER;
    public static final ModConfigSpec.IntValue CYBERPSYCHO_AFTER_SALES;
    public static final ModConfigSpec.IntValue STREET_INSTALL_MAX_HUMANITY;
    public static final ModConfigSpec.IntValue STREET_INSTALL_EXTRA_HUMANITY;
    public static final ModConfigSpec.IntValue SCRAPPER_TICKS;
    public static final ModConfigSpec.IntValue NETRUN_RANGE;
    public static final ModConfigSpec.IntValue CYBERDECK_RAM;
    public static final ModConfigSpec.IntValue RAM_REGEN_SECONDS;

    public static final ModConfigSpec.BooleanValue FULL_BORG;
    public static final ModConfigSpec.IntValue FULL_BORG_MAX_HUMANITY;
    public static final ModConfigSpec.IntValue FULL_BORG_SURGERY_SECONDS;
    public static final ModConfigSpec.IntValue FULL_BORG_SURGERY_ENERGY;
    public static final ModConfigSpec.IntValue FULL_BORG_BREAK_PERCENT;
    public static final ModConfigSpec.IntValue FULL_BORG_TRIAL_SECONDS;
    public static final ModConfigSpec.IntValue FULL_BORG_TRIAL_SQUAD;
    public static final ModConfigSpec.IntValue FULL_BORG_TRIAL_PSYCHOS;
    public static final ModConfigSpec.IntValue FULL_BORG_SLOT_CAPACITY;
    public static final ModConfigSpec.IntValue FULL_BORG_POTION_PERCENT;
    public static final ModConfigSpec.IntValue FULL_BORG_SHUTDOWN_SECONDS;

    public static final ModConfigSpec.IntValue REACTOR_OUTPUT;
    public static final ModConfigSpec.IntValue REACTOR_CELL_ENERGY;
    public static final ModConfigSpec.IntValue REACTOR_CELLS_HELD;
    public static final ModConfigSpec.IntValue GENERATOR_FE_PER_TICK;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Humanity is lost with every implant installed.").push("humanity");
        MAX_HUMANITY = builder
                .comment("Humanity a player has with no implants installed.")
                .defineInRange("maxHumanity", 100, 1, 10_000);
        HUMANITY_CAP = builder
                .comment("The most maximum humanity a player can reach by using memory engrams.",
                        "Has no effect when it is at or below maxHumanity.")
                .defineInRange("humanityCap", 150, 1, 10_000);
        ENGRAM_HUMANITY = builder
                .comment("Maximum humanity each memory engram adds, for good.")
                .defineInRange("engramHumanity", 5, 0, 10_000);
        MOUNTED_UPGRADE_HUMANITY = builder
                .comment("Percent of their usual humanity cost that upgrades mounted in a cyberarm or cyberleg cost.",
                        "0 means the limb pays for them; 100 means they cost as much as any other implant.")
                .defineInRange("mountedUpgradeHumanityPercent", 0, 0, 100);
        builder.pop();

        builder.comment("Cyberpsychosis sets in when implants push humanity too low. A body with no implants never gets it.")
                .push("cyberpsychosis");
        PSYCHOSIS_MODE = builder
                .comment("OFF turns it off. VISUAL keeps only the hallucinations. FULL adds the penalties from level 2 on.")
                .defineEnum("mode", PsychosisMode.FULL);
        LEVEL_1_BELOW = builder
                .comment("Level 1 (hallucinations: glitches on screen, sounds that aren't there) starts below this much humanity.")
                .defineInRange("level1Below", 25, -10_000, 10_000);
        LEVEL_2_BELOW = builder
                .comment("Level 2 (figures that vanish when you look, nausea, weakness, hunger) starts below this much humanity.")
                .defineInRange("level2Below", 15, -10_000, 10_000);
        LEVEL_3_BELOW = builder
                .comment("Level 3 (slowness, darkness, rejection damage) starts below this much humanity.")
                .defineInRange("level3Below", 0, -10_000, 10_000);
        LAST_STAGE_DEATH = builder
                .comment("If true, staying at level 3 in FULL mode for lastStageSeconds without neuropozyne kills the player.")
                .define("lastStageDeath", false);
        LAST_STAGE_SECONDS = builder
                .comment("Seconds at level 3 before a full breakdown, when lastStageDeath is on. Time below level 3 winds it back.")
                .defineInRange("lastStageSeconds", 300, 1, 86_400);
        REJECTION_DAMAGE = builder
                .comment("Damage dealt by cyberware rejection at level 3.")
                .defineInRange("rejectionDamage", 1.0, 0.0, 100.0);
        REJECTION_INTERVAL = builder
                .comment("Seconds between rejection damage at level 3.")
                .defineInRange("rejectionIntervalSeconds", 5, 1, 3600);
        builder.pop();

        builder.push("energy");
        BASE_ENERGY_CAPACITY = builder
                .comment("Energy a body can hold without any battery implant.")
                .defineInRange("baseCapacity", 0, 0, 1_000_000);
        CHARGE_CAPSULE_ENERGY = builder
                .comment("Energy a charge capsule puts straight into the battery. An internal battery holds 3000.")
                .defineInRange("chargeCapsuleEnergy", 1200, 0, 1_000_000);
        SLEEP_FILLS_BATTERY = builder
                .comment("Whether sleeping through the night fills the battery.")
                .define("sleepFillsBattery", true);
        ENERGY_PER_FOOD_EATEN = builder
                .comment("Energy given at once for each food point eaten with a metabolic generator installed.")
                .defineInRange("energyPerFoodEaten", 100, 0, 100_000);
        builder.comment("A cyberarm without power still moves, so you can always eat, open things and get to a charger,",
                "but slowly and weakly, and none of its upgrades work.").push("unpoweredArms");
        UNPOWERED_ARM_MINING = builder
                .comment("Mining speed of a hand on a cyberarm without power, as a fraction of normal.")
                .defineInRange("miningSpeed", 0.3, 0.0, 1.0);
        UNPOWERED_ARM_DAMAGE = builder
                .comment("Melee damage dealt with a cyberarm without power, as a fraction of normal.")
                .defineInRange("attackDamage", 0.5, 0.0, 1.0);
        builder.pop();
        builder.pop();

        builder.push("implants");
        DISABLED_IMPLANTS = builder
                .comment("Item ids of implants that can't be installed on this server, e.g. [\"ripperdoc:myomer_muscle\"].")
                .defineListAllowEmpty("disabled", List.of(), () -> "ripperdoc:",
                        o -> o instanceof String s && ResourceLocation.tryParse(s) != null);
        builder.pop();

        builder.comment("The monowire grapple in the hand slot.").push("monowire");
        MONOWIRE_RANGE = builder.comment("How far the line reaches, in blocks.").defineInRange("range", 30, 4, 128);
        MONOWIRE_ENERGY = builder.comment("Energy spent each time the line is fired.").defineInRange("energyPerShot", 25, 0, 10000);
        MONOWIRE_DAMAGE = builder.comment("Damage the tip does to a creature it hits.").defineInRange("hitDamage", 2.0, 0.0, 100.0);
        MONOWIRE_PULL_SPEED = builder.comment("How fast the line pulls you to where it caught, in blocks per tick (20 ticks a second).",
                "0 turns the pull off, so the line only holds you to swing on it.").defineInRange("pullSpeed", 0.8, 0.0, 3.0);
        builder.pop();

        builder.comment("The arm cannon in a cyberarm.").push("armCannon");
        ARM_CANNON_ENERGY = builder.comment("Energy spent on each shot.").defineInRange("energyPerShot", 25, 0, 10000);
        ARM_CANNON_NUGGET_DAMAGE = builder.comment("Damage a nugget round does to what it hits.").defineInRange("nuggetDamage", 6.0, 0.0, 100.0);
        ARM_CANNON_RANGE = builder.comment("How far a nugget round reaches, in blocks.").defineInRange("nuggetRange", 64, 4, 256);
        ARM_CANNON_COOLDOWN = builder.comment("Ticks (20 a second) before it can fire again after a nugget, snowball or charge.")
                .defineInRange("cooldownTicks", 12, 0, 1200);
        ARM_CANNON_HEAVY_COOLDOWN = builder.comment("Ticks before it can fire again after a missile, rocket or TNT.")
                .defineInRange("heavyCooldownTicks", 24, 0, 1200);
        builder.pop();

        builder.comment("The arm machine gun in a cyberarm. It fires arrows and mini missiles while right-click is held.").push("armMachineGun");
        // New key names, so worlds that saved the old slower defaults get the new ones.
        MACHINE_GUN_ENERGY = builder.comment("Energy spent on each round.").defineInRange("energyPerRound", 1, 0, 10000);
        MACHINE_GUN_ARROW_INTERVAL = builder.comment("Ticks (20 a second) between arrows. 1 fires every tick.")
                .defineInRange("ticksBetweenArrows", 1, 1, 1200);
        MACHINE_GUN_MISSILE_INTERVAL = builder.comment("Ticks between mini missiles. 1 fires every tick.")
                .defineInRange("ticksPerMiniMissile", 1, 1, 1200);
        MACHINE_GUN_ARROW_DAMAGE = builder.comment("Damage of each arrow before armor. Arrows from the machine gun don't leave the",
                "short time a creature can't be hurt again, so every arrow counts.").defineInRange("arrowDamage", 2.0, 0.0, 100.0);
        builder.pop();

        builder.comment("Missiles from the arm cannon and mini missiles from the arm machine gun.").push("missiles");
        MISSILE_POWER = builder.comment("Blast size of a missile. A creeper is 3, TNT is 4.").defineInRange("missilePower", 2.5, 0.0, 10.0);
        // New key names for the mini missile, so worlds that saved the old weaker defaults get the new ones.
        // Just under 2, where a block-breaking blast swaps its one puff for a big cloud that would hide a burst.
        MINI_MISSILE_POWER = builder.comment("Blast size of a mini missile: how far it reaches and how much it breaks.")
                .defineInRange("miniMissileBlastSize", 1.9, 0.0, 10.0);
        MINI_MISSILE_HIT_DAMAGE = builder.comment("Damage a mini missile does to what it hits, before the blast. Mini missiles",
                "don't leave the short time a creature can't be hurt again, so every one counts.")
                .defineInRange("miniMissileHitDamage", 4.0, 0.0, 100.0);
        MINI_MISSILE_BLAST_DAMAGE = builder.comment("Most damage a mini missile's blast does, right at its middle. It drops off",
                "toward the edge.").defineInRange("miniMissileBlastDamage", 4.0, 0.0, 100.0);
        MINI_MISSILES_BREAK_BLOCKS = builder.comment("If true, mini missile blasts break blocks. Some of the blocks drop, like",
                "other block blasts.").define("miniMissilesBreakBlocks", true);
        MISSILES_BREAK_BLOCKS = builder.comment("If true, arm cannon missile blasts break blocks like TNT.").define("breakBlocks", false);
        MISSILES_HURT_SHOOTER = builder.comment("If true, a missile's blast also hurts whoever fired it. It still pushes them.")
                .define("hurtShooter", false);
        builder.pop();

        builder.comment("The arc cannon in a cyberarm.").push("arcCannon");
        ARC_CANNON_ENERGY = builder.comment("Energy spent on each arc. An internal battery holds 3000.").defineInRange("energyPerShot", 2500, 0, 1000000);
        ARC_CANNON_DAMAGE = builder.comment("Damage the arc does to what it hits, on top of setting it alight.").defineInRange("damage", 8.0, 0.0, 100.0);
        ARC_CANNON_RANGE = builder.comment("How far the arc reaches, in blocks.").defineInRange("range", 25, 4, 128);
        ARC_CANNON_COOLDOWN = builder.comment("Seconds between arcs.").defineInRange("cooldownSeconds", 5, 0, 3600);
        builder.pop();

        builder.comment("The Sandevistan slows time around its user.").push("sandevistan");
        SANDEVISTAN_DURATION = builder.comment("Seconds time stays slowed.").defineInRange("durationSeconds", 6, 1, 600);
        SANDEVISTAN_COOLDOWN = builder.comment("Seconds from switching it on until it can be used again.").defineInRange("cooldownSeconds", 40, 0, 3600);
        SANDEVISTAN_RADIUS = builder.comment("How far from the user time slows, in blocks.").defineInRange("radius", 20, 2, 64);
        SANDEVISTAN_SLOWDOWN = builder.comment("How many times slower everything else moves. Mobs, projectiles, items and the like",
                "only get one tick in this many.").defineInRange("slowdown", 4, 2, 20);
        SANDEVISTAN_ENERGY = builder.comment("Energy spent each time it's switched on. An internal battery holds 3000.")
                .defineInRange("energyPerUse", 1200, 0, 1000000);
        SANDEVISTAN_SLOWS_PLAYERS = builder.comment("Other players inside the field get heavy Slowness while it lasts.")
                .define("slowPlayers", true);
        builder.pop();

        builder.comment("Quickhacks and breaches from a cyberdeck against players and implanted mobs.").push("netrunning");
        NETRUN_PVP = builder.comment("If false, players can't hack other players. Players also can't hack each other when the",
                "server has PvP off or they are on the same team without friendly fire.").define("pvpHacking", true);
        NETRUN_RANGE = builder.comment("How far away a target can be, in blocks.").defineInRange("range", 32, 4, 128);
        CYBERDECK_RAM = builder.comment("RAM a cyberdeck holds. Each quickhack costs RAM.").defineInRange("cyberdeckRam", 8, 1, 100);
        RAM_REGEN_SECONDS = builder.comment("Seconds a powered cyberdeck takes to get back one RAM.").defineInRange("ramRegenSeconds", 2, 1, 3600);
        builder.pop();

        builder.comment("Machines that take implants apart and make new ones, same defaults as the original.").push("machines");
        ENGINEERING_CHANCE = builder
                .comment("Percent chance that dismantling an implant with paper in the Engineering Table gives its blueprint.")
                .defineInRange("engineeringBlueprintChance", 15.0, 0.0, 100.0);
        SCANNER_CHANCE = builder
                .comment("Percent chance that a finished scan gives a blueprint.")
                .defineInRange("scannerBlueprintChance", 10.0, 0.0, 100.0);
        SCANNER_CHANCE_PER_EXTRA = builder
                .comment("Extra percent chance for every additional copy of the implant being scanned. The total is capped at 50.")
                .defineInRange("scannerChancePerExtraItem", 10.0, 0.0, 100.0);
        SCANNER_TIME = builder
                .comment("Ticks one scan takes. 24000 is one Minecraft day.")
                .defineInRange("scannerTicks", 24000, 20, 1_000_000);
        SCRAPPER_TICKS = builder
                .comment("Ticks the Scrapper takes to break one implant into scrap. 20 is one second.")
                .defineInRange("scrapperTicks", 80, 1, 24000);
        CHARGER_FE_PER_ENERGY = builder
                .comment("Forge Energy the Cyberware Charger spends for each point of implant energy it gives.")
                .defineInRange("chargerFePerEnergy", 1, 0, 1_000_000);
        builder.pop();

        builder.comment("What happens to a player's implants when they die.").push("death");
        DEATH_MODE = builder
                .comment("KEEP: implants stay in the body. DROP: implants fall where the player died and they respawn",
                        "with natural body parts. DROP_DAMAGED: like DROP, but some of the dropped implants are worn.")
                .defineEnum("mode", DeathMode.KEEP);
        DEATH_KEEP_INVENTORY = builder
                .comment("With the keepInventory game rule on, implants always stay in the body.")
                .define("respectKeepInventory", true);
        DEATH_DAMAGE_CHANCE = builder
                .comment("With DROP_DAMAGED, percent chance each dropped implant comes out worn (a quarter to three",
                        "quarters of the way to broken).")
                .defineInRange("damagedChance", 50.0, 0.0, 100.0);
        builder.pop();

        builder.comment("Implants wear out with use. A fully worn implant stops working until it's repaired with",
                "chrome plating at an anvil. Natural parts and the parts that replace them never wear.").push("wear");
        WEAR_INTERVAL = builder
                .comment("Seconds of use for each point of wear; an implant breaks at 1000. 0 turns wear off.",
                        "The default of 120 gives a bit over 33 hours of use.")
                .defineInRange("secondsPerPoint", 120, 0, 1_000_000);
        builder.pop();

        builder.comment("Cyberzombies and the gear zombies can spawn with. Spawn weight and biomes are in the",
                "data pack file data/ripperdoc/neoforge/biome_modifier/cyberzombies.json.").push("mobs");
        CYBERZOMBIES = builder
                .comment("Lets Cyberzombies spawn, naturally and near radio beacons.")
                .define("cyberzombies", true);
        CYBERZOMBIE_DROP_CHANCE = builder
                .comment("Percent chance an implanted mob drops one of its implants, scavenged. Looting adds 5 per level.")
                .defineInRange("implantDropChance", 50.0, 0.0, 100.0);
        WORN_DROPS = builder
                .comment("Implants taken off implanted mobs come worn, some of them broken until repaired with",
                        "chrome plating. Parts that never wear (cyberarms, cybereyes and the like) drop intact.")
                .define("wornDrops", true);
        BRUTE_CHANCE = builder
                .comment("Percent chance a naturally spawned Cyberzombie is a brute: bigger, tougher and with more implants.")
                .defineInRange("bruteChance", 5.0, 0.0, 100.0);
        ZOMBIE_CLOTHES = builder
                .comment("Lets zombies spawn wearing mirrorshades, trench coats and biker jackets.")
                .define("zombieClothes", true);
        CYBERZOMBIE_KATANAS = builder
                .comment("Cyberzombies that would carry an iron sword carry a katana instead.")
                .define("katanas", true);
        IMPLANTED_MOBS = builder
                .comment("Lets Cyber Skeletons and EMP Creepers spawn, and the chromed variants below. The first two",
                        "have their weights in the data pack files data/ripperdoc/neoforge/biome_modifier/",
                        "cyber_skeletons.json and emp_creepers.json.")
                .define("implantedMobs", true);
        ELITE_BRUTE_CHANCE = builder
                .comment("Percent chance a piglin brute in a bastion is an Elite Piglin Brute instead.")
                .defineInRange("eliteBruteChance", 25.0, 0.0, 100.0);
        CHROMED_WARDEN_CHANCE = builder
                .comment("Percent chance a warden summoned by a sculk shrieker is a Chromed Warden instead.")
                .defineInRange("chromedWardenChance", 10.0, 0.0, 100.0);
        EXTRA_IMPLANT_DROP_CHANCE = builder
                .comment("Percent chance, for each implant an implanted mob carries besides the one it may drop above,",
                        "that it drops that one too, scavenged. Looting adds 1 per level.")
                .defineInRange("extraImplantDropChance", 3.0, 0.0, 100.0);
        builder.comment("Chromed variants of vanilla mobs. Each one is a percent chance that, when the vanilla mob",
                "spawns (naturally, with the world, in a structure or a raid), a chromed one spawns next to it as",
                "well. The vanilla mob always spawns as usual. Set to 0 to turn a variant off.").push("variants");
        CYBER_HUSK_CHANCE = variant(builder, "cyberHusk", "Cyber Husk, next to a husk.", 6.0);
        CYBER_DROWNED_CHANCE = variant(builder, "cyberDrowned", "Cyber Drowned, next to a drowned.", 6.0);
        CHROMED_WITHER_SKELETON_CHANCE = variant(builder, "chromedWitherSkeleton",
                "Chromed Wither Skeleton, next to a wither skeleton.", 6.0);
        BIOHACKER_WITCH_CHANCE = variant(builder, "biohackerWitch", "Biohacker Witch, next to a witch.", 12.0);
        MANTIS_VINDICATOR_CHANCE = variant(builder, "mantisVindicator",
                "Mantis Vindicator, next to a vindicator in a mansion or a raid.", 12.0);
        NETRUNNER_EVOKER_CHANCE = variant(builder, "netrunnerEvoker",
                "Netrunner Evoker, next to an evoker in a mansion or a raid.", 20.0);
        CHROMED_HOGLIN_CHANCE = variant(builder, "chromedHoglin", "Chromed Hoglin, next to a hoglin.", 6.0);
        SCRAP_PIGLIN_CHANCE = variant(builder, "scrapPiglin", "Scrap Dealer Piglin, next to a piglin.", 5.0);
        CHROMED_ZOMBIFIED_PIGLIN_CHANCE = variant(builder, "chromedZombifiedPiglin",
                "Chromed Zombified Piglin, next to a zombified piglin.", 3.0);
        CHROMED_POLAR_BEAR_CHANCE = variant(builder, "chromedPolarBear", "Chromed Polar Bear, next to a polar bear.", 8.0);
        IRIDIUM_GOLEM_CHANCE = variant(builder, "iridiumGolem",
                "Iridium Golem, next to an iron golem that a village spawns or its villagers call up.", 2.0);
        BUNKER_IRIDIUM_GOLEM_CHANCE = variant(builder, "bunkerIridiumGolem",
                "Iridium Golem standing guard in the laboratory of a newly generated clinic bunker.", 10.0);
        builder.pop();
        builder.pop();

        builder.comment("Going full borg: a cyberpsycho's neural core, a final surgery in the Surgery Chamber and a",
                "cyberpsychosis to live through, after which the body is all machine.").push("fullBorg");
        FULL_BORG = builder
                .comment("Lets players go full borg. Off, the neural core can't be installed.")
                .define("enabled", true);
        FULL_BORG_MAX_HUMANITY = builder
                .comment("Most humanity a player can have left to undergo the final surgery.")
                .defineInRange("maxHumanityForSurgery", 20, -10_000, 10_000);
        FULL_BORG_SURGERY_SECONDS = builder
                .comment("How long the final surgery takes, in seconds.")
                .defineInRange("surgerySeconds", 60, 1, 3600);
        FULL_BORG_SURGERY_ENERGY = builder
                .comment("Energy the final surgery takes from the patient's own body each second, on top of what",
                        "their implants use. Running out kills them.")
                .defineInRange("surgeryEnergyPerSecond", 100, 0, 1_000_000);
        FULL_BORG_BREAK_PERCENT = builder
                .comment("Percent of the patient's implants (not the vital ones) that break when the final surgery fails.")
                .defineInRange("failedSurgeryBreakPercent", 50, 0, 100);
        FULL_BORG_TRIAL_SECONDS = builder
                .comment("Seconds of cyberpsychosis to live through after the final surgery. Time stops while offline.")
                .defineInRange("trialSeconds", 300, 10, 86_400);
        FULL_BORG_TRIAL_SQUAD = builder
                .comment("Containment squad members that can be after the patient at once in the trial's last minute.",
                        "New ones keep coming the whole time to fill the gaps; the limit starts lower and grows each",
                        "minute. 0 sends nobody.")
                .defineInRange("trialSquadSize", 16, 0, 64);
        FULL_BORG_TRIAL_PSYCHOS = builder
                .comment("Lesser cyberpsychos sent during the second half of the trial, on top of the squad.")
                .defineInRange("trialCyberpsychos", 2, 0, 10);
        FULL_BORG_SLOT_CAPACITY = builder
                .comment("Implants each body slot takes once the body is all machine (10 before).")
                .defineInRange("slotCapacity", 15, 10, 30);
        FULL_BORG_POTION_PERCENT = builder
                .comment("Percent of their normal length that potion effects last on a full borg, good and bad.")
                .defineInRange("potionDurationPercent", 25, 0, 100);
        FULL_BORG_SHUTDOWN_SECONDS = builder
                .comment("Seconds a full borg shuts down for when their energy runs out, before restarting on emergency power.")
                .defineInRange("shutdownSeconds", 30, 1, 3600);
        builder.pop();

        builder.comment("Power sources: the internal reactor and the combustion generator.").push("power");
        REACTOR_OUTPUT = builder
                .comment("Most energy the internal reactor can give each second. It only gives what the body uses or",
                        "stores, and only that burns fuel.")
                .defineInRange("reactorOutput", 150, 0, 1_000_000);
        REACTOR_CELL_ENERGY = builder
                .comment("Energy one iridium fuel cell holds. The reactor burns it as the body draws power from it.",
                        "Full borgs don't use fuel.")
                .defineInRange("reactorCellEnergy", 360_000, 1, 100_000_000);
        REACTOR_CELLS_HELD = builder
                .comment("Fuel cells' worth of fuel the internal reactor can hold at once.")
                .defineInRange("reactorCellsHeld", 2, 1, 64);
        GENERATOR_FE_PER_TICK = builder
                .comment("Forge Energy the combustion generator makes each tick while it burns fuel.")
                .defineInRange("generatorFePerTick", 20, 1, 1_000_000);
        builder.pop();

        builder.comment("The Ripperdoc Field Manual, the in-game guide.").push("guide");
        GIVE_FIELD_MANUAL = builder
                .comment("Gives every player a field manual the first time they join a world.")
                .define("giveOnFirstJoin", true);
        builder.pop();

        builder.comment("The wandering ripperdoc, who sells parts and installs small implants for scrap from the Scrapper.").push("ripperdoc");
        RIPPERDOC_VISITS = builder
                .comment("A ripperdoc visits players in the Overworld now and then, like the wandering trader.")
                .define("visits", true);
        RIPPERDOC_VISIT_MINUTES = builder
                .comment("Minutes between chances of a visit. 20 minutes is one Minecraft day.")
                .defineInRange("visitMinutes", 20, 1, 1440);
        RIPPERDOC_VISIT_CHANCE = builder
                .comment("Percent chance of a visit each time. A missed chance makes the next one 25 more likely, up to 75.")
                .defineInRange("visitChance", 25, 0, 100);
        RIPPERDOC_PRICE_MULTIPLIER = builder
                .comment("Multiplies how much scrap the ripperdoc charges to install an implant. 0 makes installs free.")
                .defineInRange("installPriceMultiplier", 1.0, 0.0, 10.0);
        CYBERPSYCHO_AFTER_SALES = builder
                .comment("Every this many trades and installs at a clinic's ripperdoc, a cyberpsycho comes for their chrome. 0 turns it off.")
                .defineInRange("cyberpsychoAfterSales", 8, 0, 1000);
        STREET_INSTALL_MAX_HUMANITY = builder
                .comment("The most humanity an implant may cost for a ripperdoc to put it in on the street. Anything bigger,",
                        "and any cyberarm or cyberleg, needs a Surgery Chamber. 0 stops ripperdocs installing anything.")
                .defineInRange("streetInstallMaxHumanity", 5, 0, 100);
        STREET_INSTALL_EXTRA_HUMANITY = builder
                .comment("Percent more humanity an implant costs when a ripperdoc puts it in instead of a Surgery Chamber.",
                        "Rounded up, and always at least 1 more when above 0.")
                .defineInRange("streetInstallExtraHumanityPercent", 50, 0, 500);
        builder.pop();

        SPEC = builder.build();
    }

    public enum DeathMode { KEEP, DROP, DROP_DAMAGED }

    /** How cyberpsychosis plays out on this server. */
    public enum PsychosisMode { OFF, VISUAL, FULL }

    private RipperdocConfig() {}

    /** The value, or its default while the server config isn't loaded (like on the title screen). */
    public static int get(ModConfigSpec.IntValue value) {
        return SPEC.isLoaded() ? value.getAsInt() : value.getDefault();
    }

    private static ModConfigSpec.DoubleValue variant(ModConfigSpec.Builder builder, String key, String what, double chance) {
        return builder.comment("Percent chance of a " + what).defineInRange(key, chance, 0.0, 100.0);
    }
}
