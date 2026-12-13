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

    private ModEntities() {}
}
