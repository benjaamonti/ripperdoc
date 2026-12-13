package com.benjaamonti.ripperdoc.machine;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The item of a Radio Kit or Radio Beacon, which says what it does in its tooltip. */
public class RadioItem extends BlockItem {
    public RadioItem(RadioBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        boolean large = ((RadioBlock) getBlock()).tier() == RadioBeacons.Tier.LARGE_RADIO;
        tooltip.add(Component.translatable(large ? "ripperdoc.radio.large.desc" : "ripperdoc.radio.kit.desc")
                .withStyle(ChatFormatting.GRAY));
    }
}
