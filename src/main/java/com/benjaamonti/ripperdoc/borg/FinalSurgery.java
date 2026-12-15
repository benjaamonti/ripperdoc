package com.benjaamonti.ripperdoc.borg;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.Wear;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The final surgery: a neural core goes in, and for a minute the Surgery Chamber rewires the whole body
 * on the patient's own power. If the battery runs dry the patient dies; if it holds, the psychosis
 * trial begins. The chamber drives the timing; this class holds the rules.
 */
public final class FinalSurgery {
    private FinalSurgery() {}

    public enum Tick { GOING, DONE, OUT_OF_POWER }

    public static BorgState state(ServerPlayer player) {
        return player.getData(ModAttachments.BORG);
    }

    /** True if the staged items are a single neural core and nothing else. */
    public static boolean isCorePlan(List<ItemStack> staged, boolean anyMarks) {
        int cores = 0;
        for (ItemStack stack : staged) {
            if (stack.isEmpty()) continue;
            if (!(stack.getItem() instanceof NeuralCoreItem) || stack.getCount() != 1) return false;
            cores++;
        }
        return cores == 1 && !anyMarks;
    }

    /** True if a neural core is among the staged items at all. */
    public static boolean hasCore(List<ItemStack> staged) {
        for (ItemStack stack : staged) {
            if (stack.getItem() instanceof NeuralCoreItem) return true;
        }
        return false;
    }

    /** What the body still lacks for the conversion, as readable names. Empty when it's ready. */
    public static List<Component> missingParts(CyberwareData data) {
        List<Component> missing = new ArrayList<>();
        // Each part is named after the item that fills it, so the player knows what to look for.
        Essential[] essentials = {Essential.HEART, Essential.EYES, Essential.LEFT_ARM, Essential.RIGHT_ARM,
                Essential.LEFT_LEG, Essential.RIGHT_LEG};
        List<Supplier<? extends Item>> items = List.of(ModItems.CYBERHEART, ModItems.CYBEREYES, ModItems.CYBERARM_LEFT,
                ModItems.CYBERARM_RIGHT, ModItems.CYBERLEG_LEFT, ModItems.CYBERLEG_RIGHT);
        for (int i = 0; i < essentials.length; i++) {
            CyberwareData.Entry entry = data.findEssential(essentials[i]);
            if (entry == null || !(entry.stack().getItem() instanceof ImplantItem implant) || implant.isNatural()) {
                missing.add(new ItemStack(items.get(i).get()).getHoverName());
            }
        }
        if (!hasAny(data, ModItems.TITANIUM_SKULL, ModItems.IRIDIUM_SKULL)) {
            missing.add(new ItemStack(ModItems.TITANIUM_SKULL.get()).getHoverName());
        }
        if (!hasAny(data, ModItems.FLEXIBLE_TITANIUM_SKELETON, ModItems.FLEXIBLE_IRIDIUM_SKELETON)) {
            missing.add(new ItemStack(ModItems.FLEXIBLE_TITANIUM_SKELETON.get()).getHoverName());
        }
        return missing;
    }

    @SafeVarargs
    private static boolean hasAny(CyberwareData data, Supplier<? extends Item>... items) {
        for (Supplier<? extends Item> item : items) {
            if (data.countInstalled(item.get()) > 0) return true;
        }
        return false;
    }

    /** Why this player can't have the final surgery now, or null if they can. */
    @Nullable
    public static Component refusal(ServerPlayer player) {
        if (!RipperdocConfig.FULL_BORG.getAsBoolean()) return Component.translatable("ripperdoc.borg.disabled");
        CyberwareData data = CyberwareManager.ensureInitialized(player);
        if (data.isBorg()) return Component.translatable("ripperdoc.borg.already");
        if (state(player).stage() != BorgState.Stage.NONE) return Component.translatable("ripperdoc.borg.under_way");
        List<Component> missing = missingParts(data);
        if (!missing.isEmpty()) {
            Component list = Component.empty();
            for (int i = 0; i < missing.size(); i++) {
                if (i > 0) ((net.minecraft.network.chat.MutableComponent) list).append(", ");
                ((net.minecraft.network.chat.MutableComponent) list).append(missing.get(i));
            }
            return Component.translatable("ripperdoc.borg.missing", list);
        }
        int limit = RipperdocConfig.FULL_BORG_MAX_HUMANITY.getAsInt();
        if (data.humanity() > limit) return Component.translatable("ripperdoc.borg.too_human", data.humanity(), limit);
        return null;
    }

