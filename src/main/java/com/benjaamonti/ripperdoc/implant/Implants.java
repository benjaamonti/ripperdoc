package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import javax.annotation.Nullable;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import java.util.function.Supplier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** Small helpers shared by the implant effects. All of them work on both sides. */
public final class Implants {
    private Implants() {}

    /** Number of powered, switched-on copies of the implant. */
    public static int active(Player player, Supplier<? extends Item> item) {
        CyberwareData data = CyberwareManager.data(player);
        return data.isInitialized() ? data.countActive(item.get()) : 0;
    }

    public static boolean isActive(Player player, Supplier<? extends Item> item) {
        return active(player, item) > 0;
    }

    /** True if the implant is installed, powered or not. */
    public static boolean isInstalled(Player player, Supplier<? extends Item> item) {
        CyberwareData data = CyberwareManager.data(player);
        return data.isInitialized() && data.countInstalled(item.get()) > 0;
    }

    /** Working cyberlegs of any build, from 0 to 2. */
    public static int cyberlegs(Player player) {
        return (cyberlimb(player, Essential.LEFT_LEG, true) != null ? 1 : 0)
                + (cyberlimb(player, Essential.RIGHT_LEG, true) != null ? 1 : 0);
    }

    /** True if the arm on the player's main-hand side is a working cyberarm. */
    public static boolean mainArmIsCyber(Player player) {
        return cyberlimb(player, player.getMainArm() == HumanoidArm.RIGHT ? Essential.RIGHT_ARM : Essential.LEFT_ARM, true) != null;
    }

    /**
     * The cyberarm or cyberleg (of any build) installed in place of a limb, or null if the limb is
     * flesh or missing. With {@code working}, only a powered one counts.
     */
    @Nullable
    public static ImplantItem cyberlimb(Player player, Essential limb, boolean working) {
        CyberwareData data = CyberwareManager.data(player);
        if (!data.isInitialized()) return null;
        for (CyberwareData.Entry entry : data.entries()) {
            if (entry.stack().getItem() instanceof ImplantItem implant && implant.essential() == limb
                    && !implant.isNatural() && (!working || data.isActive(entry.stack()))) {
                return implant;
            }
        }
        return null;
    }

    public static ImplantState state(Player player) {
        return player.getData(ModAttachments.IMPLANT_STATE);
    }
}
