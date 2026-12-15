package com.benjaamonti.ripperdoc.item;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
//? if >=26.3 {
/*import net.minecraft.world.InteractionResult;
*///?} else {
import net.minecraft.world.InteractionResultHolder;
//?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A cheap redstone cell that empties straight into the battery, the snack of the energy world:
 * quick to make and quick to use. It isn't spent when the battery is full or there's none.
 */
public class ChargeCapsuleItem extends Item {
    public ChargeCapsuleItem(Properties properties) {
        super(properties);
    }

    /** What using one capsule does. Returns the energy that went in; the capsule is spent only if some did. */
    public static int use(ServerPlayer player, ItemStack stack) {
        int added = CyberwareManager.charge(player, RipperdocConfig.CHARGE_CAPSULE_ENERGY.getAsInt());
        if (added <= 0) {
            String key = CyberwareManager.data(player).energyCapacity() <= 0 ? "no_battery" : "full";
            player.displayClientMessage(Component.translatable("ripperdoc.charge_capsule." + key).withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        stack.consume(1, player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT,
                SoundSource.PLAYERS, 0.5f, 1.8f);
        return added;
    }

    @Override
    //? if >=26.3 {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
    *///?} else {
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    //?}
        ItemStack stack = player.getItemInHand(hand);
        boolean used = !(player instanceof ServerPlayer server) || use(server, stack) > 0;
        //? if >=26.3 {
        /*return used ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        *///?} else {
        return used ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide()) : InteractionResultHolder.fail(stack);
        //?}
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.ripperdoc.charge_capsule.energy", RipperdocConfig.get(RipperdocConfig.CHARGE_CAPSULE_ENERGY))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.ripperdoc.charge_capsule.desc").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
