package com.benjaamonti.ripperdoc.item;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

/** An iron-grade sword with a chrome edge. It's repaired with Chrome Plating. */
public class KatanaItem extends SwordItem {
    public KatanaItem(Properties properties) {
        super(Tiers.IRON, properties.attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4f)));
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(BuiltInRegistries.ITEM.get(Ripperdoc.id("chrome_plating")));
    }
}
