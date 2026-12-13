package com.benjaamonti.ripperdoc.surgery;

import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Holds one person's surgery plan: the implants to put in, and the installed ones to take out.
 * The operation runs when that person closes the door of the chamber below.
 */
public class RobosurgeonBlockEntity extends BlockEntity {
    public static final int STAGED_SLOTS = 9;

    // Same timing as the original: the patient is held still and cut open, then the work happens.
    private static final int HOLD_FROM = 20;
    private static final int OPERATE_AT = 60;
    private static final int FINISH_AT = 80;
    private static final int COOLDOWN = 60;
    private static final float CUT_DAMAGE = 2.0f;

    private final ItemStackHandler staged = new ItemStackHandler(STAGED_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return SurgeryMenu.isImplant(stack);
        }
    };
    private final List<SurgeryPlan.Mark> marks = new ArrayList<>();
    @Nullable
    private UUID planner;

    // Not saved: an operation cut short by a restart simply doesn't happen.
    private int progress = -1;
    @Nullable
    private ServerPlayer patient;
    @Nullable
    private BlockPos chamber;
    private int cooldown;

    public RobosurgeonBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROBOSURGEON.get(), pos, state);
    }

    public ItemStackHandler staged() {
        return staged;
    }

    public List<SurgeryPlan.Mark> marks() {
        return marks;
    }

    public boolean isOperating() {
        return progress >= 0;
    }

    private boolean hasPlan() {
        if (!marks.isEmpty()) return true;
        for (int i = 0; i < staged.getSlots(); i++) {
            if (!staged.getStackInSlot(i).isEmpty()) return true;
        }
        return false;
    }

    public boolean isPlanner(Player player) {
        return player.getUUID().equals(planner);
    }

    // ---- Planning ----

    public void open(ServerPlayer player) {
        if (isOperating() || cooldown > 0) {
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.in_progress"), true);
            return;
        }
        if (planner != null && !isPlanner(player) && hasPlan()) {
            Player other = level.getPlayerByUUID(planner);
            Component name = other != null ? other.getDisplayName() : Component.translatable("ripperdoc.surgery.someone");
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.busy", name), true);
            return;
        }
        startPlan(player);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new SurgeryMenu(id, inventory, this),
                Component.translatable("container.ripperdoc.robosurgeon")), worldPosition);
    }

    /** Makes this player the planner, starting a fresh plan if it was someone else's. */
    public void startPlan(Player player) {
        if (isPlanner(player)) return;
        planner = player.getUUID();
        marks.clear();
        setChanged();
    }

    /** Called when the planner closes the screen. A plan with nothing in it frees the Robosurgeon. */
    public void onClosed(Player player) {
        if (isPlanner(player) && !hasPlan()) {
            planner = null;
            setChanged();
        }
    }

    /** Marks or unmarks an installed implant, by its position in the planner's body list. */
    public void toggleMark(ServerPlayer player, int entryIndex) {
        if (!isPlanner(player)) return;
        List<CyberwareData.Entry> entries = CyberwareManager.ensureInitialized(player).entries();
        if (entryIndex < 0 || entryIndex >= entries.size()) return;
        CyberwareData.Entry entry = entries.get(entryIndex);
        SurgeryPlan.Mark mark = new SurgeryPlan.Mark(entry.slot(), entry.index(), entry.stack().getItem());
        if (!marks.remove(mark)) marks.add(mark);
        setChanged();
    }

    /** True if this installed implant is planned to come out. */
    public boolean isMarked(CyberwareData.Entry entry) {
        return marks.contains(new SurgeryPlan.Mark(entry.slot(), entry.index(), entry.stack().getItem()));
    }

    private List<ItemStack> stagedStacks() {
        List<ItemStack> list = new ArrayList<>(staged.getSlots());
        for (int i = 0; i < staged.getSlots(); i++) list.add(staged.getStackInSlot(i).copy());
        return list;
    }

    public SurgeryPlan.Outcome preview(Player player) {
        CyberwareData data = CyberwareManager.ensureInitialized(player);
        return SurgeryPlan.simulate(data, marks, stagedStacks(), data.maxHumanity());
    }

    // ---- Operating ----

    /** Called by the chamber below when its door closes. */
    public void onDoorClosed(BlockPos lower, @Nullable ServerPlayer closer) {
        if (isOperating() || cooldown > 0 || !(level instanceof ServerLevel serverLevel)) return;

        List<LivingEntity> inside = serverLevel.getEntitiesOfClass(LivingEntity.class, chamberBox(lower), LivingEntity::isAlive);
        if (inside.size() != 1 || !(inside.get(0) instanceof ServerPlayer player)) return;

        if (!hasPlan()) {
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.no_plan"), true);
            return;
        }
        if (!isPlanner(player)) {
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.not_your_plan"), true);
            return;
        }
        SurgeryPlan.Outcome outcome = preview(player);
        if (outcome.fatal()) {
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.would_kill"), true);
            return;
        }
        if (!outcome.stranded().isEmpty()) {
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.would_strand"), true);
            return;
        }
        if (!outcome.changes()) {
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.nothing_to_do"), true);
            return;
        }

        patient = player;
        chamber = lower.immutable();
        progress = 0;
        serverLevel.playSound(null, worldPosition, ModSounds.SURGERY_START.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RobosurgeonBlockEntity surgeon) {
        surgeon.tick();
    }

    private void tick() {
        if (cooldown > 0) cooldown--;
        if (progress < 0) return;

        if (patient == null || chamber == null || !patient.isAlive() || patient.level() != level
                || !chamberBox(chamber).intersects(patient.getBoundingBox())) {
            finish(false);
            return;
        }

        if (progress >= HOLD_FROM && progress < OPERATE_AT) {
            Vec3 center = Vec3.atBottomCenterOf(chamber).add(0, 1.0 / 16.0, 0);
            if (patient.position().distanceToSqr(center) > 0.01) patient.teleportTo(center.x, center.y, center.z);
            if ((progress - HOLD_FROM) % 10 == 0) {
                level.playSound(null, chamber, ModSounds.SURGERY_CUT.get(), SoundSource.BLOCKS, 0.8f,
                        0.9f + level.random.nextFloat() * 0.2f);
            }
            if ((progress - HOLD_FROM) % 10 == 0 && !CyberwareManager.isProtected(patient)) {
                patient.invulnerableTime = 0;
                patient.hurt(ModDamageTypes.source(level, ModDamageTypes.SURGERY), CUT_DAMAGE);
            }
        }

        if (progress == OPERATE_AT && !operate(patient)) {
            finish(false);
            return;
        }

        if (++progress > FINISH_AT) finish(true);
    }

    /** Swaps the implants. Returns false if the plan can no longer be carried out safely. */
    private boolean operate(ServerPlayer player) {
        SurgeryPlan.Outcome outcome = preview(player);
        if (outcome.blocked() || !outcome.changes()) {
            player.displayClientMessage(Component.translatable(
                    outcome.fatal() ? "ripperdoc.surgery.would_kill" : "ripperdoc.surgery.would_strand"), true);
            return false;
        }

        CyberwareData data = CyberwareManager.ensureInitialized(player);
        data.setInstalledFrom(outcome.body());
        CyberwareManager.refresh(player);

        List<ItemStack> back = new ArrayList<>(outcome.returned());
        for (int i = 0; i < staged.getSlots(); i++) {
            ItemStack left = staged.getStackInSlot(i).copy();
            left.shrink(i < outcome.consumed().length ? outcome.consumed()[i] : 0);
            if (!left.isEmpty()) back.add(left);
            staged.setStackInSlot(i, ItemStack.EMPTY);
        }
        for (ItemStack stack : back) {
            if (!stack.isEmpty() && !player.getInventory().add(stack)) player.drop(stack, false);
        }

        marks.clear();
        planner = null;
        setChanged();

        for (SurgeryPlan.Failure failure : outcome.failures()) {
            player.sendSystemMessage(Component.translatable("ripperdoc.surgery.failed",
                    failure.stack().getHoverName(), failure.reason().message()));
        }
        level.playSound(null, chamber, ModSounds.SURGERY_CUT.get(), SoundSource.BLOCKS, 1.0f, 0.75f);
        return true;
    }

    private void finish(boolean success) {
        if (chamber != null) SurgeryChamberBlock.setOpen(level, chamber, true);
        if (level != null) {
            level.playSound(null, worldPosition, (success ? ModSounds.SURGERY_DONE : ModSounds.SURGERY_ABORTED).get(),
                    SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        if (success && patient != null) {
            patient.displayClientMessage(Component.translatable("ripperdoc.surgery.done"), true);
        }
        progress = -1;
        patient = null;
        chamber = null;
        cooldown = COOLDOWN;
    }

    private static AABB chamberBox(BlockPos lower) {
        return new AABB(lower).expandTowards(0, 1, 0).deflate(0.05);
    }

    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < staged.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), staged.getStackInSlot(i));
            staged.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    // ---- Saving ----

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("staged", staged.serializeNBT(registries));
        tag.put("marks", SurgeryPlan.Mark.CODEC.listOf().encodeStart(NbtOps.INSTANCE, marks).getOrThrow());
        if (planner != null) tag.putUUID("planner", planner);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        staged.deserializeNBT(registries, tag.getCompound("staged"));
        marks.clear();
        if (tag.contains("marks")) {
            SurgeryPlan.Mark.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("marks")).result().ifPresent(marks::addAll);
        }
        planner = tag.hasUUID("planner") ? tag.getUUID("planner") : null;
    }
}
