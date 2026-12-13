package com.benjaamonti.ripperdoc.item;

import com.benjaamonti.ripperdoc.registry.ModEffects;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** An injection that holds off cyberware rejection for 20 minutes. */
public class NeuropozyneItem extends Item {
    public static final int DURATION_TICKS = 24_000;

    public NeuropozyneItem(Properties properties) {
        super(properties);
    }

    @Override
    //? if >=26.3 {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
    *///?} else {
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    //?}
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            player.addEffect(new MobEffectInstance(ModEffects.NEUROPOZYNE, DURATION_TICKS, 0, false, false, true));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.6f, 1.6f);
        }
        stack.consume(1, player);
        //? if >=26.3 {
        /*return InteractionResult.SUCCESS;
        *///?} else {
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        //?}
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.ripperdoc.neuropozyne.desc").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
