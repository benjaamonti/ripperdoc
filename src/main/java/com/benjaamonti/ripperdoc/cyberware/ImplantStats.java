package com.benjaamonti.ripperdoc.cyberware;

/**
 * Numbers that describe one installed implant.
 *
 * @param humanityCost     humanity lost while the implant is installed
 * @param energyUse        energy consumed per second while active
 * @param energyProduction energy produced per second
 * @param energyCapacity   energy the implant can store
 * @param priority         when energy runs short, higher priorities are fed first
 *                         (see {@link #VITAL}, {@link #ESSENTIAL} and {@link #NORMAL})
 */
public record ImplantStats(int humanityCost, int energyUse, int energyProduction, int energyCapacity, int priority) {
    public static final ImplantStats NONE = new ImplantStats(0, 0, 0, 0);

    /** Ordinary implants, fed with whatever the body parts leave over. */
    public static final int NORMAL = 0;
    /** Body parts the player can't go without. */
    public static final int ESSENTIAL = 1;
    /** Body parts that kill the player the moment they lose power. */
    public static final int VITAL = 2;

    public ImplantStats {
        if (energyUse < 0 || energyProduction < 0 || energyCapacity < 0) {
            throw new IllegalArgumentException("Energy values can't be negative");
        }
    }

    public ImplantStats(int humanityCost, int energyUse, int energyProduction, int energyCapacity) {
        this(humanityCost, energyUse, energyProduction, energyCapacity, NORMAL);
    }
}
