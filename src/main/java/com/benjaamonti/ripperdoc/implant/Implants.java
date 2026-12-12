package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModItems;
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

    /** Working cyberlegs, from 0 to 2. */
    public static int cyberlegs(Player player) {
        return active(player, ModItems.CYBERLEG_LEFT) + active(player, ModItems.CYBERLEG_RIGHT);
    }

    /** True if the arm on the player's main-hand side is a working cyberarm. */
    public static boolean mainArmIsCyber(Player player) {
        return isActive(player, player.getMainArm() == HumanoidArm.RIGHT ? ModItems.CYBERARM_RIGHT : ModItems.CYBERARM_LEFT);
    }

    public static ImplantState state(Player player) {
        return player.getData(ModAttachments.IMPLANT_STATE);
    }
}
