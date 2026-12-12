package com.benjaamonti.ripperdoc.fabrication;

import com.benjaamonti.ripperdoc.Ripperdoc;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What each implant (and the katana and clothes) is made of, from the original Cyberware. The Engineering Table takes an implant
 * apart into these, and builds one from a blueprint and these.
 */
public final class Components {
    public static final String ACTUATOR = "actuator";
    public static final String BIOREACTOR = "bioreactor";
    public static final String TITANIUM_MESH = "titanium_mesh";
    public static final String CIRCUITRY = "solid_state_circuitry";
    public static final String CHROME_PLATING = "chrome_plating";
    public static final String FIBER_OPTICS = "fiber_optics";
    public static final String FULLERENE = "fullerene_microstructures";
    public static final String SYNTHETIC_NERVES = "synthetic_nerves";
    public static final String STORAGE_CELL = "storage_cell";
    public static final String MICROELECTRIC_CELLS = "microelectric_cells";

    public static final List<String> ALL = List.of(ACTUATOR, BIOREACTOR, TITANIUM_MESH, CIRCUITRY, CHROME_PLATING,
            FIBER_OPTICS, FULLERENE, SYNTHETIC_NERVES, STORAGE_CELL, MICROELECTRIC_CELLS);

    public record Part(String component, int count) {}

    private static final Map<String, List<Part>> RECIPES = new HashMap<>();

    static {
        String plating = CHROME_PLATING, fiber = FIBER_OPTICS, nerves = SYNTHETIC_NERVES, circuit = CIRCUITRY,
                material = FULLERENE, reactor = BIOREACTOR, storage = STORAGE_CELL, cell = MICROELECTRIC_CELLS,
                mesh = TITANIUM_MESH, actuator = ACTUATOR;

        add("cybereyes", plating, 1, fiber, 2, nerves, 2);
        add("low_light_vision", plating, 1, fiber, 2, nerves, 1);
        add("liquid_refraction_calibrator", fiber, 2, nerves, 1);
        add("hudjack", circuit, 1, fiber, 1, material, 1, nerves, 2);
        add("targeting_overlay", circuit, 2, fiber, 1, material, 1, nerves, 1);
        add("distance_enhancer", fiber, 2, nerves, 4);
        add("hudlens", circuit, 1, fiber, 1, material, 1, nerves, 2);

        add("cortical_stack", reactor, 2, nerves, 1, storage, 2);
        add("ender_jammer", mesh, 1, circuit, 1, fiber, 1, cell, 2);
        add("consciousness_transmitter", circuit, 1, material, 1, nerves, 3);
        add("neural_contextualizer", circuit, 1, material, 1, nerves, 3);
        add("threat_matrix", circuit, 3, fiber, 1, cell, 2);
        add("cranial_broadcaster", mesh, 1, circuit, 1, fiber, 1, cell, 1);

        add("cyberheart", actuator, 2, mesh, 1, nerves, 1);
        add("internal_defibrillator", actuator, 1, material, 2, cell, 2);
        add("platelet_dispatcher", actuator, 1, reactor, 2, storage, 1);
        add("stem_cell_synthesizer", reactor, 3, material, 1, nerves, 1);
        add("cardiovascular_coupler", reactor, 1, nerves, 1, cell, 2);

        add("compressed_oxygen", reactor, 2, storage, 2);
        add("hyperoxygenation_boost", reactor, 1, storage, 2, cell, 1);

        add("liver_filter", reactor, 3, storage, 2);
        add("metabolic_generator", reactor, 3, circuit, 1, cell, 1);
        add("internal_battery", reactor, 1, storage, 2, cell, 3);
        add("adrenaline_pump", actuator, 1, reactor, 2);
        add("ultradense_capacitor", material, 3, cell, 4);

        add("solarskin", reactor, 1, plating, 1, fiber, 2, cell, 1);
        add("subdermal_spikes", actuator, 1, mesh, 2, plating, 1, cell, 1);
        add("synthetic_skin", reactor, 1, plating, 3, fiber, 2);
        add("immunosuppressant", reactor, 3, mesh, 1, nerves, 1, storage, 1, cell, 1);

        add("wired_reflexes", circuit, 1, fiber, 1, nerves, 3);
        add("myomer_muscle", actuator, 3, mesh, 1, fiber, 2);

        add("bonelacing", reactor, 1, mesh, 2, material, 2);
        add("citrate_enhancement", reactor, 3, mesh, 2, storage, 2);
        add("marrow_battery", reactor, 2, storage, 2, cell, 1);

        for (String limb : List.of("cyberarm_left", "cyberarm_right", "cyberleg_left", "cyberleg_right")) {
            add(limb, actuator, 4, mesh, 2, plating, 2, fiber, 1, nerves, 1);
        }
        add("quickdraw_flywheels", actuator, 4, plating, 2);
        add("fine_manipulators", actuator, 4, circuit, 1, plating, 1);
        add("retractable_claws", actuator, 2, mesh, 2, plating, 1, material, 1, storage, 2);
        add("monowire", actuator, 2, fiber, 2, circuit, 1, plating, 1);
        add("reinforced_fist", actuator, 2, mesh, 1, plating, 1, material, 2);
        add("linear_actuators", actuator, 2, mesh, 2);
        add("fall_bracers", mesh, 3, plating, 1, fiber, 1);
        add("implanted_spurs", actuator, 1, mesh, 1, plating, 1);
        add("aquatic_propulsion", actuator, 2, mesh, 1, cell, 1);
        add("deployable_wheels", actuator, 2, cell, 2);

        add("katana", "minecraft:iron_ingot", 2, mesh, 1, plating, 1);
        add("trench_coat", mesh, 2, "minecraft:leather", 12, "minecraft:black_dye", 1);
        add("biker_jacket", mesh, 1, "minecraft:leather", 8, "minecraft:black_dye", 1);
        add("mirrorshades", "minecraft:black_stained_glass", 4, plating, 1);
        add("mirrorshades_round", "minecraft:black_stained_glass", 4, plating, 1);
    }

    private static void add(String implant, Object... parts) {
        List<Part> list = new ArrayList<>();
        for (int i = 0; i < parts.length; i += 2) list.add(new Part((String) parts[i], (Integer) parts[i + 1]));
        RECIPES.put(implant, List.copyOf(list));
    }

    private Components() {}

    /** The components an item is made of, or an empty list if it can't be taken apart. */
    public static List<ItemStack> of(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.getNamespace().equals(Ripperdoc.MOD_ID)) return List.of();
        List<Part> parts = RECIPES.get(id.getPath());
        if (parts == null) return List.of();
        List<ItemStack> stacks = new ArrayList<>(parts.size());
        for (Part part : parts) {
            ResourceLocation partId = part.component().contains(":")
                    ? ResourceLocation.parse(part.component()) : Ripperdoc.id(part.component());
            stacks.add(new ItemStack(BuiltInRegistries.ITEM.get(partId), part.count()));
        }
        return stacks;
    }

    public static boolean canDismantle(ItemStack stack) {
        return !of(stack.getItem()).isEmpty();
    }

    /** Every implant that has components, for the creative tab's blueprints. */
    public static List<ResourceLocation> implants() {
        List<ResourceLocation> ids = new ArrayList<>();
        for (String path : RECIPES.keySet()) ids.add(Ripperdoc.id(path));
        ids.sort(null);
        return ids;
    }
}
