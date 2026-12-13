package com.benjaamonti.ripperdoc;

import com.benjaamonti.ripperdoc.client.HudLayout;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings that only change how things look on this computer. */
public final class RipperdocClientConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue SANDEVISTAN_TRAILS;
    public static final ModConfigSpec.BooleanValue SANDEVISTAN_SCREEN_EFFECT;
    private static final Map<HudLayout.Element, HudValues> HUD = new EnumMap<>(HudLayout.Element.class);

    /** The saved place of one HUD piece. */
    public record HudValues(ModConfigSpec.BooleanValue shown, ModConfigSpec.EnumValue<HudLayout.Anchor> anchor,
                            ModConfigSpec.IntValue x, ModConfigSpec.IntValue y) {}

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

        builder.comment("Where the HUD pieces sit. Easier to change in game: open the HUD editor from this mod's",
                "config screen (Mods, then Ripperdoc, then Config) or with its key, which starts unbound.").push("hud");
        for (HudLayout.Element element : HudLayout.Element.values()) {
            builder.push(element.key);
            HUD.put(element, new HudValues(
                    builder.comment("Show this piece.").define("shown", true),
                    builder.comment("The point of the screen it is tied to.").defineEnum("anchor", element.defaultAnchor),
                    builder.comment("Sideways offset from that point, in GUI pixels.").defineInRange("x", element.defaultX, -4000, 4000),
                    builder.comment("Up and down offset from that point, in GUI pixels.").defineInRange("y", element.defaultY, -4000, 4000)));
            builder.pop();
        }
        builder.pop();
        SPEC = builder.build();
    }

    private RipperdocClientConfig() {}

    public static int trails() {
        return SPEC.isLoaded() ? SANDEVISTAN_TRAILS.getAsInt() : SANDEVISTAN_TRAILS.getDefault();
    }

    public static HudLayout.Placement hud(HudLayout.Element element) {
        if (!SPEC.isLoaded()) return element.defaults();
        HudValues values = HUD.get(element);
        return new HudLayout.Placement(values.shown().getAsBoolean(), values.anchor().get(),
                values.x().getAsInt(), values.y().getAsInt());
    }

    public static void saveHud(Map<HudLayout.Element, HudLayout.Placement> placements) {
        if (!SPEC.isLoaded()) return;
        placements.forEach((element, placement) -> {
            HudValues values = HUD.get(element);
            values.shown().set(placement.shown());
            values.anchor().set(placement.anchor());
            values.x().set(placement.x());
            values.y().set(placement.y());
        });
        SPEC.save();
    }

    public static boolean screenEffect() {
        return SPEC.isLoaded() ? SANDEVISTAN_SCREEN_EFFECT.getAsBoolean() : SANDEVISTAN_SCREEN_EFFECT.getDefault();
    }
}
