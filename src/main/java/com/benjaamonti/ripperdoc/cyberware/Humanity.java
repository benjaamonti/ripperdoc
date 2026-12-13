package com.benjaamonti.ripperdoc.cyberware;

import java.util.List;

/**
 * Humanity is how much chrome a mind can take. Every implant costs some, and once it
 * drops low enough the user slides into cyberpsychosis.
 */
public final class Humanity {
    private Humanity() {}

    /**
     * Maximum humanity: the server's base plus what engrams added, never past the cap
     * (unless the base itself is higher).
     */
    public static int max(int base, int cap, int bonus) {
        return Math.max(base, Math.min(base + bonus, cap));
    }

    /** How much of an engram's humanity still fits under the cap. */
    public static int engramRoom(int base, int cap, int bonus) {
        return Math.max(0, cap - max(base, cap, bonus));
    }

    public static int compute(int maxHumanity, List<ImplantStats> implants) {
        int humanity = maxHumanity;
        for (ImplantStats stats : implants) {
            humanity -= stats.humanityCost();
        }
        return humanity;
    }

    /**
     * @return 0 when stable, otherwise the cyberpsychosis level (1 to 3)
     */
    public static int psychosisLevel(int humanity, int level1Below, int level2Below, int level3Below) {
        if (humanity < level3Below) return 3;
        if (humanity < level2Below) return 2;
        if (humanity < level1Below) return 1;
        return 0;
    }
}
