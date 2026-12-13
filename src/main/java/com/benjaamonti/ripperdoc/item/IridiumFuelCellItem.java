package com.benjaamonti.ripperdoc.item;

import com.benjaamonti.ripperdoc.implant.PowerSources;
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

/** Fuel for the internal reactor. Used from the hand, it slots straight into the reactor. */
public class IridiumFuelCellItem extends Item {
    public IridiumFuelCellItem(Properties properties) {
        super(properties);
    }

    @Override
    //? if >=26.3 {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
    *///?} else {
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    //?}
        ItemStack stack = player.getItemInHand(hand);
        //? if >=26.3 {
        /*if (level.isClientSide() || !(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        *///?} else {
        if (level.isClientSide() || !(player instanceof ServerPlayer server)) return InteractionResultHolder.success(stack);
        //?}
        PowerSources.Refuel result = PowerSources.refuel(server);
        String key = switch (result) {
            case DONE -> "ripperdoc.reactor.refueled";
            case NO_REACTOR -> "ripperdoc.reactor.none";
            case NOT_NEEDED -> "ripperdoc.reactor.borg";
            case FULL -> "ripperdoc.reactor.full";
        };
        if (result != PowerSources.Refuel.DONE) {
            player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GRAY), true);
            //? if >=26.3 {
            /*return InteractionResult.FAIL;
            *///?} else {
            return InteractionResultHolder.fail(stack);
            //?}
        }
        String fuel = PowerSources.shortEnergy(PowerSources.fuel(PowerSources.installedReactor(player)));
        player.displayClientMessage(Component.translatable(key, fuel).withStyle(ChatFormatting.GREEN), true);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.4f);
        //? if >=26.3 {
        /*// The cooldown group comes from the stack, so it goes on before the last cell is used up.
        player.getCooldowns().addCooldown(stack, 10);
        stack.consume(1, player);
        return InteractionResult.CONSUME;
        *///?} else {
        stack.consume(1, player);
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.consume(stack);
        //?}
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.ripperdoc.iridium_fuel_cell.desc", PowerSources.shortEnergy(PowerSources.cellEnergy()))
                .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
