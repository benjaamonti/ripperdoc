package com.benjaamonti.ripperdoc.item;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
//? if >=26.3 {
/*import net.minecraft.world.InteractionResult;
*///?} else {
import net.minecraft.world.InteractionResultHolder;
//?}
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The Ripperdoc Field Manual: using it opens the in-game guide. */
public class FieldManualItem extends Item {
    /** Marks, in the data that survives death, that a player already got their manual. */
    static final String RECEIVED_TAG = "ripperdoc:received_field_manual";

    public FieldManualItem(Properties properties) {
        super(properties);
    }

    @Override
    //? if >=26.3 {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
    *///?} else {
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    //?}
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) ClientHooks.open();
        //? if >=26.3 {
        /*return InteractionResult.SUCCESS;
        *///?} else {
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        //?}
    }

    /**
     * Gives a player the manual the first time they join, if the server allows it.
     *
     * @return whether a manual was given
     */
    public static boolean giveOnFirstJoin(ServerPlayer player) {
        //? if >=26.3 {
        /*CompoundTag persisted = player.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        *///?} else {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        //?}
        if (persisted.getBoolean(RECEIVED_TAG)) return false;
        persisted.putBoolean(RECEIVED_TAG, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        if (!RipperdocConfig.GIVE_FIELD_MANUAL.getAsBoolean()) return false;
        ItemStack manual = new ItemStack(ModItems.FIELD_MANUAL.get());
        // Into the backpack rather than the hotbar, so a new player's hands stay free.
        Inventory inventory = player.getInventory();
        int slot = -1;
        for (int i = Inventory.getSelectionSize(); i < inventory.items.size() && slot < 0; i++) {
            if (inventory.items.get(i).isEmpty()) slot = i;
        }
        if (slot >= 0) inventory.setItem(slot, manual);
        else if (!inventory.add(manual)) player.drop(manual, false);
        player.sendSystemMessage(Component.translatable("ripperdoc.guide.received").withStyle(ChatFormatting.AQUA));
        return true;
    }

    /** Client-only work, kept out of reach of dedicated servers. */
    private static final class ClientHooks {
        static void open() {
            com.benjaamonti.ripperdoc.client.GuideScreen.open();
        }
    }
}
