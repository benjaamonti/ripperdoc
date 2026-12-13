package com.benjaamonti.ripperdoc.netrun;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/** A mob that carries implants, so a cyberdeck can hack it. */
public interface Chromed {
    /** The implants the mob carries. */
    List<ItemStack> implants();
}
