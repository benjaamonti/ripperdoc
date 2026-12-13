package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.implant.ArmUpgrades;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A zombie that was someone with a lot of chrome. It carries a handful of random implants that
 * give it their stat bonuses, and it may drop one of them, scavenged, when it dies. Brutes are
 * bigger and tougher and carry more.
 */
public class CyberZombie extends Zombie implements com.benjaamonti.ripperdoc.netrun.Chromed {
    private static final EntityDataAccessor<Boolean> BRUTE = SynchedEntityData.defineId(CyberZombie.class, EntityDataSerializers.BOOLEAN);

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public CyberZombie(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BRUTE, false);
    }

    public boolean isBrute() {
        return entityData.get(BRUTE);
    }

    /** Makes this a brute. Only works before its implants are picked. */
    public void makeBrute() {
        if (equipped) return;
        entityData.set(BRUTE, true);
        setBaby(false);
    }

    @Override
    public List<ItemStack> implants() {
        return implants;
    }

    @Override
    public void setBaby(boolean baby) {
        super.setBaby(baby && !isBrute());
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        equip(level.getRandom());
        return data;
    }

    /**
     * A zombie summoned with data, or placed by a structure, never had its spawn finished. It picks
     * its implants on its first tick instead, unless someone already gave it some.
     */
    @Override
    public void tick() {
        if (!equipped && !level().isClientSide) {
            if (implants.isEmpty()) equip(getRandom());
            else equipped = true;
        }
        super.tick();
    }

    /** Picks the implants and applies them. Runs once per zombie. */
    public void equip(RandomSource random) {
        if (equipped) return;
        if (!isBrute() && random.nextFloat() < RipperdocConfig.BRUTE_CHANCE.get() / 100.0) makeBrute();
        implants = ZombieWare.roll(random, ZombieWare.rollCount(random, isBrute()));
        for (int i = 0; i < implants.size(); i++) {
            if (!(implants.get(i).getItem() instanceof ImplantItem implant)) continue;
            List<ImplantItem.AttributeBonus> bonuses = implant.attributes();
            for (int j = 0; j < bonuses.size(); j++) {
                ImplantItem.AttributeBonus bonus = bonuses.get(j);
                addModifier(bonus.attribute(), "cyberzombie/implant/" + i + "/" + j, bonus.amount(), bonus.operation());
            }
        }
        if (isBrute()) {
            addModifier(Attributes.MAX_HEALTH, "cyberzombie/brute_health", 6.0, AttributeModifier.Operation.ADD_VALUE);
            addModifier(Attributes.ATTACK_DAMAGE, "cyberzombie/brute_damage", 1.0, AttributeModifier.Operation.ADD_VALUE);
            addModifier(Attributes.SCALE, "cyberzombie/brute_size", 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        setHealth(getMaxHealth());
        equipped = true;
    }

    private void addModifier(Holder<Attribute> attribute,
                             String name, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null && !instance.hasModifier(Ripperdoc.id(name))) {
            instance.addPermanentModifier(new AttributeModifier(Ripperdoc.id(name), amount, operation));
        }
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        super.populateDefaultEquipmentSlots(random, difficulty);
        if (RipperdocConfig.CYBERZOMBIE_KATANAS.get() && getItemBySlot(EquipmentSlot.MAINHAND).is(Items.IRON_SWORD)) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.KATANA.get()));
            setDropChance(EquipmentSlot.MAINHAND, 0.0f);
        }
    }

    /** Cyberware doesn't survive the change into a drowned. */
    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        ItemStack held = getItemBySlot(EquipmentSlot.MAINHAND);
        if (held.is(ModItems.KATANA.get())) {
            // A well-used katana, like the original.
            ItemStack katana = held.copy();
            int max = katana.getMaxDamage();
            int worst = Math.max(max - 25, 1);
            int damage = Math.min(worst, Math.max(1, max - random.nextInt(random.nextInt(worst) + 1)));
            katana.setDamageValue(damage);
            spawnAtLocation(katana);
        }

        int looting = 0;
        if (source.getEntity() instanceof LivingEntity killer) {
            looting = EnchantmentHelper.getEnchantmentLevel(
                    level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.LOOTING), killer);
        }
        double chance = Math.min(100.0, RipperdocConfig.CYBERZOMBIE_DROP_CHANCE.get() + looting * 5.0
                + ArmUpgrades.salvageBonus(source.getEntity()));
        List<ItemStack> droppable = implants.stream()
                .filter(stack -> stack.getItem() instanceof ImplantItem implant && !implant.isNatural())
                .toList();
        if (!droppable.isEmpty() && random.nextDouble() * 100.0 < chance) {
            ItemStack drop = droppable.get(random.nextInt(droppable.size())).copyWithCount(1);
            spawnAtLocation(ImplantItem.scavenged(drop));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Brute", isBrute());
        tag.putBoolean("Equipped", equipped);
        ListTag list = new ListTag();
        for (ItemStack stack : implants) {
            if (!stack.isEmpty()) list.add(stack.save(registryAccess()));
        }
        tag.put("Implants", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(BRUTE, tag.getBoolean("Brute"));
        equipped = tag.getBoolean("Equipped");
        implants = new ArrayList<>();
        ListTag list = tag.getList("Implants", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack.parse(registryAccess(), list.getCompound(i)).ifPresent(implants::add);
        }
    }
}
