package com.benjaamonti.ripperdoc;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings that only change how things look on this computer. */
public final class RipperdocClientConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue SANDEVISTAN_TRAILS;
    public static final ModConfigSpec.BooleanValue SANDEVISTAN_SCREEN_EFFECT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("How the Sandevistan looks.").push("sandevistan");
        SANDEVISTAN_TRAILS = builder
                .comment("Most afterimages a Sandevistan user leaves behind. Fewer are drawn when the frame rate drops,",
                        "and none below 20 frames a second. 0 turns them off.")
                .defineInRange("maxTrails", 8, 0, 16);
        SANDEVISTAN_SCREEN_EFFECT = builder
                .comment("Tints the edges of your screen while your own Sandevistan runs.")
                .define("screenEffect", true);
        builder.pop();
        SPEC = builder.build();
    }

    private RipperdocClientConfig() {}

    public static int trails() {
        return SPEC.isLoaded() ? SANDEVISTAN_TRAILS.getAsInt() : SANDEVISTAN_TRAILS.getDefault();
    }

    public static boolean screenEffect() {
        return SPEC.isLoaded() ? SANDEVISTAN_SCREEN_EFFECT.getAsBoolean() : SANDEVISTAN_SCREEN_EFFECT.getDefault();
    }
}
