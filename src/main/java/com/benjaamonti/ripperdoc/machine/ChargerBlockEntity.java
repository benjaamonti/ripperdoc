package com.benjaamonti.ripperdoc.machine;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import com.benjaamonti.ripperdoc.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.EnergyStorage;

/** Takes Forge Energy from cables and pours it into the implants of whoever stands on top. */
public class ChargerBlockEntity extends BlockEntity {
    public static final int CAPACITY = 20_000;
    public static final int MAX_RECEIVE = 2_000;
    /** Implant energy given per charge, every {@link #INTERVAL} ticks: 20 per tick, as in the original. */
    public static final int PER_CHARGE = 200;
    public static final int INTERVAL = 10;

    /** Takes energy in from cables but gives none back out; only the charger spends it. */
    private final class Storage extends EnergyStorage {
        Storage() {
            super(CAPACITY, MAX_RECEIVE, 0);
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            int received = super.receiveEnergy(toReceive, simulate);
            if (received > 0 && !simulate) setChanged();
            return received;
        }

        void spend(int amount) {
            energy -= Math.min(energy, amount);
        }

        //? if >=26.3 {
        /*// Cables fill it through transactions, which don't go through receiveEnergy.
        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }
        *///?}
    }

    private final Storage energy = new Storage();

    public ChargerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHARGER.get(), pos, state);
    }

    public EnergyStorage energy() {
        return energy;
    }

    public void serverTick() {
        if (level instanceof ServerLevel server && server.getGameTime() % INTERVAL == 0) chargeNow(server);
    }

    /** Tops up the cyberware of every player standing on the charger. */
    public void chargeNow(ServerLevel server) {
        int cost = RipperdocConfig.CHARGER_FE_PER_ENERGY.get();
        AABB above = new AABB(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY() + 2.5, worldPosition.getZ() + 1);
        boolean charged = false;
        for (ServerPlayer player : server.getEntitiesOfClass(ServerPlayer.class, above)) {
            int affordable = cost == 0 ? PER_CHARGE : Math.min(PER_CHARGE, energy.getEnergyStored() / cost);
            if (affordable <= 0) break;
            int added = CyberwareManager.charge(player, affordable);
            if (added <= 0) continue;
            energy.spend(added * cost);
            setChanged();
            charged = true;
            server.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                    worldPosition.getZ() + 0.5, 5, 0.15, 0.05, 0.15, 0.02);
        }
        if (charged) {
            server.playSound(null, worldPosition, ModSounds.CHARGER_CHARGE.get(), SoundSource.BLOCKS, 0.35f,
                    0.9f + server.getRandom().nextFloat() * 0.2f);
        }
    }

    //? if >=26.3 {
    /*@Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        energy.serialize(output);
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        energy.deserialize(input);
    }
    *///?} else {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("energy", energy.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("energy")) energy.deserializeNBT(registries, tag.get("energy"));
    }
    //?}
}
