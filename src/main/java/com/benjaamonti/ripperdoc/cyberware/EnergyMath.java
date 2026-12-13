package com.benjaamonti.ripperdoc.cyberware;

import java.util.List;

/**
 * One second of the body's power grid.
 * <p>
 * Producers add their output first. Then every implant that needs power is fed while
 * there is energy left, highest {@link ImplantStats#priority() priority} first and in
 * install order within a priority; the ones that don't fit stay unpowered.
 * Whatever remains is stored, up to the total capacity.
 */
public final class EnergyMath {
    private EnergyMath() {}

    public record Result(int stored, int capacity, int production, int demand, int consumption, boolean[] powered) {}

    public static Result tick(List<ImplantStats> implants, int stored, int baseCapacity) {
        int capacity = Math.max(0, baseCapacity);
        int production = 0;
        int demand = 0;
        for (ImplantStats stats : implants) {
            capacity += stats.energyCapacity();
            production += stats.energyProduction();
            demand += stats.energyUse();
        }

        long available = (long) Math.min(Math.max(stored, 0), capacity) + production;
        int consumption = 0;
        boolean[] powered = new boolean[implants.size()];
        for (int priority = ImplantStats.VITAL; priority >= ImplantStats.NORMAL; priority--) {
            for (int i = 0; i < implants.size(); i++) {
                ImplantStats stats = implants.get(i);
                if (stats.priority() != priority) continue;
                int use = stats.energyUse();
                if (use <= available) {
                    powered[i] = true;
                    available -= use;
                    consumption += use;
                }
            }
        }

        int newStored = (int) Math.min(available, capacity);
        return new Result(newStored, capacity, production, demand, consumption, powered);
    }
}
