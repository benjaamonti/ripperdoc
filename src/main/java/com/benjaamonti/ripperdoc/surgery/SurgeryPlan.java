package com.benjaamonti.ripperdoc.surgery;

import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Works out what an operation would do to a body, without changing it. The Surgery Chamber's
 * screens use this to preview the result, and the chamber uses it to carry the operation out.
 */
public final class SurgeryPlan {
    /** Body parts nobody survives without. The chamber won't take one out without a replacement. */
    public static final Set<Essential> FATAL = EnumSet.of(Essential.BRAIN, Essential.HEART, Essential.BONE, Essential.MUSCLE,
            Essential.LUNGS);

    /** An installed implant chosen for removal. The item is kept so a changed body doesn't remove the wrong thing. */
    public record Mark(BodySlot slot, int index, Item item) {
        public static final Codec<Mark> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BodySlot.CODEC.fieldOf("slot").forGetter(Mark::slot),
                Codec.INT.fieldOf("index").forGetter(Mark::index),
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Mark::item)
        ).apply(instance, Mark::new));

        public boolean matches(CyberwareData data) {
            List<ItemStack> inSlot = data.get(slot);
            return index >= 0 && index < inSlot.size() && inSlot.get(index).is(item);
        }
    }

    public record Failure(ItemStack stack, InstallResult reason) {}

    /**
     * @param body the body after the operation
     * @param returned implants and body parts that come out
     * @param consumed how many items of each staged stack go in
     * @param failures staged implants that can't go in, and why
     * @param missing essential parts the body would be left without
     * @param stranded implants that would be left without the part they're mounted on, like claws without an arm;
     *                 they have to be marked for removal too, so nothing comes out by surprise
     */
    public record Outcome(CyberwareData body, List<ItemStack> returned, int[] consumed, List<Failure> failures,
                          List<Essential> missing, List<ItemStack> stranded, int humanity, boolean unpowered,
                          boolean changes) {
        public boolean fatal() {
            for (Essential essential : missing) {
                if (FATAL.contains(essential)) return true;
            }
            return false;
        }

        /** True if the chamber refuses to carry this out. */
        public boolean blocked() {
            return fatal() || !stranded.isEmpty();
        }
    }

    private SurgeryPlan() {}

    /** An operation in a Surgery Chamber: the implants go in as proper work, whoever put them in before. */
    public static Outcome simulate(CyberwareData current, List<Mark> marks, List<ItemStack> staged, int maxHumanity) {
        return simulate(current, marks, staged, maxHumanity, false);
    }

    /**
     * @param street true when a ripperdoc puts the implants in by hand, so they cost more humanity
     *     (see {@link ImplantItem#isStreetInstalled}); false for a Surgery Chamber
     */
    public static Outcome simulate(CyberwareData current, List<Mark> marks, List<ItemStack> staged, int maxHumanity, boolean street) {
        CyberwareData body = current.copy();
        List<ItemStack> returned = new ArrayList<>();
        boolean changes = false;

        // Take out what was marked, highest index first so the others don't shift.
        List<Mark> valid = new ArrayList<>();
        for (Mark mark : marks) {
            if (mark.matches(body)) valid.add(mark);
        }
        valid.sort(Comparator.comparing(Mark::slot).thenComparing(Mark::index, Comparator.reverseOrder()));
        for (Mark mark : valid) {
            returned.add(body.remove(mark.slot(), mark.index()));
            changes = true;
        }

        // Put in the new implants, one copy at a time.
        int[] consumed = new int[staged.size()];
        List<Failure> failures = new ArrayList<>();
        for (int i = 0; i < staged.size(); i++) {
            ItemStack stack = staged.get(i);
            // The neural core isn't installed like an implant: it starts the final surgery instead.
            if (stack.getItem() instanceof com.benjaamonti.ripperdoc.borg.NeuralCoreItem) continue;
            for (int n = 0; n < stack.getCount(); n++) {
                ItemStack single = street ? ImplantItem.streetInstalled(stack.copyWithCount(1))
                        : ImplantItem.chamberInstalled(stack.copyWithCount(1));
                InstallResult result = CyberwareManager.canInstall(body, single, true);
                if (result != InstallResult.SUCCESS) {
                    failures.add(new Failure(single, result));
                    break;
                }
                ImplantItem implant = (ImplantItem) single.getItem();
                if (implant.essential() != null) {
                    CyberwareData.Entry occupant = body.findEssential(implant.essential());
                    if (occupant != null) returned.add(body.remove(occupant.slot(), occupant.index()));
                }
                body.add(implant.slot(), single);
                consumed[i]++;
                changes = true;
            }
        }

        // Anything left without the implant it needs blocks the operation.
        List<ItemStack> stranded = new ArrayList<>();
        for (CyberwareData.Entry entry : body.entries()) {
            if (entry.stack().getItem() instanceof ImplantItem implant && !CyberwareManager.requirementsMet(body, implant)) {
                stranded.add(entry.stack());
            }
        }

        List<Essential> missing = new ArrayList<>();
        for (Essential essential : Essential.values()) {
            if (body.findEssential(essential) == null) missing.add(essential);
        }

        return new Outcome(body, returned, consumed, failures, missing, stranded, CyberwareManager.humanity(body, maxHumanity), unpowered(body),
                changes);
    }

    /** True if something needs power but nothing can make it, like the original's warning. */
    private static boolean unpowered(CyberwareData body) {
        boolean uses = false;
        boolean makes = false;
        for (CyberwareData.Entry entry : body.entries()) {
            if (!(entry.stack().getItem() instanceof ImplantItem implant)) continue;
            if (implant.energyUse() > 0) uses = true;
            if (implant.producesEnergy()) makes = true;
        }
        return uses && !makes;
    }
}
