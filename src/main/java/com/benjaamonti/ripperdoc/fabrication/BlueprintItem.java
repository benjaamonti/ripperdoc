package com.benjaamonti.ripperdoc.fabrication;

import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Says which implant the Engineering Table can build. Blank when it says nothing. */
public class BlueprintItem extends Item {
    public BlueprintItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Item implant) {
        ItemStack stack = new ItemStack(ModItems.BLUEPRINT.get());
        stack.set(ModDataComponents.BLUEPRINT_OF.get(), implant);
        return stack;
    }

    @Nullable
    public static Item target(ItemStack stack) {
        return stack.get(ModDataComponents.BLUEPRINT_OF.get());
    }

    @Override
    public Component getName(ItemStack stack) {
        Item target = target(stack);
        return target == null
                ? Component.translatable("item.ripperdoc.blueprint.blank")
                : Component.translatable("item.ripperdoc.blueprint.of", Component.translatable(target.getDescriptionId()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Item target = target(stack);
        if (target == null) return;
        tooltip.add(Component.translatable("item.ripperdoc.blueprint.needs").withStyle(ChatFormatting.GRAY));
        for (ItemStack part : Components.of(context.level(), target)) {
            tooltip.add(Component.literal(" " + part.getCount() + " x ").append(part.getHoverName()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
