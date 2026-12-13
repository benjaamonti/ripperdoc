package com.benjaamonti.ripperdoc.machine;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.fabrication.MachineBlockEntity;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
//? if <26.3 {
import net.neoforged.neoforge.energy.IEnergyStorage;
//?}
import net.neoforged.neoforge.items.IItemHandler;
//? if >=26.3 {
/*import com.benjaamonti.ripperdoc.compat.items.ItemHandlerResources;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.NeoForgeLootContextParams;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
*///?}

/**
 * Burns one item of fuel at a time, as long as it burns in a furnace, and stores the Forge Energy it
 * makes. Every tick it pushes what it has into the energy blocks around it, a charger included;
 * cables can also pull from it. It stops burning while its store is full, so no fuel goes to waste.
 */
public class CombustionGeneratorBlockEntity extends MachineBlockEntity {
    public static final int FUEL = 0;
    public static final int SIZE = 1;
    public static final int CAPACITY = 50_000;
    /** Forge Energy a tick it hands out at most, across all sides. */
    public static final int MAX_OUTPUT = 400;

    /** Gives energy out, to cables or to neighbours, but takes none in. */
    private final class Storage extends EnergyStorage {
        Storage() {
            super(CAPACITY, 0, MAX_OUTPUT);
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            int extracted = super.extractEnergy(toExtract, simulate);
            if (extracted > 0 && !simulate) setChanged();
            return extracted;
        }

        void add(int amount) {
            energy = Math.min(capacity, energy + amount);
        }

        void setStored(int amount) {
            energy = Math.max(0, Math.min(capacity, amount));
        }
        //? if >=26.3 {
        /*// Cables pull through transactions, which don't go through extractEnergy.
        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }
        *///?}
    }

    private final Storage energy = new Storage();
    private int burnLeft;
    private int burnTotal;

    /** Burn left in thousandths and the stored energy, for the screen. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> burnTotal <= 0 ? 0 : (int) (1000L * burnLeft / burnTotal);
                case 1 -> energy.getEnergyStored();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 2;
        }
    };

    public CombustionGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMBUSTION_GENERATOR.get(), pos, state, SIZE);
    }

    //? if >=26.3 {
    /*// Burn times are data now, worked out on the server for the item and the place it burns in.
    public int burnTime(ItemStack stack) {
        if (stack.isEmpty() || !(level instanceof ServerLevel server)) return 0;
        LootContext context = new LootContext.Builder(new LootParams.Builder(server)
                .withParameter(LootContextParams.BLOCK_STATE, getBlockState())
                .withParameter(LootContextParams.BLOCK_ENTITY, this)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                .withParameter(LootContextParams.CONTAINER, slot -> null)
                .withOptionalParameter(NeoForgeLootContextParams.QUERIED_STACK, stack)
                .create(LootContextParamSets.CONTAINER_PROCESS)).create(Optional.empty());
        return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.has(DataComponents.COOKING_FUEL);
    }
    *///?} else {
    public static int burnTime(ItemStack stack) {
        return stack.isEmpty() ? 0 : stack.getBurnTime(RecipeType.SMELTING);
    }

