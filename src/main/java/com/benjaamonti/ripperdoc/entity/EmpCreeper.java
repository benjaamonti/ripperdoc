package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.implant.Emp;
import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import com.benjaamonti.ripperdoc.Ripperdoc;

/**
 * An armored creeper with a pulse generator in its chest. Its blast is an EMP as well: implants in
 * reach shut down for a while and lose half their stored energy. EMP threading halves that.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public class EmpCreeper extends Creeper implements Chromed {
    /** How far the pulse reaches, twice that when the creeper is charged. */
    public static final double PULSE_RADIUS = 7.0;
    public static final double ARMOR = 8.0;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public EmpCreeper(EntityType<? extends Creeper> type, Level level) {
        super(type, level);
    }

    @Override
    public List<ItemStack> implants() {
        return implants;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        equip();
        return data;
    }

    @Override
    public void tick() {
        if (!equipped && !level().isClientSide) equip();
        super.tick();
    }

    public void equip() {
        if (equipped) return;
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.SUBDERMAL_ARMOR, ModItems.EMP_THREADING);
        ChromedMobs.applyBonuses(this, implants, "emp_creeper");
        ChromedMobs.addModifier(this, Attributes.ARMOR, "emp_creeper/plating", ARMOR, AttributeModifier.Operation.ADD_VALUE);
        setHealth(getMaxHealth());
        equipped = true;
    }

    public double pulseRadius() {
        return isPowered() ? PULSE_RADIUS * 2 : PULSE_RADIUS;
    }

    @SubscribeEvent
    public static void onDetonate(ExplosionEvent.Detonate event) {
        if (event.getExplosion().getDirectSourceEntity() instanceof EmpCreeper creeper
                && event.getLevel() instanceof ServerLevel level) {
            // After the blast has done its damage, so the two don't eat each other's.
            var center = creeper.position();
            double radius = creeper.pulseRadius();
            var server = level.getServer();
            server.tell(new TickTask(server.getTickCount(), () -> Emp.pulse(level, center, radius, creeper)));
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        ChromedMobs.dropScavenged(this, implants, source, random);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Equipped", equipped);
        tag.put("Implants", ChromedMobs.save(implants, registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        equipped = tag.getBoolean("Equipped");
        implants = ChromedMobs.load(tag, "Implants", registryAccess());
    }
}
