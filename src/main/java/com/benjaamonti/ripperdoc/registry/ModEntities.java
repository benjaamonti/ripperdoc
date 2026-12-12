package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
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

    public static final Supplier<EntityType<MonowireHook>> MONOWIRE_HOOK = ENTITIES.register("monowire_hook",
            () -> EntityType.Builder.<MonowireHook>of(MonowireHook::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .build(Ripperdoc.MOD_ID + ":monowire_hook"));

    private ModEntities() {}
}
