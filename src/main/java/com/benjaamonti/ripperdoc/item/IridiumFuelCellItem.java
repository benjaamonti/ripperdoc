package com.benjaamonti.ripperdoc.item;

import com.benjaamonti.ripperdoc.implant.PowerSources;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer server)) return InteractionResultHolder.success(stack);
        PowerSources.Refuel result = PowerSources.refuel(server);
        String key = switch (result) {
            case DONE -> "ripperdoc.reactor.refueled";
            case NO_REACTOR -> "ripperdoc.reactor.none";
            case NOT_NEEDED -> "ripperdoc.reactor.borg";
            case FULL -> "ripperdoc.reactor.full";
        };
        if (result != PowerSources.Refuel.DONE) {
            player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        String fuel = PowerSources.shortEnergy(PowerSources.fuel(PowerSources.installedReactor(player)));
        player.displayClientMessage(Component.translatable(key, fuel).withStyle(ChatFormatting.GREEN), true);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.4f);
        stack.consume(1, player);
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.ripperdoc.iridium_fuel_cell.desc", PowerSources.shortEnergy(PowerSources.cellEnergy()))
                .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