    public static boolean isFuel(ItemStack stack) {
        return burnTime(stack) > 0;
    }
    //?}

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        //? if >=26.3 {
        /*// The server knows the real burn time, so it turns away fuel that wouldn't burn here.
        return slot == FUEL && isFuel(stack) && (!(level instanceof ServerLevel) || burnTime(stack) > 0);
        *///?} else {
        return slot == FUEL && isFuel(stack);
        //?}
    }

    /** What hoppers and pipes see: fuel goes in, and only what's left of it (empty buckets) comes out. */
    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return items.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (isFuel(items.getStackInSlot(slot))) return ItemStack.EMPTY;
            return items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(slot, stack);
        }
    };

    //? if >=26.3 {
    /*public IItemHandler automation() {
        return automation;
    }

    private final ItemHandlerResources resources = new ItemHandlerResources(automation, items);

    public ItemHandlerResources resources() {
        return resources;
    }
    *///?} else {
    public IItemHandler automation() {
        return automation;
    }
    //?}

    //? if >=26.3 {
    /*public EnergyStorage energy() {
    *///?} else {
    public IEnergyStorage energy() {
    //?}
        return energy;
    }

    public ContainerData data() {
        return data;
    }

    public boolean isBurning() {
        return burnLeft > 0;
    }

    public static int perTick() {
        return RipperdocConfig.get(RipperdocConfig.GENERATOR_FE_PER_TICK);
    }

    @Override
    public void serverTick() {
        if (level == null) return;
        boolean room = energy.getEnergyStored() < CAPACITY;
        if (burnLeft <= 0 && room) startBurning();
        if (burnLeft > 0 && room) {
            burnLeft--;
            energy.add(perTick());
            setChanged();
        }
        pushToNeighbours();
        boolean lit = burnLeft > 0;
        BlockState state = getBlockState();
        if (state.hasProperty(CombustionGeneratorBlock.LIT) && state.getValue(CombustionGeneratorBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(CombustionGeneratorBlock.LIT, lit), 3);
        }
    }

    /** Takes the next item of fuel, leaving what it burns down to (an empty bucket for lava) in the slot. */
    private void startBurning() {
        ItemStack fuel = items.getStackInSlot(FUEL);
        int time = burnTime(fuel);
        if (time <= 0) return;
        //? if >=26.3 {
        /*ItemStackTemplate left = fuel.getCraftingRemainder();
        ItemStack remainder = left == null ? ItemStack.EMPTY : left.create();
        *///?} else {
        ItemStack remainder = fuel.getCraftingRemainingItem();
        //?}
        if (!remainder.isEmpty() && fuel.getCount() == 1) {
            items.setStackInSlot(FUEL, remainder);
        } else if (!remainder.isEmpty()) {
            // A stack of something that leaves a remainder: only burn it once the remainder has somewhere to go.
            return;
        } else {
            items.extractItem(FUEL, 1, false);
        }
        burnLeft = time;
        burnTotal = time;
        setChanged();
    }

    /** Hands energy to every block around that takes it, up to {@link #MAX_OUTPUT} a tick in all. */
    public void pushToNeighbours() {
        if (level == null || energy.getEnergyStored() <= 0) return;
        int budget = Math.min(MAX_OUTPUT, energy.getEnergyStored());
        for (Direction side : Direction.values()) {
            if (budget <= 0) break;
            //? if >=26.3 {
            /*EnergyHandler target = level.getCapability(Capabilities.Energy.BLOCK, worldPosition.relative(side), side.getOpposite());
            if (target == null) continue;
            int given;
            try (Transaction transaction = Transaction.openRoot()) {
                given = target.insert(budget, transaction);
                transaction.commit();
            }
            *///?} else {
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, worldPosition.relative(side), side.getOpposite());
            if (target == null || !target.canReceive()) continue;
            int given = target.receiveEnergy(budget, false);
            //?}
            if (given > 0) {
                energy.setStored(energy.getEnergyStored() - given);
                budget -= given;
                setChanged();
            }
        }
    }

    //? if >=26.3 {
    /*@Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("energy", energy.getEnergyStored());
        output.putInt("burnLeft", burnLeft);
        output.putInt("burnTotal", burnTotal);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energy.setStored(input.getIntOr("energy", 0));
        burnLeft = input.getIntOr("burnLeft", 0);
        burnTotal = input.getIntOr("burnTotal", 0);
    }
    *///?} else {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("energy", energy.getEnergyStored());
        tag.putInt("burnLeft", burnLeft);
        tag.putInt("burnTotal", burnTotal);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.setStored(tag.getInt("energy"));
        burnLeft = tag.getInt("burnLeft");
        burnTotal = tag.getInt("burnTotal");
    }
    //?}

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.ripperdoc.combustion_generator");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CombustionGeneratorMenu(id, inventory, this);
    }
}
