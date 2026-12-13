package com.benjaamonti.ripperdoc.surgery;

import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The old Robosurgeon block, kept only so that worlds which still have one load cleanly. The
 * Surgery Chamber plans its own operations now: the first time an old Robosurgeon ticks, it drops
 * the implants that were waiting in it and turns back into the Robosurgeon item, which the chamber
 * is crafted from.
 */
public class LegacyRobosurgeonBlock extends BaseEntityBlock {
    //? if <26.3 {
    public static final MapCodec<LegacyRobosurgeonBlock> CODEC = simpleCodec(LegacyRobosurgeonBlock::new);
    //?}

    public LegacyRobosurgeonBlock(Properties properties) {
        super(properties);
    }

    //? if <26.3 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Leftover(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.LEGACY_ROBOSURGEON.get(),
                (l, pos, s, leftover) -> leftover.clear(l, pos));
    }

    /** Holds what an old Robosurgeon had in it until it's dropped. */
    public static class Leftover extends BlockEntity {
        private final ItemStackHandler staged = new ItemStackHandler(SurgeryChamberBlockEntity.STAGED_SLOTS);

        public Leftover(BlockPos pos, BlockState state) {
            super(ModBlockEntities.LEGACY_ROBOSURGEON.get(), pos, state);
        }

        public ItemStackHandler staged() {
            return staged;
        }

        private void clear(Level level, BlockPos pos) {
            double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
            for (int i = 0; i < staged.getSlots(); i++) {
                Containers.dropItemStack(level, x, y, z, staged.getStackInSlot(i));
                staged.setStackInSlot(i, ItemStack.EMPTY);
            }
            Containers.dropItemStack(level, x, y, z, new ItemStack(ModBlocks.ROBOSURGEON_ITEM.get()));
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }

        //? if >=26.3 {
        /*@Override
        protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
            super.saveAdditional(output);
            staged.serialize(output.child("staged"));
        }

        @Override
        protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
            super.loadAdditional(input);
            input.child("staged").ifPresent(staged::deserialize);
        }
        *///?} else {
        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("staged", staged.serializeNBT(registries));
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            staged.deserializeNBT(registries, tag.getCompound("staged"));
        }
        //?}
    }
}
