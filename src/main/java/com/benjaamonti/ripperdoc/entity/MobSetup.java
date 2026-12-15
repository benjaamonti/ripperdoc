package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class MobSetup {
    private MobSetup() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.CYBERZOMBIE.get(), Zombie.createAttributes().build());
        event.put(ModEntities.CYBER_SKELETON.get(), AbstractSkeleton.createAttributes().build());
        event.put(ModEntities.EMP_CREEPER.get(), Creeper.createAttributes().build());
        event.put(ModEntities.ELITE_PIGLIN_BRUTE.get(), PiglinBrute.createAttributes().build());
        event.put(ModEntities.CHROMED_WARDEN.get(), Warden.createAttributes().build());
        event.put(ModEntities.CYBER_HUSK.get(), Zombie.createAttributes().build());
        event.put(ModEntities.CYBER_DROWNED.get(), Drowned.createAttributes().build());
        event.put(ModEntities.CHROMED_WITHER_SKELETON.get(), AbstractSkeleton.createAttributes().build());
        event.put(ModEntities.BIOHACKER_WITCH.get(), net.minecraft.world.entity.monster.Witch.createAttributes().build());
        event.put(ModEntities.MANTIS_VINDICATOR.get(), net.minecraft.world.entity.monster.Vindicator.createAttributes().build());
        event.put(ModEntities.NETRUNNER_EVOKER.get(), Evoker.createAttributes().build());
        event.put(ModEntities.DRONE_VEX.get(), net.minecraft.world.entity.monster.Vex.createAttributes().build());
        event.put(ModEntities.CHROMED_HOGLIN.get(), net.minecraft.world.entity.monster.hoglin.Hoglin.createAttributes().build());
        event.put(ModEntities.CHROMED_ZOGLIN.get(), net.minecraft.world.entity.monster.Zoglin.createAttributes().build());
        event.put(ModEntities.SCRAP_PIGLIN.get(), net.minecraft.world.entity.monster.piglin.Piglin.createAttributes().build());
        event.put(ModEntities.CHROMED_ZOMBIFIED_PIGLIN.get(), net.minecraft.world.entity.monster.ZombifiedPiglin.createAttributes().build());
        event.put(ModEntities.CHROMED_POLAR_BEAR.get(), PolarBear.createAttributes().build());
        event.put(ModEntities.IRIDIUM_GOLEM.get(), IronGolem.createAttributes().build());
        event.put(ModEntities.CYBERPSYCHO.get(), Cyberpsycho.createAttributes().build());
        event.put(ModEntities.RIPPERDOC.get(), com.benjaamonti.ripperdoc.npc.RipperdocNpc.createAttributes().build());
    }

    @SubscribeEvent
    public static void spawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntities.CYBERZOMBIE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> RipperdocConfig.CYBERZOMBIES.get()
                        && Monster.checkMonsterSpawnRules(type, level, reason, pos, random),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.CYBER_SKELETON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> RipperdocConfig.IMPLANTED_MOBS.get()
                        && Monster.checkMonsterSpawnRules(type, level, reason, pos, random),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.EMP_CREEPER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> RipperdocConfig.IMPLANTED_MOBS.get()
                        && Monster.checkMonsterSpawnRules(type, level, reason, pos, random),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
