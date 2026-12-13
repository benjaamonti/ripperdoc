//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.compat.energy;

import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

// NeoForge's energy handlers moved to the transfer API, which works in transactions. This keeps the
// old calls (receive, extract, how much is stored) on top of it for the code shared with 1.21.1.
// It saves under the same "energy" key as the old storage.
public class EnergyStorage extends SimpleEnergyHandler {
    public EnergyStorage(int capacity, int maxReceive, int maxExtract) {
        super(capacity, maxReceive, maxExtract);
    }

    public int receiveEnergy(int toReceive, boolean simulate) {
        try (Transaction transaction = Transaction.openRoot()) {
            int received = insert(toReceive, transaction);
            if (!simulate) transaction.commit();
            return received;
        }
    }

    public int extractEnergy(int toExtract, boolean simulate) {
        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = extract(toExtract, transaction);
            if (!simulate) transaction.commit();
            return extracted;
        }
    }

    public int getEnergyStored() {
        return energy;
    }

    public int getMaxEnergyStored() {
        return capacity;
    }

    public boolean canReceive() {
        return maxInsert > 0;
    }

    public boolean canExtract() {
        return maxExtract > 0;
    }
}
*///?}
