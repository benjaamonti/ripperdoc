package com.benjaamonti.ripperdoc.cyberware;

/** The numbers behind the vanilla-style HUD rows: how many hearts are chrome and how full the energy icons are. */
public final class VitalsMath {
    /** Ten icons in a row, each split in two halves, as vanilla's food row. */
    public static final int ROW_UNITS = 20;

    private VitalsMath() {}

    /**
     * How many of the health hearts, counted from the first, have turned to chrome. They follow the humanity lost,
     * one whole heart at a time, so at zero humanity (or below) and for a full borg every heart is chrome.
     */
    public static int cyberHearts(int humanity, int maxHumanity, int hearts, boolean borg) {
        if (hearts <= 0) return 0;
        if (borg) return hearts;
        if (maxHumanity <= 0) return 0;
        long lost = Math.max(0, Math.min(maxHumanity, (long) maxHumanity - humanity));
        return (int) (hearts * lost / maxHumanity);
    }

    /** Stored energy as half icons out of {@link #ROW_UNITS}. Any charge at all shows at least half an icon. */
    public static int charge(long stored, long capacity) {
        if (capacity <= 0 || stored <= 0) return 0;
        long units = (stored * ROW_UNITS + capacity - 1) / capacity;
        return (int) Math.min(ROW_UNITS, units);
    }
}
