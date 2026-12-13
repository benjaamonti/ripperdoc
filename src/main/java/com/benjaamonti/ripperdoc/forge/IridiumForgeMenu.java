package com.benjaamonti.ripperdoc.forge;

import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModMenus;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The iridium forge: an implant on the left, an iridium ingot in the middle, the reforged part on the right. */
public class IridiumForgeMenu extends ItemCombinerMenu {
    public static final int IMPLANT_SLOT = 0;
    public static final int MATERIAL_SLOT = 1;
    public static final int RESULT_SLOT = 2;

    public IridiumForgeMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public IridiumForgeMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        //? if >=26.3 {
        /*super(ModMenus.IRIDIUM_FORGE.get(), id, inventory, access, slots());
        *///?} else {
        super(ModMenus.IRIDIUM_FORGE.get(), id, inventory, access);
        //?}
    }

    //? if <26.3 {
    @Override
    protected ItemCombinerMenuSlotDefinition createInputSlotDefinitions() {
        return slots();
    }
    //?}

    private static ItemCombinerMenuSlotDefinition slots() {
        return ItemCombinerMenuSlotDefinition.create()
                .withSlot(IMPLANT_SLOT, 27, 47, IridiumForge::accepts)
                .withSlot(MATERIAL_SLOT, 76, 47, IridiumForge::isMaterial)
                .withResultSlot(RESULT_SLOT, 134, 47)
                .build();
    }

    @Override
    protected boolean isValidBlock(BlockState state) {
        return state.is(ModBlocks.IRIDIUM_FORGE.get());
    }

    @Override
    protected boolean mayPickup(Player player, boolean hasStack) {
        return hasStack && !IridiumForge.result(inputSlots.getItem(IMPLANT_SLOT), inputSlots.getItem(MATERIAL_SLOT)).isEmpty();
    }

    @Override
    protected void onTake(Player player, ItemStack stack) {
        //? if >=26.3 {
        /*stack.onCraftedBy(player, stack.getCount());
        *///?} else {
        stack.onCraftedBy(player.level(), player, stack.getCount());
        //?}
        shrink(IMPLANT_SLOT);
        shrink(MATERIAL_SLOT);
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0f, 0.7f));
    }

    private void shrink(int slot) {
        ItemStack stack = inputSlots.getItem(slot);
        if (!stack.isEmpty()) {
            stack.shrink(1);
            inputSlots.setItem(slot, stack);
        }
    }

    @Override
    public void createResult() {
        resultSlots.setItem(0, IridiumForge.result(inputSlots.getItem(IMPLANT_SLOT), inputSlots.getItem(MATERIAL_SLOT)));
    }

    //? if <26.3 {
    @Override
    public int getSlotToQuickMoveTo(ItemStack stack) {
        return IridiumForge.isMaterial(stack) ? MATERIAL_SLOT : IMPLANT_SLOT;
    }
    //?}

    @Override
    protected boolean canMoveIntoInputSlots(ItemStack stack) {
        return IridiumForge.isMaterial(stack) || IridiumForge.accepts(stack);
    }
}