    /** Starts the clock. The chamber has already taken the core and locked the door. */
    public static void begin(ServerPlayer player, BlockPos chamber) {
        state(player).startSurgery(BorgState.at(player.level(), chamber), RipperdocConfig.FULL_BORG_SURGERY_SECONDS.getAsInt());
        player.syncData(ModAttachments.BORG);
        player.sendSystemMessage(Component.translatable("ripperdoc.borg.surgery_start",
                RipperdocConfig.FULL_BORG_SURGERY_SECONDS.getAsInt(), RipperdocConfig.FULL_BORG_SURGERY_ENERGY.getAsInt())
                .withStyle(ChatFormatting.DARK_PURPLE));
    }

    /** One second of the surgery: the body pays for it. */
    public static Tick second(ServerPlayer player) {
        BorgState state = state(player);
        if (state.stage() != BorgState.Stage.SURGERY) return Tick.OUT_OF_POWER;
        int cost = RipperdocConfig.FULL_BORG_SURGERY_ENERGY.getAsInt();
        if (!CyberwareManager.isProtected(player) && !CyberwareManager.drawEnergy(player, cost)) {
            CyberwareManager.data(player).setStoredEnergy(0);
            return Tick.OUT_OF_POWER;
        }
        state.countDown();
        player.syncData(ModAttachments.BORG);
        return state.secondsLeft() <= 0 ? Tick.DONE : Tick.GOING;
    }

    /** The surgery held: on to the trial. */
    public static void succeed(ServerPlayer player) {
        Trial.start(player);
    }

    /**
     * The battery ran dry halfway through the rewiring. The core is gone, part of the chrome burns out,
     * and the patient doesn't walk out.
     */
    public static void fail(ServerPlayer player) {
        state(player).reset();
        player.syncData(ModAttachments.BORG);
        int broken = breakImplants(player, RipperdocConfig.FULL_BORG_BREAK_PERCENT.getAsInt());
        player.sendSystemMessage(Component.translatable("ripperdoc.borg.surgery_failed", broken).withStyle(ChatFormatting.RED));
        CyberwareManager.refresh(player);
        if (!CyberwareManager.isProtected(player)) {
            player.invulnerableTime = 0;
            player.hurt(ModDamageTypes.source(player.level(), ModDamageTypes.SURGERY), Float.MAX_VALUE);
        }
    }

    /** Breaks this share of the implants that can wear out, picked at random. Returns how many broke. */
    static int breakImplants(ServerPlayer player, int percent) {
        List<ItemStack> candidates = new ArrayList<>();
        for (CyberwareData.Entry entry : CyberwareManager.data(player).entries()) {
            if (Wear.canWear(entry.stack()) && !Wear.isBroken(entry.stack())) candidates.add(entry.stack());
        }
        int count = (int) Math.round(candidates.size() * percent / 100.0);
        for (int i = 0; i < count && !candidates.isEmpty(); i++) {
            Wear.set(candidates.remove(player.getRandom().nextInt(candidates.size())), Wear.MAX);
        }
        return count;
    }

    /**
     * The surgery stopped for a reason that isn't the patient's fault (the server stopped, the
     * chamber was broken, something attacked the patient). Nothing happened to the body, so the core comes back.
     */
    public static void abort(ServerPlayer player) {
        BorgState state = state(player);
        if (state.stage() != BorgState.Stage.SURGERY) return;
        state.reset();
        player.syncData(ModAttachments.BORG);
        ItemStack core = new ItemStack(ModItems.NEURAL_CORE.get());
        if (!player.getInventory().add(core)) player.drop(core, false);
        player.sendSystemMessage(Component.translatable("ripperdoc.borg.surgery_aborted").withStyle(ChatFormatting.GRAY));
    }
}
