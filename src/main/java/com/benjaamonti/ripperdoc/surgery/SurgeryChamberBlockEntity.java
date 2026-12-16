package com.benjaamonti.ripperdoc.surgery;

import com.benjaamonti.ripperdoc.borg.FinalSurgery;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The brain of a Surgery Chamber, kept on the block at the foot of its table. It holds one
 * person's surgery plan, made on the chamber's screens: the implants to put in, and the installed
 * ones to take out. The plan is for the planner's own body, or for whoever was on the table when
 * they used the screens. The operation runs when the patient lies down on the table themselves,
 * which is how they agree to someone else's plan.
 *
 * <p>The table is not a bed. Lying on it sets no spawn point, doesn't count as rest and can't
 * be left halfway: the patient gets up when the robot is done. Only something serious stops it
 * early: the patient being hurt by anything but the robot, dying, leaving the game or the world,
 * or the machine being broken.
 */
public class SurgeryChamberBlockEntity extends BlockEntity {
    public static final int STAGED_SLOTS = 9;

    // Same timing as the original: the patient is held still and cut open, then the work happens.
    private static final int HOLD_FROM = 20;
    private static final int OPERATE_AT = 60;
    private static final int FINISH_AT = 80;
    private static final int COOLDOWN = 60;
    /** Four cuts at a quarter of a heart each: one heart for the whole operation. */
    private static final float CUT_DAMAGE = 0.5f;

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
    /** Operations under way, by patient, so damage from elsewhere can stop them. Server only. */
    private static final Map<UUID, SurgeryChamberBlockEntity> UNDER_WAY = new HashMap<>();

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
    private boolean interrupted;
    private int cooldown;
    /** True while the operation under way is the final surgery, driven by a neural core. */
    private boolean finalSurgery;
    /** Client side: the game time the operation under way began, or -1. Drives the arms. */
    private long operatingSince = -1;
    /** Client side: the game time the last operation ended, so the arms can fold back up. */
    private long stoppedAt = -1;

