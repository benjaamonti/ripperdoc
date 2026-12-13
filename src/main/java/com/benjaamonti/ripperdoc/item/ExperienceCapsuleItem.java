package com.benjaamonti.ripperdoc.item;

import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
//? if >=26.3 {
/*import net.minecraft.world.InteractionResult;
*///?} else {
import net.minecraft.world.InteractionResultHolder;
//?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Holds the experience a cortical stack saved. Use it to get the experience back. */
public class ExperienceCapsuleItem extends Item {
    public ExperienceCapsuleItem(Properties properties) {
        super(properties);
    }

    public static ItemStack withExperience(ItemStack stack, int points) {
        stack.set(ModDataComponents.STORED_XP.get(), Math.max(0, points));
        return stack;
    }

    public static int storedExperience(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.STORED_XP.get(), 0);
    }

    @Override
    //? if >=26.3 {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
    *///?} else {
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    //?}
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            player.giveExperiencePoints(storedExperience(stack));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.0f);
        }
        stack.consume(1, player);
        //? if >=26.3 {
        /*return InteractionResult.SUCCESS;
        *///?} else {
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        //?}
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.ripperdoc.experience_capsule.stored", storedExperience(stack)).withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("item.ripperdoc.experience_capsule.desc").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
