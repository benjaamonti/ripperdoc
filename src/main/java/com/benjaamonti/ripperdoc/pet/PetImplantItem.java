package com.benjaamonti.ripperdoc.pet;

import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** An implant for a pet. Used on a tamed pet of yours, it goes in at once. */
public class PetImplantItem extends Item {
    private final PetImplant implant;

    public PetImplantItem(PetImplant implant, Properties properties) {
        super(properties);
        this.implant = implant;
    }

    public PetImplant implant() {
        return implant;
    }

    /** The item for an implant. */
    public static Item byImplant(PetImplant implant) {
        return switch (implant) {
            case ARMOR_PLATING -> ModItems.PET_ARMOR_PLATING.get();
            case TITANIUM_JAW -> ModItems.PET_TITANIUM_JAW.get();
            case LEG_SERVOS -> ModItems.PET_LEG_SERVOS.get();
            case NANITE_REGENERATOR -> ModItems.PET_NANITE_REGENERATOR.get();
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("ripperdoc.pet.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
