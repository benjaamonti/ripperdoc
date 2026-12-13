package com.benjaamonti.ripperdoc.cyberware;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * How well a cyberlimb is built. Copper limbs are cheap and crude; iron ones are the standard;
 * titanium ones are stronger, faster, lightly armored and cost less humanity; iridium ones, made over
 * from titanium in the iridium forge, go further on every count.
 * Arm bonuses: attack damage and mining speed. Leg bonuses: movement speed and jump strength.
 */
public enum LimbTier {
    COPPER(30, 10, 0, 0, 0, 0, 0),
    IRON(25, 10, 0.5, 0.25, 0.05, 0.025, 0),
    TITANIUM(20, 10, 1.0, 0.5, 0.08, 0.05, 1),
    IRIDIUM(15, 10, 1.5, 0.75, 0.11, 0.075, 2);

    private final int humanity;
    private final int energyUse;
    private final double attackDamage;
    private final double miningSpeed;
    private final double speed;
    private final double jump;
    private final double armor;

    LimbTier(int humanity, int energyUse, double attackDamage, double miningSpeed, double speed, double jump, double armor) {
        this.humanity = humanity;
        this.energyUse = energyUse;
        this.attackDamage = attackDamage;
        this.miningSpeed = miningSpeed;
        this.speed = speed;
        this.jump = jump;
        this.armor = armor;
    }

    /** The build of a cyberlimb item, read from its id: copper_..., titanium_..., iridium_... or plain (iron). */
    public static LimbTier of(Item item) {
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        if (path.startsWith("copper_")) return COPPER;
        if (path.startsWith("titanium_")) return TITANIUM;
        if (path.startsWith("iridium_")) return IRIDIUM;
        return IRON;
    }

    public int humanity() { return humanity; }
    public int energyUse() { return energyUse; }
    /** Added attack damage, per arm. */
    public double attackDamage() { return attackDamage; }
    /** Mining speed, as a fraction of the base, per arm. */
    public double miningSpeed() { return miningSpeed; }
    /** Movement speed, as a fraction of the base, per leg. */
    public double speed() { return speed; }
    /** Added jump strength, per leg. */
    public double jump() { return jump; }
    /** Added armor points, per limb. */
    public double armor() { return armor; }
}
