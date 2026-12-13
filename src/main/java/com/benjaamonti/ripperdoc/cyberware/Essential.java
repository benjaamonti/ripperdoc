package com.benjaamonti.ripperdoc.cyberware;

import net.minecraft.network.chat.Component;

/**
 * Body parts a person can't go without. Every player starts with the natural version of each;
 * cyberware can replace them, but the body needs exactly one of each.
 */
public enum Essential {
    EYES(BodySlot.EYES, "eyes"),
    BRAIN(BodySlot.BRAIN, "brain"),
    HEART(BodySlot.HEART, "heart"),
    LUNGS(BodySlot.LUNGS, "lungs"),
    ORGANS(BodySlot.ORGANS, "organs"),
    SKIN(BodySlot.SKIN, "skin"),
    MUSCLE(BodySlot.MUSCLE, "muscle"),
    BONE(BodySlot.BONE, "bone"),
    LEFT_ARM(BodySlot.ARM, "left_arm"),
    RIGHT_ARM(BodySlot.ARM, "right_arm"),
    LEFT_LEG(BodySlot.LEG, "left_leg"),
    RIGHT_LEG(BodySlot.LEG, "right_leg");

    private final BodySlot slot;
    private final String name;

    Essential(BodySlot slot, String name) {
        this.slot = slot;
        this.name = name;
    }

    public BodySlot slot() {
        return slot;
    }

    /** True for the arms and legs, the parts a cyberlimb takes the place of. */
    public boolean isLimb() {
        return slot == BodySlot.ARM || slot == BodySlot.LEG;
    }

    public String id() {
        return name;
    }

    public Component displayName() {
        return Component.translatable("ripperdoc.essential." + name);
    }
}
