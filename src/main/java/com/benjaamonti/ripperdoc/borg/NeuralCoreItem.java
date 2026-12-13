package com.benjaamonti.ripperdoc.borg;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A cyberpsycho's neural core. Staged alone in a Surgery Chamber, it starts the final surgery that turns
 * the patient into a full borg.
 */
public class NeuralCoreItem extends Item {
    public NeuralCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.ripperdoc.neural_core.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.ripperdoc.neural_core.how").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
