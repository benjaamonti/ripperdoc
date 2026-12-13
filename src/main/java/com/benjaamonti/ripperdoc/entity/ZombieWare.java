package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Which implants a Cyberzombie can carry and how often, with the original's weights. */
public final class ZombieWare {
    private static final int RARE = 10, UNCOMMON = 25, COMMON = 50, VERY_COMMON = 100;

    private static final Map<String, Integer> WEIGHTS = new LinkedHashMap<>();
    /** How many implants a Cyberzombie gets: {weight, count}. */
    private static final int[][] COUNTS = {{50, 4}, {25, 3}, {25, 5}, {15, 6}, {5, 10}};
    public static final int BRUTE_EXTRA = 2;

    static {
        w(UNCOMMON, "cybereyes", "low_light_vision", "liquid_refraction_calibrator", "hudjack", "targeting_overlay", "distance_enhancer",
                "navigation_chip", "trajectory_calculator", "biomonitor");
        w(VERY_COMMON, "hudlens");
        w(RARE, "cortical_stack");
        w(UNCOMMON, "ender_jammer", "consciousness_transmitter", "threat_matrix", "cranial_broadcaster", "firewall");
        w(RARE, "military_ice");
        w(COMMON, "neural_contextualizer", "cyberheart", "internal_defibrillator", "hyperoxygenation_boost", "metabolic_generator");
        w(RARE, "ultradense_capacitor");
        w(UNCOMMON, "platelet_dispatcher", "stem_cell_synthesizer", "compressed_oxygen", "liver_filter", "adrenaline_pump");
        w(VERY_COMMON, "cardiovascular_coupler", "internal_battery", "solarskin");
        w(UNCOMMON, "subdermal_spikes", "synthetic_skin", "wired_reflexes", "bonelacing", "marrow_battery",
                "implanted_spurs", "deployable_wheels", "linear_frame");
        w(RARE, "immunosuppressant", "myomer_muscle", "citrate_enhancement", "quickdraw_flywheels", "fine_manipulators",
                "retractable_claws", "monowire", "arm_cannon", "arm_machine_gun", "reinforced_fist", "linear_actuators", "fall_bracers", "aquatic_propulsion",
                "flexible_titanium_skeleton", "titanium_skull", "drill_fist", "firestarter", "pneumatic_wrist", "ripper_claw",
                "arc_cannon", "heavy_knuckles", "copper_mantis_blade", "iron_mantis_blade", "titanium_mantis_blade", "metal_detector",
                "ocelot_paws", "neural_processor", "kerenzikov", "berserk", "eye_of_defender", "idem");
        w(UNCOMMON, "ramdeck", "arterial_turbine", "subdermal_armor", "emp_threading", "reinforced_tendons", "ballistic_gel");
        w(RARE, "synthetic_chromatophores", "interchangeable_faceplate", "isothermal_plating", "synthetic_setules", "metal_plating");
    }

    private static void w(int weight, String... ids) {
        for (String id : ids) WEIGHTS.put(id, weight);
    }

    private ZombieWare() {}

    public static int rollCount(RandomSource random, boolean brute) {
        int total = 0;
        for (int[] entry : COUNTS) total += entry[0];
        int pick = random.nextInt(total);
        int count = COUNTS[COUNTS.length - 1][1];
        for (int[] entry : COUNTS) {
            if (pick < entry[0]) {
                count = entry[1];
                break;
            }
            pick -= entry[0];
        }
        return brute ? count + BRUTE_EXTRA : count;
    }

    private static ImplantItem pick(RandomSource random) {
        int total = WEIGHTS.values().stream().mapToInt(Integer::intValue).sum();
        int roll = random.nextInt(total);
        for (Map.Entry<String, Integer> entry : WEIGHTS.entrySet()) {
            roll -= entry.getValue();
            if (roll < 0) return implant(Ripperdoc.id(entry.getKey()));
        }
        return null;
    }

    private static ImplantItem implant(ResourceLocation id) {
        Item item = BuiltInRegistries.ITEM.get(id);
        return item instanceof ImplantItem implant ? implant : null;
    }

    private static boolean has(List<ItemStack> list, Item item) {
        return list.stream().anyMatch(stack -> stack.is(item));
    }

    /** Incompatibility can be listed on either of the two implants. */
    private static boolean clashes(List<ItemStack> installed, ImplantItem implant) {
        if (implant.incompatible().stream().anyMatch(id -> has(installed, BuiltInRegistries.ITEM.get(id)))) return true;
        ResourceLocation self = BuiltInRegistries.ITEM.getKey(implant);
        return installed.stream().anyMatch(stack -> stack.getItem() instanceof ImplantItem other && other.incompatible().contains(self));
    }

    /**
     * Rolls a set of different implants, adding whatever each one needs (a cyberarm for claws, say)
     * and skipping ones that clash with what's already there.
     */
    public static List<ItemStack> roll(RandomSource random, int count) {
        List<ItemStack> installed = new ArrayList<>();
        for (int n = 0; n < count; n++) {
            for (int tries = 0; tries < 10; tries++) {
                ImplantItem implant = pick(random);
                if (implant == null || has(installed, implant)) continue;
                if (clashes(installed, implant)) continue;
                for (List<ResourceLocation> group : implant.requires()) {
                    if (group.stream().noneMatch(id -> has(installed, BuiltInRegistries.ITEM.get(id)))) {
                        ImplantItem needed = implant(group.get(0));
                        if (needed != null) installed.add(new ItemStack(needed));
                    }
                }
                installed.add(new ItemStack(implant));
                break;
            }
        }
        return installed;
    }
}
