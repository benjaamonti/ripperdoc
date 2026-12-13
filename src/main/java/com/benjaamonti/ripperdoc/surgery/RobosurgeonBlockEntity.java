package com.benjaamonti.ripperdoc.surgery;

import com.benjaamonti.ripperdoc.borg.FinalSurgery;
import com.benjaamonti.ripperdoc.borg.FullBorg;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Holds one person's surgery plan: the implants to put in, and the installed ones to take out.
 * The plan is for the planner's own body, or for whoever was on the table of the Surgery Chamber
 * when they opened the Robosurgeon. The operation runs when the patient lies down on the table
 * themselves, which is how they agree to someone else's plan.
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
    /** Whose body the plan is for, when it isn't the planner's own. */
    @Nullable
    private UUID subject;

    // Not saved: an operation cut short by a restart simply doesn't happen.
    private int progress = -1;
    @Nullable
    private ServerPlayer patient;
    @Nullable
    private SurgeryChamberBlock.Machine chamber;
    private int cooldown;
    /** True while the operation under way is the final surgery, driven by a neural core. */
    private boolean finalSurgery;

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

    /** True if the current plan is for this player's body. */
    public boolean isSubject(Player player) {
        return player.getUUID().equals(subject != null ? subject : planner);
    }

    /** The patient of the current plan, if they're in this world. */
    @Nullable
    public Player subject() {
        UUID id = subject != null ? subject : planner;
        return id == null || level == null ? null : level.getPlayerByUUID(id);
    }

    /** The Surgery Chamber this Robosurgeon is placed against, if any. */
    @Nullable
    public SurgeryChamberBlock.Machine chamber() {
        if (level == null) return null;
        for (Direction side : Direction.values()) {
            BlockPos pos = worldPosition.relative(side);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof SurgeryChamberBlock) return SurgeryChamberBlock.machine(state, pos);
        }
        return null;
    }

    /** The one other player on the table of the chamber, if exactly one is there. */
    @Nullable
    public ServerPlayer occupant(Player opener) {
        SurgeryChamberBlock.Machine machine = chamber();
        if (machine == null || !(level instanceof ServerLevel serverLevel)) return null;
        List<ServerPlayer> onTable = serverLevel.getEntitiesOfClass(ServerPlayer.class, machine.table(),
                p -> p.isAlive() && p != opener && !p.isSpectator());
        return onTable.size() == 1 ? onTable.get(0) : null;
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
        ServerPlayer occupant = occupant(player);
        Player patient = occupant != null ? occupant : player;
        startPlan(player, patient);
        boolean other = patient != player;
        Component title = other
                ? Component.translatable("ripperdoc.surgery.operating_on", patient.getDisplayName())
                : Component.translatable("container.ripperdoc.robosurgeon");
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new SurgeryMenu(id, inventory, this), title), buf -> {
            buf.writeBlockPos(worldPosition);
            buf.writeBoolean(other);
            if (other) CyberwareData.STREAM_CODEC.encode(buf, CyberwareManager.ensureInitialized(patient));
        });
    }

    /** Makes this player the planner of surgery on their own body. */
    public void startPlan(Player player) {
        startPlan(player, player);
    }

    /**
     * Makes this player the planner of surgery on the patient's body (their own or someone else's),
     * starting a fresh list of parts to take out if the plan was another planner's or another body's.
     */
    public void startPlan(Player player, Player patient) {
        UUID patientId = patient == player ? null : patient.getUUID();
        if (isPlanner(player) && Objects.equals(subject, patientId)) return;
        planner = player.getUUID();
        subject = patientId;
        marks.clear();
        setChanged();
    }

    /** Called when the planner closes the screen. A plan with nothing in it frees the Robosurgeon. */
    public void onClosed(Player player) {
        if (isPlanner(player) && !hasPlan()) {
            planner = null;
            subject = null;
            setChanged();
        }
    }

    /** Marks or unmarks an installed implant, by its position in the patient's body list. */
    public void toggleMark(ServerPlayer player, int entryIndex) {
        if (!isPlanner(player)) return;
        Player patient = subject();
        if (patient == null) return;
        List<CyberwareData.Entry> entries = CyberwareManager.ensureInitialized(patient).entries();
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

    /**
     * Called when a player tries to lie down on the table of the chamber. Lying down yourself is how
     * you agree to the plan; the operation starts right away.
     */
    public void onPatientLay(SurgeryChamberBlock.Machine machine, ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (isOperating() || cooldown > 0) {
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.in_progress"), true);
            return;
        }
        if (!hasPlan()) {
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.no_plan"), true);
            return;
        }
        if (!isSubject(player)) {
            if (isPlanner(player) && subject() instanceof ServerPlayer other) {
                // The planner can't put someone else under: only the patient lying down agrees.
                player.displayClientMessage(Component.translatable("ripperdoc.surgery.patient_closes", other.getDisplayName()), true);
                other.sendSystemMessage(consentRequest(other));
            } else {
                player.displayClientMessage(Component.translatable("ripperdoc.surgery.not_your_plan"), true);
            }
            return;
        }
        if (FinalSurgery.hasCore(stagedStacks())) {
            startFinalSurgery(serverLevel, machine, player);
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
        BlockPos bed = machine.bed();
        boolean taken = serverLevel.getEntitiesOfClass(LivingEntity.class, machine.box(),
                e -> e != player && e.getSleepingPos().filter(bed::equals).isPresent()).size() > 0;
        if (taken) {
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.table_taken"), true);
            return;
        }

        //? if >=26.3 {
        /*// Only vanilla beds can be slept in now, so the patient is laid on the table by hand.
        player.stopRiding();
        player.setPos(bed.getX() + 0.5, bed.getY() + 0.6875, bed.getZ() + 0.5);
        player.setPose(Pose.SLEEPING);
        player.setSleepingPos(bed);
        player.setDeltaMovement(Vec3.ZERO);
        player.needsSync = true;
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        *///?} else {
        player.startSleeping(bed);
        //?}
        patient = player;
        chamber = machine;
        progress = 0;
        serverLevel.playSound(null, worldPosition, ModSounds.SURGERY_START.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    private boolean lyingOnTable(ServerPlayer player) {
        return chamber != null && player.isSleeping() && player.getSleepingPos().filter(chamber.bed()::equals).isPresent();
    }

    /** The neural core is staged: everything else waits until the conversion is done. */
    private void startFinalSurgery(ServerLevel serverLevel, SurgeryChamberBlock.Machine machine, ServerPlayer player) {
        if (!FinalSurgery.isCorePlan(stagedStacks(), !marks.isEmpty())) {
            player.displayClientMessage(Component.translatable("ripperdoc.borg.core_alone"), false);
            return;
        }
        Component refusal = FinalSurgery.refusal(player);
        if (refusal != null) {
            player.displayClientMessage(refusal.copy().withStyle(net.minecraft.ChatFormatting.RED), false);
            return;
        }
        BlockPos bed = machine.bed();
        if (!serverLevel.getEntitiesOfClass(LivingEntity.class, machine.box(),
                e -> e != player && e.getSleepingPos().filter(bed::equals).isPresent()).isEmpty()) {
            player.displayClientMessage(Component.translatable("ripperdoc.surgery.table_taken"), true);
            return;
        }
        // The core is spent the moment the work starts: it doesn't come back if the patient doesn't.
        for (int i = 0; i < staged.getSlots(); i++) staged.setStackInSlot(i, ItemStack.EMPTY);
        subject = null;
        planner = null;
        setChanged();

        player.startSleeping(bed);
        patient = player;
        chamber = machine;
        progress = 0;
        finalSurgery = true;
        FinalSurgery.begin(player, bed);
        serverLevel.playSound(null, worldPosition, ModSounds.SURGERY_START.get(), SoundSource.BLOCKS, 1.0f, 0.7f);
    }

    /** One tick of the final surgery: hold the patient, and every second take the power it costs. */
    private void tickFinalSurgery() {
        if (patient == null || chamber == null || patient.hasDisconnected() || patient.isRemoved() && !patient.isDeadOrDying()) {
            // Logged out: the surgery is undone when they're back.
            finish(false);
            return;
        }
        if (!patient.isAlive()) {
            finish(false);
            return;
        }
        BlockPos bed = chamber.bed();
        // A hit (rejection pains included) or the night ending for everyone wakes a sleeper, but the
        // patient is strapped down: back onto the table. Only getting up yourself calls it off.
        boolean knocked = FullBorg.wokenByMorning(patient) || patient.invulnerableTime > 0;
        if (patient.level() == level && !lyingOnTable(patient) && knocked
                && chamber.box().inflate(1).intersects(patient.getBoundingBox())) {
            patient.startSleeping(bed);
        }
        if (patient.level() != level || !lyingOnTable(patient)) {
            // Got off the table: nothing was done yet, so the core comes back.
            FinalSurgery.abort(patient);
            finish(false);
            return;
        }
        Vec3 center = Vec3.atBottomCenterOf(bed);
        if (progress % 15 == 0) {
            level.playSound(null, bed, ModSounds.SURGERY_CUT.get(), SoundSource.BLOCKS, 0.7f,
                    0.6f + level.getRandom().nextFloat() * 0.3f);
        }
        if (level instanceof ServerLevel serverLevel && progress % 5 == 0) {
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                    center.x, center.y + 0.8, center.z, 6, 0.3, 0.4, 0.6, 0.05);
        }
        if (++progress % 20 != 0) return;
        switch (FinalSurgery.second(patient)) {
            case DONE -> {
                ServerPlayer survivor = patient;
                finish(true);
                FinalSurgery.succeed(survivor);
            }
            case OUT_OF_POWER -> {
                ServerPlayer lost = patient;
                finish(false);
                FinalSurgery.fail(lost);
            }
            case GOING -> {
            }
        }
    }

    /** Tells the patient who planned what for their body. */
    private Component consentRequest(ServerPlayer patient) {
        Player doctor = level.getPlayerByUUID(planner);
        Component name = doctor != null ? doctor.getDisplayName() : Component.translatable("ripperdoc.surgery.someone");
        SurgeryPlan.Outcome outcome = preview(patient);
        List<ItemStack> stagedNow = stagedStacks();
        MutableComponent changes = Component.empty();
        boolean first = true;
        for (int i = 0; i < stagedNow.size() && i < outcome.consumed().length; i++) {
            if (outcome.consumed()[i] <= 0) continue;
            if (!first) changes.append(", ");
            changes.append(Component.translatable("ripperdoc.surgery.consent.put_in", stagedNow.get(i).getHoverName()));
            first = false;
        }
        for (SurgeryPlan.Mark mark : marks) {
            if (!first) changes.append(", ");
            changes.append(Component.translatable("ripperdoc.surgery.consent.take_out", new ItemStack(mark.item()).getHoverName()));
            first = false;
        }
        return Component.translatable("ripperdoc.surgery.consent", name, changes);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RobosurgeonBlockEntity surgeon) {
        surgeon.tick();
    }

    private void tick() {
        if (cooldown > 0) cooldown--;
        if (progress < 0) return;
        if (finalSurgery) {
            tickFinalSurgery();
            return;
        }

        // Getting up from the table (or being knocked off it) calls the operation off.
        if (patient == null || chamber == null || !patient.isAlive() || patient.isRemoved() || patient.level() != level
                || !lyingOnTable(patient)) {
            finish(false);
            return;
        }

        if (progress >= HOLD_FROM && progress < OPERATE_AT && (progress - HOLD_FROM) % 10 == 0) {
            BlockPos bed = chamber.bed();
            level.playSound(null, bed, ModSounds.SURGERY_CUT.get(), SoundSource.BLOCKS, 0.8f,
                    0.9f + level.getRandom().nextFloat() * 0.2f);
            if (!CyberwareManager.isProtected(patient)) {
                patient.invulnerableTime = 0;
                patient.hurt(ModDamageTypes.source(level, ModDamageTypes.SURGERY), CUT_DAMAGE);
                // Taking damage wakes a sleeper; the patient is strapped down, so back on the table.
                if (patient.isAlive() && !patient.isSleeping()) patient.startSleeping(bed);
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

        // What came out of the body goes to its owner.
        List<ItemStack> back = new ArrayList<>(outcome.returned());
        boolean ownBody = isPlanner(player);
        boolean leftovers = false;
        for (int i = 0; i < staged.getSlots(); i++) {
            ItemStack left = staged.getStackInSlot(i).copy();
            left.shrink(i < outcome.consumed().length ? outcome.consumed()[i] : 0);
            if (ownBody) {
                if (!left.isEmpty()) back.add(left);
                staged.setStackInSlot(i, ItemStack.EMPTY);
            } else {
                // Parts the surgeon brought and didn't use wait here for them.
                staged.setStackInSlot(i, left);
                leftovers |= !left.isEmpty();
            }
        }
        CyberwareManager.applySurgery(player, outcome.body(), back);

        marks.clear();
        subject = null;
        if (!leftovers) planner = null;
        setChanged();

        for (SurgeryPlan.Failure failure : outcome.failures()) {
            player.sendSystemMessage(Component.translatable("ripperdoc.surgery.failed",
                    failure.stack().getHoverName(), failure.reason().message()));
        }
        level.playSound(null, chamber.bed(), ModSounds.SURGERY_CUT.get(), SoundSource.BLOCKS, 1.0f, 0.75f);
        return true;
    }

    private void finish(boolean success) {
        if (patient != null && chamber != null && patient.isAlive() && patient.level() == level) getUp(patient, chamber);
        if (level != null) {
            level.playSound(null, worldPosition, (success ? ModSounds.SURGERY_DONE : ModSounds.SURGERY_ABORTED).get(),
                    SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        if (success && patient != null && !finalSurgery) {
            patient.displayClientMessage(Component.translatable("ripperdoc.surgery.done"), true);
        }
        finalSurgery = false;
        progress = -1;
        patient = null;
        chamber = null;
        cooldown = COOLDOWN;
    }

    /** Takes the patient off the table and sets them down at the foot of the machine. */
    private void getUp(ServerPlayer player, SurgeryChamberBlock.Machine machine) {
        boolean lying = lyingOnTable(player);
        if (lying) player.stopSleepInBed(true, true);
        if (!lying && !machine.box().intersects(player.getBoundingBox())) return;
        for (BlockPos spot : List.of(machine.exit(), machine.part(1, 3, 1))) {
            Vec3 feet = Vec3.atBottomCenterOf(spot);
            if (level.noCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(feet))) {
                //? if >=26.3 {
                /*player.teleportTo((ServerLevel) level, feet.x, feet.y, feet.z, java.util.Set.of(), machine.facing().toYRot(), 0, true);
                *///?} else {
                player.teleportTo((ServerLevel) level, feet.x, feet.y, feet.z, machine.facing().toYRot(), 0);
                //?}
                return;
            }
        }
    }

    /** Stops an operation under way, for when the Robosurgeon is taken down. */
    public void cancel() {
        if (!isOperating()) return;
        // Torn out mid-conversion: nothing was done yet, so the core goes back to the patient.
        if (finalSurgery && patient != null && patient.isAlive()) FinalSurgery.abort(patient);
        finish(false);
    }

    //? if >=26.3 {
    /*@Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        cancel();
        dropContents();
    }
    *///?}
    public void dropContents() {
        if (level == null) return;
        cancel();
        for (int i = 0; i < staged.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), staged.getStackInSlot(i));
            staged.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    // ---- Saving ----

    //? if >=26.3 {
    /*@Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        staged.serialize(output.child("staged"));
        output.store("marks", SurgeryPlan.Mark.CODEC.listOf(), marks);
        output.storeNullable("planner", net.minecraft.core.UUIDUtil.CODEC, planner);
        output.storeNullable("subject", net.minecraft.core.UUIDUtil.CODEC, subject);
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        input.child("staged").ifPresent(staged::deserialize);
        marks.clear();
        input.read("marks", SurgeryPlan.Mark.CODEC.listOf()).ifPresent(marks::addAll);
        planner = input.read("planner", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        subject = input.read("subject", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
    }
    *///?} else {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("staged", staged.serializeNBT(registries));
        tag.put("marks", SurgeryPlan.Mark.CODEC.listOf().encodeStart(NbtOps.INSTANCE, marks).getOrThrow());
        if (planner != null) tag.putUUID("planner", planner);
        if (subject != null) tag.putUUID("subject", subject);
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
        subject = tag.hasUUID("subject") ? tag.getUUID("subject") : null;
    }
    //?}
}
