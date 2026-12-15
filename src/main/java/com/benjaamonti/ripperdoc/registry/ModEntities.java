package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.entity.ChromedWarden;
import com.benjaamonti.ripperdoc.entity.CyberSkeleton;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
import com.benjaamonti.ripperdoc.entity.EliteBrute;
import com.benjaamonti.ripperdoc.entity.EmpCreeper;
import com.benjaamonti.ripperdoc.grapple.MonowireHook;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Ripperdoc.MOD_ID);

    public static final Supplier<EntityType<CyberZombie>> CYBERZOMBIE = ENTITIES.register("cyberzombie",
            () -> EntityType.Builder.<CyberZombie>of(CyberZombie::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.74f)
                    .passengerAttachments(2.0125f)
                    .ridingOffset(-0.7f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":cyberzombie"));

    public static final Supplier<EntityType<CyberSkeleton>> CYBER_SKELETON = ENTITIES.register("cyber_skeleton",
            () -> EntityType.Builder.<CyberSkeleton>of(CyberSkeleton::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.99f)
                    .eyeHeight(1.74f)
                    .ridingOffset(-0.7f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":cyber_skeleton"));

    public static final Supplier<EntityType<EmpCreeper>> EMP_CREEPER = ENTITIES.register("emp_creeper",
            () -> EntityType.Builder.<EmpCreeper>of(EmpCreeper::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.7f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":emp_creeper"));

    public static final Supplier<EntityType<EliteBrute>> ELITE_PIGLIN_BRUTE = ENTITIES.register("elite_piglin_brute",
            () -> EntityType.Builder.<EliteBrute>of(EliteBrute::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.79f)
                    .passengerAttachments(2.0125f)
                    .ridingOffset(-0.7f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":elite_piglin_brute"));

    public static final Supplier<EntityType<ChromedWarden>> CHROMED_WARDEN = ENTITIES.register("chromed_warden",
            () -> EntityType.Builder.<ChromedWarden>of(ChromedWarden::new, MobCategory.MONSTER)
                    .sized(0.9f, 2.9f)
                    .passengerAttachments(3.15f)
                    .attach(net.minecraft.world.entity.EntityAttachment.WARDEN_CHEST, 0.0f, 1.6f, 0.0f)
                    .clientTrackingRange(16)
                    .fireImmune()
                    .build(Ripperdoc.MOD_ID + ":chromed_warden"));

    public static final Supplier<EntityType<MonowireHook>> MONOWIRE_HOOK = ENTITIES.register("monowire_hook",
            () -> EntityType.Builder.<MonowireHook>of(MonowireHook::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .build(Ripperdoc.MOD_ID + ":monowire_hook"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.cannon.Missile>> MISSILE = ENTITIES.register("missile",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.cannon.Missile>of(com.benjaamonti.ripperdoc.cannon.Missile::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build(Ripperdoc.MOD_ID + ":missile"));

    /** The wandering street doctor. */
    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.Cyberpsycho>> CYBERPSYCHO = ENTITIES.register("cyberpsycho",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.Cyberpsycho>of(com.benjaamonti.ripperdoc.entity.Cyberpsycho::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.62f)
                    .clientTrackingRange(10)
                    .build(Ripperdoc.MOD_ID + ":cyberpsycho"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.npc.RipperdocNpc>> RIPPERDOC = ENTITIES.register("ripperdoc",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.npc.RipperdocNpc>of(com.benjaamonti.ripperdoc.npc.RipperdocNpc::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.62f)
                    .clientTrackingRange(10)
                    .build(Ripperdoc.MOD_ID + ":ripperdoc"));

    // ---- Chromed variants of vanilla mobs, which spawn beside the ordinary ones ----

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.CyberHusk>> CYBER_HUSK = ENTITIES.register("cyber_husk",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.CyberHusk>of(com.benjaamonti.ripperdoc.entity.CyberHusk::new, MobCategory.MONSTER)
                    .fireImmune()
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.74f)
                    .passengerAttachments(2.075f)
                    .ridingOffset(-0.7f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":cyber_husk"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.CyberDrowned>> CYBER_DROWNED = ENTITIES.register("cyber_drowned",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.CyberDrowned>of(com.benjaamonti.ripperdoc.entity.CyberDrowned::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.74f)
                    .passengerAttachments(2.0125f)
                    .ridingOffset(-0.7f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":cyber_drowned"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.ChromedWitherSkeleton>> CHROMED_WITHER_SKELETON = ENTITIES.register("chromed_wither_skeleton",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.ChromedWitherSkeleton>of(com.benjaamonti.ripperdoc.entity.ChromedWitherSkeleton::new, MobCategory.MONSTER)
                    .fireImmune()
                    //? if >=26.3 {
                    /*.immuneTo(net.minecraft.tags.BlockTags.WITHER_SKELETON_IMMUNE_TO)
                    *///?} else {
                    .immuneTo(net.minecraft.world.level.block.Blocks.WITHER_ROSE)
                    //?}
                    .sized(0.7f, 2.4f)
                    .eyeHeight(2.1f)
                    .ridingOffset(-0.875f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":chromed_wither_skeleton"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.BiohackerWitch>> BIOHACKER_WITCH = ENTITIES.register("biohacker_witch",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.BiohackerWitch>of(com.benjaamonti.ripperdoc.entity.BiohackerWitch::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.62f)
                    .passengerAttachments(2.2625f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":biohacker_witch"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.MantisVindicator>> MANTIS_VINDICATOR = ENTITIES.register("mantis_vindicator",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.MantisVindicator>of(com.benjaamonti.ripperdoc.entity.MantisVindicator::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .passengerAttachments(2.0f)
                    .ridingOffset(-0.6f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":mantis_vindicator"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.NetrunnerEvoker>> NETRUNNER_EVOKER = ENTITIES.register("netrunner_evoker",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.NetrunnerEvoker>of(com.benjaamonti.ripperdoc.entity.NetrunnerEvoker::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .passengerAttachments(2.0f)
                    .ridingOffset(-0.6f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":netrunner_evoker"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.DroneVex>> DRONE_VEX = ENTITIES.register("drone_vex",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.DroneVex>of(com.benjaamonti.ripperdoc.entity.DroneVex::new, MobCategory.MONSTER)
                    .fireImmune()
                    .sized(0.4f, 0.8f)
                    .eyeHeight(0.51875f)
                    .passengerAttachments(0.7375f)
                    .ridingOffset(0.04f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":drone_vex"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.ChromedHoglin>> CHROMED_HOGLIN = ENTITIES.register("chromed_hoglin",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.ChromedHoglin>of(com.benjaamonti.ripperdoc.entity.ChromedHoglin::new, MobCategory.MONSTER)
                    .sized(1.3964844f, 1.4f)
                    .passengerAttachments(1.49375f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":chromed_hoglin"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.ChromedZoglin>> CHROMED_ZOGLIN = ENTITIES.register("chromed_zoglin",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.ChromedZoglin>of(com.benjaamonti.ripperdoc.entity.ChromedZoglin::new, MobCategory.MONSTER)
                    .fireImmune()
                    .sized(1.3964844f, 1.4f)
                    .passengerAttachments(1.49375f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":chromed_zoglin"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.ScrapPiglin>> SCRAP_PIGLIN = ENTITIES.register("scrap_piglin",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.ScrapPiglin>of(com.benjaamonti.ripperdoc.entity.ScrapPiglin::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.79f)
                    .passengerAttachments(2.0125f)
                    .ridingOffset(-0.7f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":scrap_piglin"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.ChromedZombifiedPiglin>> CHROMED_ZOMBIFIED_PIGLIN = ENTITIES.register("chromed_zombified_piglin",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.ChromedZombifiedPiglin>of(com.benjaamonti.ripperdoc.entity.ChromedZombifiedPiglin::new, MobCategory.MONSTER)
                    .fireImmune()
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.79f)
                    .passengerAttachments(2.0f)
                    .ridingOffset(-0.7f)
                    .clientTrackingRange(8)
                    .build(Ripperdoc.MOD_ID + ":chromed_zombified_piglin"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.ChromedPolarBear>> CHROMED_POLAR_BEAR = ENTITIES.register("chromed_polar_bear",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.ChromedPolarBear>of(com.benjaamonti.ripperdoc.entity.ChromedPolarBear::new, MobCategory.CREATURE)
                    //? if >=26.3 {
                    /*.immuneTo(net.minecraft.tags.BlockTags.POLAR_BEAR_IMMUNE_TO)
                    *///?} else {
                    .immuneTo(net.minecraft.world.level.block.Blocks.POWDER_SNOW)
                    //?}
                    .sized(1.4f, 1.4f)
                    .clientTrackingRange(10)
                    .build(Ripperdoc.MOD_ID + ":chromed_polar_bear"));

    public static final Supplier<EntityType<com.benjaamonti.ripperdoc.entity.IridiumGolem>> IRIDIUM_GOLEM = ENTITIES.register("iridium_golem",
            () -> EntityType.Builder.<com.benjaamonti.ripperdoc.entity.IridiumGolem>of(com.benjaamonti.ripperdoc.entity.IridiumGolem::new, MobCategory.MISC)
                    .sized(1.4f, 2.7f)
                    .clientTrackingRange(10)
                    .build(Ripperdoc.MOD_ID + ":iridium_golem"));

    private ModEntities() {}
}
