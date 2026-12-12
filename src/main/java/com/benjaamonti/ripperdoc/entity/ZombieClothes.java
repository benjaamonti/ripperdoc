package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.core.component.DataComponents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Now and then a zombie spawns wearing mirrorshades, a trench coat or a biker jacket. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class ZombieClothes {
    private static final float SHADES_CHANCE = 0.04f;
    private static final float TRENCH_COAT_CHANCE = 0.04f;
    private static final float JACKET_CHANCE = 0.04f;
    private static final String DRESSED = Ripperdoc.MOD_ID + ":dressed";

    private ZombieClothes() {}

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof Zombie zombie) || zombie instanceof ZombifiedPiglin) return;
        if (zombie.getPersistentData().getBoolean(DRESSED)) return;
        zombie.getPersistentData().putBoolean(DRESSED, true);
        if (RipperdocConfig.ZOMBIE_CLOTHES.get()) dress(zombie, zombie.getRandom());
    }

    public static void dress(Zombie zombie, RandomSource random) {
        if (zombie.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && random.nextFloat() < SHADES_CHANCE) {
            zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(random.nextBoolean() ? ModItems.MIRRORSHADES.get() : ModItems.MIRRORSHADES_ROUND.get()));
            zombie.setDropChance(EquipmentSlot.HEAD, 0.5f);
        }
        if (!zombie.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) return;
        float roll = random.nextFloat();
        if (roll < TRENCH_COAT_CHANCE) {
            ItemStack coat = new ItemStack(ModItems.TRENCH_COAT.get());
            int color = random.nextInt(3);
            if (color == 0) coat.set(DataComponents.DYED_COLOR, new DyedItemColor(0x664028, true));
            else if (color == 1) coat.set(DataComponents.DYED_COLOR, new DyedItemColor(0xEAEAEA, true));
            zombie.setItemSlot(EquipmentSlot.CHEST, coat);
            zombie.setDropChance(EquipmentSlot.CHEST, 0.5f);
        } else if (roll < TRENCH_COAT_CHANCE + JACKET_CHANCE) {
            zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.BIKER_JACKET.get()));
            zombie.setDropChance(EquipmentSlot.CHEST, 0.5f);
        }
    }
}
