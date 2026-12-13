package com.benjaamonti.ripperdoc.item;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.Humanity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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

/** A recorded memory of being human. Using one raises maximum humanity for good, up to the server's cap. */
public class MemoryEngramItem extends Item {
    public MemoryEngramItem(Properties properties) {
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
        /*if (level.isClientSide()) return InteractionResult.SUCCESS;
        *///?} else {
        if (level.isClientSide()) return InteractionResultHolder.success(stack);
        //?}
        int added = absorb((ServerPlayer) player);
        if (added <= 0) {
            player.displayClientMessage(Component.translatable("ripperdoc.engram.full").withStyle(ChatFormatting.GRAY), true);
            //? if >=26.3 {
            /*return InteractionResult.FAIL;
            *///?} else {
            return InteractionResultHolder.fail(stack);
            //?}
        }
        player.displayClientMessage(Component.translatable("ripperdoc.engram.used", added,
                CyberwareManager.data(player).maxHumanity()).withStyle(ChatFormatting.AQUA), true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.PLAYERS, 1.0f, 1.2f);
        ((ServerLevel) level).sendParticles(ParticleTypes.END_ROD, player.getX(), player.getEyeY(), player.getZ(),
                16, 0.4, 0.4, 0.4, 0.02);
        stack.consume(1, player);
        //? if >=26.3 {
        /*return InteractionResult.CONSUME;
        *///?} else {
        return InteractionResultHolder.consume(stack);
        //?}
    }

    /**
     * Adds one engram's humanity to the player's maximum.
     *
     * @return how much was added, 0 if they are already at the cap
     */
    public static int absorb(ServerPlayer player) {
        CyberwareData data = CyberwareManager.data(player);
        int room = Humanity.engramRoom(RipperdocConfig.MAX_HUMANITY.getAsInt(), RipperdocConfig.HUMANITY_CAP.getAsInt(),
                data.bonusHumanity());
        int added = Math.min(room, RipperdocConfig.ENGRAM_HUMANITY.getAsInt());
        if (added <= 0) return 0;
        // The bonus counts from the base, so a lowered base or cap never takes away more than it should.
        int base = RipperdocConfig.MAX_HUMANITY.getAsInt();
        int current = Humanity.max(base, RipperdocConfig.HUMANITY_CAP.getAsInt(), data.bonusHumanity());
        data.setBonusHumanity(current - base + added);
        CyberwareManager.refresh(player);
        return added;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.ripperdoc.memory_engram.desc").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
