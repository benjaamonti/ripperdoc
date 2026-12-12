package com.benjaamonti.ripperdoc.cyberware;

/**
 * Numbers that describe one installed implant.
 *
 * @param humanityCost     humanity lost while the implant is installed
 * @param energyUse        energy consumed per second while active
 * @param energyProduction energy produced per second
 * @param energyCapacity   energy the implant can store
 */
public record ImplantStats(int humanityCost, int energyUse, int energyProduction, int energyCapacity) {
    public static final ImplantStats NONE = new ImplantStats(0, 0, 0, 0);

    public ImplantStats {
        if (energyUse < 0 || energyProduction < 0 || energyCapacity < 0) {
            throw new IllegalArgumentException("Energy values can't be negative");
        }
    }

    public boolean needsPower() {
        return energyUse > 0;
    }
}
