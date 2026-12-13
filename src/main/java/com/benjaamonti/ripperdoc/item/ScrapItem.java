package com.benjaamonti.ripperdoc.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * What the Scrapper leaves of an implant. It's good for nothing but trading: ripperdocs take it as
 * payment, since they can still get something out of it.
 */
public class ScrapItem extends Item {
    public ScrapItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.ripperdoc.scrap.desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