    public SurgeryChamberBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SURGERY_CHAMBER.get(), pos, state);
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

    /** The machine this block entity runs. */
    public SurgeryChamberBlock.Machine chamber() {
        return SurgeryChamberBlock.machine(getBlockState(), worldPosition);
    }

    /** The one other player on the table of the chamber, if exactly one is there. */
    @Nullable
    public ServerPlayer occupant(Player opener) {
        SurgeryChamberBlock.Machine machine = chamber();
        if (!(level instanceof ServerLevel serverLevel)) return null;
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
                : Component.translatable("container.ripperdoc.surgery_chamber");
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

    /** Called when the planner closes the screen. A plan with nothing in it frees the chamber. */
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
    public void onPatientLay(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        SurgeryChamberBlock.Machine machine = chamber();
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

        lieDown(player, bed);
        patient = player;
        progress = 0;
        interrupted = false;
        UNDER_WAY.put(player.getUUID(), this);
        serverLevel.playSound(null, machine.bed(), ModSounds.SURGERY_START.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        sync();
    }

    /**
     * Puts the player on the table. It borrows the game's way of lying in a bed, so the client
     * holds them still and shows them lying down, but it isn't a night's rest: phantoms still count
     * the time since they last slept.
     */
    private static void lieDown(ServerPlayer player, BlockPos bed) {
        Stat<ResourceLocation> rest = Stats.CUSTOM.get(Stats.TIME_SINCE_REST);
        int sinceRest = player.getStats().getValue(rest);
        //? if >=26.3 {
        /*// Only vanilla beds can be slept in now, so the patient is laid on the table by hand.
        player.stopRiding();
        player.setPos(bed.getX() + 0.5, bed.getY() + SurgeryChamberBlock.TABLE_TOP, bed.getZ() + 0.5);
        player.setPose(Pose.SLEEPING);
        player.setSleepingPos(bed);
        player.setDeltaMovement(Vec3.ZERO);
        player.needsSync = true;
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        *///?} else {
        player.startSleeping(bed);
        //?}
        player.getStats().setValue(player, rest, sinceRest);
    }

    private boolean lyingOnTable(ServerPlayer player) {
        return player.isSleeping() && player.getSleepingPos().filter(chamber().bed()::equals).isPresent();
    }

    /** True if this player is lying on the table of a Surgery Chamber, in or out of surgery. */
    public static boolean onTable(Player player) {
        return player.getSleepingPos()
                .filter(pos -> player.level().getBlockState(pos).getBlock() instanceof SurgeryChamberBlock)
                .isPresent();
    }

    /**
     * True while this entity is strapped to a table mid-operation and nothing has called it off. Pain
     * doesn't get them up then: the game would otherwise stand them up beside the table at every hit
     * and lay them back down on the next tick.
     */
    public static boolean strappedDown(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return false;
        SurgeryChamberBlockEntity chamber = UNDER_WAY.get(player.getUUID());
        return chamber != null && chamber.patient == player && !chamber.interrupted;
    }

    /** Stops the operation on this player, if one is under way, because something hurt them. */
    public static void patientHurt(ServerPlayer player) {
        SurgeryChamberBlockEntity chamber = UNDER_WAY.get(player.getUUID());
        if (chamber != null && chamber.patient == player) chamber.interrupted = true;
    }

    /**
     * Pain from inside the body (the robot's cuts, rejection, psychosis) doesn't get a strapped-down
     * patient up. If anything else did, they go straight back onto the table.
     */
    public static void afterHurt(ServerPlayer player) {
        SurgeryChamberBlockEntity chamber = UNDER_WAY.get(player.getUUID());
        if (chamber == null || chamber.patient != player || chamber.interrupted || !player.isAlive()) return;
        if (!chamber.lyingOnTable(player)) lieDown(player, chamber.chamber().bed());
    }

    /** The neural core is staged: everything else waits until the conversion is done. */
    private void startFinalSurgery(ServerLevel serverLevel, SurgeryChamberBlock.Machine machine, ServerPlayer player) {
        if (!FinalSurgery.isCorePlan(stagedStacks(), !marks.isEmpty())) {
            player.sendSystemMessage(Component.translatable("ripperdoc.borg.core_alone"));
            return;
        }
        Component refusal = FinalSurgery.refusal(player);
        if (refusal != null) {
            player.sendSystemMessage(refusal.copy().withStyle(net.minecraft.ChatFormatting.RED));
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

        lieDown(player, bed);
        patient = player;
        progress = 0;
        interrupted = false;
        finalSurgery = true;
        UNDER_WAY.put(player.getUUID(), this);
        FinalSurgery.begin(player, bed);
        serverLevel.playSound(null, bed, ModSounds.SURGERY_START.get(), SoundSource.BLOCKS, 1.0f, 0.7f);
        sync();
    }

    /**
     * One tick of the final surgery: hold the patient, and every second take the power it costs.
     * It stops early for the same serious things as any other operation.
     */
    private void tickFinalSurgery() {
        if (patient == null || patient.hasDisconnected() || patient.isRemoved() && !patient.isDeadOrDying()) {
            // Logged out: the surgery is undone when they're back.
            finish(false);
            return;
        }
        if (!patient.isAlive()) {
            finish(false);
            return;
        }
        if (patient.level() != level || interrupted) {
            // Nothing was done to the body yet, so the core comes back.
            if (interrupted) patient.displayClientMessage(Component.translatable("ripperdoc.surgery.interrupted"), true);
            FinalSurgery.abort(patient);
            finish(false);
            return;
        }
        BlockPos bed = chamber().bed();
        // Rejection pains or the morning can wake anyone, but the patient is strapped down.
        if (!lyingOnTable(patient)) lieDown(patient, bed);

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
                if (patient.isAlive() && !lyingOnTable(patient)) lieDown(patient, bed);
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, SurgeryChamberBlockEntity surgeon) {
        surgeon.tick();
    }

    private void tick() {
        if (cooldown > 0) cooldown--;
        if (progress < 0) return;
        if (finalSurgery) {
            tickFinalSurgery();
            return;
        }

        // Only something serious stops an operation: the patient can't just get up and leave.
        if (patient == null || !patient.isAlive() || patient.isRemoved() || patient.hasDisconnected()
                || patient.level() != level) {
            finish(false);
            return;
        }
        if (interrupted) {
            patient.displayClientMessage(Component.translatable("ripperdoc.surgery.interrupted"), true);
            finish(false);
            return;
        }
        BlockPos bed = chamber().bed();
        if (!lyingOnTable(patient)) lieDown(patient, bed);

        if (progress >= HOLD_FROM && progress < OPERATE_AT && (progress - HOLD_FROM) % 10 == 0) {
            level.playSound(null, bed, ModSounds.SURGERY_CUT.get(), SoundSource.BLOCKS, 0.8f,
                    0.9f + level.getRandom().nextFloat() * 0.2f);
            if (!CyberwareManager.isProtected(patient)) {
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
        level.playSound(null, chamber().bed(), ModSounds.SURGERY_CUT.get(), SoundSource.BLOCKS, 1.0f, 0.75f);
        return true;
    }

    private void finish(boolean success) {
        SurgeryChamberBlock.Machine machine = chamber();
        if (patient != null) {
            UNDER_WAY.remove(patient.getUUID(), this);
            if (patient.isAlive() && !patient.hasDisconnected() && patient.level() == level) getUp(patient, machine);
        }
        if (level != null) {
            level.playSound(null, machine.bed(), (success ? ModSounds.SURGERY_DONE : ModSounds.SURGERY_ABORTED).get(),
                    SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        if (success && patient != null && !finalSurgery) {
            patient.displayClientMessage(Component.translatable("ripperdoc.surgery.done"), true);
        }
        finalSurgery = false;
        progress = -1;
        patient = null;
        interrupted = false;
        cooldown = COOLDOWN;
        sync();
    }

    /** Takes the patient off the table and sets them down at the foot of the machine. */
    private void getUp(ServerPlayer player, SurgeryChamberBlock.Machine machine) {
        boolean lying = lyingOnTable(player);
        if (lying) player.stopSleepInBed(true, false);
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

    /** Stops an operation under way, for when the machine is taken down. */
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

    // ---- The arms, on the client ----

    /** Client side: how many ticks the operation under way has run, or -1 if there is none. */
    public long operatingFor(long gameTime) {
        return operatingSince < 0 ? -1 : gameTime - operatingSince;
    }

    /** Client side: how many ticks ago the last operation ended, or -1 if there was none. */
    public long stoppedFor(long gameTime) {
        return stoppedAt < 0 ? -1 : gameTime - stoppedAt;
    }

    private void sync() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (isOperating() && level != null) tag.putLong("operating_since", level.getGameTime() - progress);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    //? if >=26.3 {
    /*@Override
    public void handleUpdateTag(net.minecraft.world.level.storage.ValueInput tag) {
        long since = tag.getLongOr("operating_since", -1);
    *///?} else {
    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        long since = tag.contains("operating_since") ? tag.getLong("operating_since") : -1;
    //?}
        if (operatingSince >= 0 && since < 0 && level != null) stoppedAt = level.getGameTime();
        operatingSince = since;
    }

    //? if >=26.3 {
    /*@Override
    public void onDataPacket(Connection connection, net.minecraft.world.level.storage.ValueInput input) {
        handleUpdateTag(input);
    }
    *///?} else {
    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }
    //?}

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
