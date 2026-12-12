package com.benjaamonti.ripperdoc.machine;

import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Keeps its radio on the list of working beacons while it has no redstone signal. */
public class RadioBlockEntity extends BlockEntity {
    private boolean on;

    public RadioBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO.get(), pos, state);
    }

    private RadioBlock block() {
        return (RadioBlock) getBlockState().getBlock();
    }

    public boolean isOn() {
        return on;
    }

    public void serverTick() {
        if (!(level instanceof ServerLevel server) || server.getGameTime() % 20 != 0) return;
        boolean working = block().isWorking(server, worldPosition);
        if (working != on) {
            on = working;
            RadioBeacons.set(server, worldPosition, block().tier(), on);
        }
        if (on) {
            server.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 0.9,
                    worldPosition.getZ() + 0.5, 3, 0.1, 0.05, 0.1, 0.03);
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) RadioBeacons.set(level, worldPosition, block().tier(), false);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (level != null && !level.isClientSide) RadioBeacons.set(level, worldPosition, block().tier(), false);
        on = false;
        super.onChunkUnloaded();
    }
}
