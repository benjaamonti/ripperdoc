package com.benjaamonti.ripperdoc.fabrication;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;

/** A machine's slots, then the player's inventory. Closes when the player walks away from the block. */
public abstract class MachineMenu extends SlotMenu {
    protected final ContainerLevelAccess access;
    private final Block block;

    protected MachineMenu(@Nullable MenuType<?> type, int id, Inventory inventory, BlockPos pos, Block block) {
        super(type, id);
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.block = block;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, block);
    }
}
