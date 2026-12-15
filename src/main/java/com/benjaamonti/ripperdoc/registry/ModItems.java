package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.LimbTier;
import com.benjaamonti.ripperdoc.fabrication.BlueprintItem;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.implant.ImplantTickers;
import com.benjaamonti.ripperdoc.item.ExperienceCapsuleItem;
import com.benjaamonti.ripperdoc.item.FieldManualItem;
import com.benjaamonti.ripperdoc.item.KatanaItem;
import com.benjaamonti.ripperdoc.item.MemoryEngramItem;
import com.benjaamonti.ripperdoc.item.NeuropozyneItem;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.DyedItemColor;
//? if >=26.3 {
/*import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
*///?} else {
import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
//?}
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Every item in the mod. Implant numbers (humanity, energy, limits) follow the original Cyberware.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Ripperdoc.MOD_ID);

    // Ids used for requirements and incompatibilities, so items can refer to ones registered later.
    private static final ResourceLocation CYBEREYES_ID = Ripperdoc.id("cybereyes");
    private static final ResourceLocation HUDJACK_ID = Ripperdoc.id("hudjack");
    private static final ResourceLocation MONOVISION_ID = Ripperdoc.id("monovision");
    /** Every set of replacement eyes: plain cybereyes, monovision and the four multioptics. */
    private static final ResourceLocation[] CYBEREYE_IDS = {
            CYBEREYES_ID, MONOVISION_ID, Ripperdoc.id("multioptics_1"), Ripperdoc.id("multioptics_2"),
            Ripperdoc.id("multioptics_3"), Ripperdoc.id("multioptics_4")};
    private static final ResourceLocation CYBERHEART_ID = Ripperdoc.id("cyberheart");
    private static final ResourceLocation CORTICAL_STACK_ID = Ripperdoc.id("cortical_stack");
    private static final ResourceLocation CONSCIOUSNESS_TRANSMITTER_ID = Ripperdoc.id("consciousness_transmitter");
    private static final ResourceLocation FIREWALL_ID = Ripperdoc.id("firewall");
    private static final ResourceLocation MILITARY_ICE_ID = Ripperdoc.id("military_ice");
    private static final ResourceLocation BLACK_ICE_ID = Ripperdoc.id("black_ice");
    private static final ResourceLocation CYBERDECK_ID = Ripperdoc.id("cyberdeck");
    private static final ResourceLocation KERENZIKOV_ID = Ripperdoc.id("kerenzikov");
    private static final ResourceLocation BERSERK_ID = Ripperdoc.id("berserk");
    private static final ResourceLocation SANDEVISTAN_ID = Ripperdoc.id("sandevistan");
    private static final ResourceLocation MYOMER_MUSCLE_ID = Ripperdoc.id("myomer_muscle");
    private static final ResourceLocation INTERNAL_BATTERY_ID = Ripperdoc.id("internal_battery");
    private static final ResourceLocation ULTRADENSE_CAPACITOR_ID = Ripperdoc.id("ultradense_capacitor");
    private static final ResourceLocation BONELACING_ID = Ripperdoc.id("bonelacing");
    private static final ResourceLocation CITRATE_ENHANCEMENT_ID = Ripperdoc.id("citrate_enhancement");
    private static final ResourceLocation MARROW_BATTERY_ID = Ripperdoc.id("marrow_battery");
    private static final ResourceLocation METABOLIC_GENERATOR_ID = Ripperdoc.id("metabolic_generator");
    private static final ResourceLocation ARTERIAL_TURBINE_ID = Ripperdoc.id("arterial_turbine");
    private static final ResourceLocation[] CYBERARM_IDS = limbIds("cyberarm");
    private static final ResourceLocation[] CYBERLEG_IDS = limbIds("cyberleg");

    static {
        ImplantItem.nameRequirementGroup("ripperdoc.tooltip.any_cybereyes", CYBEREYE_IDS);
        ImplantItem.nameRequirementGroup("ripperdoc.tooltip.any_cyberarm", CYBERARM_IDS);
        ImplantItem.nameRequirementGroup("ripperdoc.tooltip.any_cyberleg", CYBERLEG_IDS);
    }

    private static final ResourceLocation LINEAR_FRAME_ID = Ripperdoc.id("linear_frame");
    private static final ResourceLocation FLEXIBLE_SKELETON_ID = Ripperdoc.id("flexible_titanium_skeleton");
    private static final ResourceLocation FLEXIBLE_IRIDIUM_SKELETON_ID = Ripperdoc.id("flexible_iridium_skeleton");
    private static final ResourceLocation TITANIUM_SKULL_ID = Ripperdoc.id("titanium_skull");
    private static final ResourceLocation IRIDIUM_SKULL_ID = Ripperdoc.id("iridium_skull");
    private static final ResourceLocation FINE_MANIPULATORS_ID = Ripperdoc.id("fine_manipulators");
    private static final ResourceLocation RETRACTABLE_CLAWS_ID = Ripperdoc.id("retractable_claws");
    private static final ResourceLocation REINFORCED_FIST_ID = Ripperdoc.id("reinforced_fist");
    private static final ResourceLocation ARM_CANNON_ID = Ripperdoc.id("arm_cannon");
    private static final ResourceLocation ARC_CANNON_ID = Ripperdoc.id("arc_cannon");
    /**
     * Everything that takes over the main hand: only one of them fits. Each item lists the others,
     * and the check runs both ways, so listing them once per item is enough.
     */
    private static final ResourceLocation[] HAND_TOOL_IDS = {
            FINE_MANIPULATORS_ID, RETRACTABLE_CLAWS_ID, REINFORCED_FIST_ID, Ripperdoc.id("drill_fist"),
            Ripperdoc.id("ripper_claw"), Ripperdoc.id("heavy_knuckles"), Ripperdoc.id("copper_mantis_blade"),
            Ripperdoc.id("iron_mantis_blade"), Ripperdoc.id("titanium_mantis_blade"), Ripperdoc.id("iridium_mantis_blade")};

    // ---- Materials and consumables ----

    public static final DeferredItem<Item> RAW_TITANIUM = ITEMS.registerSimpleItem("raw_titanium");
    public static final DeferredItem<Item> TITANIUM_INGOT = ITEMS.registerSimpleItem("titanium_ingot");
    /** Ammo for the arm cannon: a guided rocket that blows up on impact. */
    public static final DeferredItem<Item> MISSILE = item("missile", Item::new, p -> p.stacksTo(16));
    /** Ammo for the arm machine gun: a small rocket with a small blast. */
    public static final DeferredItem<Item> MINI_MISSILE = ITEMS.registerSimpleItem("mini_missile");
    /** What iridium ore smelts into. Four of it and four titanium ingots make an iridium ingot. */
    public static final DeferredItem<Item> IRIDIUM_SCRAP = item("iridium_scrap", Item::new, p -> p.fireResistant());
    /** The metal of the last upgrade: titanium parts made over in it never wear. */
    public static final DeferredItem<Item> IRIDIUM_INGOT = item("iridium_ingot", Item::new,
            p -> p.fireResistant().rarity(Rarity.UNCOMMON));
    /** Fuel for the internal reactor: one cell keeps it running for an hour. */
    public static final DeferredItem<com.benjaamonti.ripperdoc.item.IridiumFuelCellItem> IRIDIUM_FUEL_CELL = item("iridium_fuel_cell",
            com.benjaamonti.ripperdoc.item.IridiumFuelCellItem::new, p -> p.stacksTo(16).fireResistant().rarity(Rarity.UNCOMMON));
    /** A cheap redstone cell that empties straight into the battery. */
    public static final DeferredItem<com.benjaamonti.ripperdoc.item.ChargeCapsuleItem> CHARGE_CAPSULE = item("charge_capsule",
            com.benjaamonti.ripperdoc.item.ChargeCapsuleItem::new, p -> p);
    /** Scrap from the Scrapper, the only thing ripperdocs take as payment. The commonest kind. */
    public static final DeferredItem<com.benjaamonti.ripperdoc.item.ScrapItem> BROKEN_CHIP = item("broken_chip",
            com.benjaamonti.ripperdoc.item.ScrapItem::new, p -> p);
    /** Scrap from mid-range implants. */
    public static final DeferredItem<com.benjaamonti.ripperdoc.item.ScrapItem> BURNT_CIRCUIT = item("burnt_circuit",
            com.benjaamonti.ripperdoc.item.ScrapItem::new, p -> p);
    /** Scrap from the best implants, titanium and iridium work: what the expensive parts cost. */
    public static final DeferredItem<com.benjaamonti.ripperdoc.item.ScrapItem> DAMAGED_CORE = item("damaged_core",
            com.benjaamonti.ripperdoc.item.ScrapItem::new, p -> p.rarity(Rarity.UNCOMMON));
    /** A cyberpsycho's neural core. Staged in a Surgery Chamber, it starts the conversion to full borg. */
    public static final DeferredItem<com.benjaamonti.ripperdoc.borg.NeuralCoreItem> NEURAL_CORE = item("neural_core",
            com.benjaamonti.ripperdoc.borg.NeuralCoreItem::new, p -> p.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    /** Only the icon of the Ripperdoc creative tab: it has no recipe and is left out of the tab itself. */
    public static final DeferredItem<Item> TAB_ICON = ITEMS.registerSimpleItem("tab_icon");

    // ---- Fabrication ----

    public static final DeferredItem<BlueprintItem> BLUEPRINT = item("blueprint", BlueprintItem::new, p -> p.stacksTo(1));

    static {
        for (String component : Components.ALL) ITEMS.registerSimpleItem(component);
    }

    /** Holds off cyberware rejection for a while. */
    public static final DeferredItem<NeuropozyneItem> NEUROPOZYNE = item("neuropozyne", NeuropozyneItem::new, p -> p.stacksTo(16));

    /** The in-game guide. */
    public static final DeferredItem<FieldManualItem> FIELD_MANUAL = item("field_manual", FieldManualItem::new, p -> p.stacksTo(1));

    // ---- Pet implants ----

    public static final DeferredItem<com.benjaamonti.ripperdoc.pet.PetImplantItem> PET_ARMOR_PLATING = petImplant(com.benjaamonti.ripperdoc.pet.PetImplant.ARMOR_PLATING);
    public static final DeferredItem<com.benjaamonti.ripperdoc.pet.PetImplantItem> PET_TITANIUM_JAW = petImplant(com.benjaamonti.ripperdoc.pet.PetImplant.TITANIUM_JAW);
    public static final DeferredItem<com.benjaamonti.ripperdoc.pet.PetImplantItem> PET_LEG_SERVOS = petImplant(com.benjaamonti.ripperdoc.pet.PetImplant.LEG_SERVOS);
    public static final DeferredItem<com.benjaamonti.ripperdoc.pet.PetImplantItem> PET_NANITE_REGENERATOR = petImplant(com.benjaamonti.ripperdoc.pet.PetImplant.NANITE_REGENERATOR);

    private static DeferredItem<com.benjaamonti.ripperdoc.pet.PetImplantItem> petImplant(com.benjaamonti.ripperdoc.pet.PetImplant implant) {
        return item(implant.itemName(), p -> new com.benjaamonti.ripperdoc.pet.PetImplantItem(implant, p), p -> p.stacksTo(16));
    }

    /** Raises maximum humanity for good. Only found in rare chests and on bosses. */
    public static final DeferredItem<MemoryEngramItem> MEMORY_ENGRAM = item("memory_engram", MemoryEngramItem::new, p -> p.stacksTo(16).rarity(Rarity.EPIC));

    /** Experience saved by a cortical stack when its owner died. */
    public static final DeferredItem<ExperienceCapsuleItem> EXPERIENCE_CAPSULE = item("experience_capsule", ExperienceCapsuleItem::new, p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));

    // ---- Gear ----

    public static final int TRENCH_COAT_COLOR = 0x333333;

    public static final DeferredItem<KatanaItem> KATANA = item("katana", KatanaItem::new, p -> p);

    public static final DeferredItem<Item> MIRRORSHADES = clothing("mirrorshades", ModArmorMaterials.MIRRORSHADES, EquipmentSlot.HEAD, UnaryOperator.identity());
    public static final DeferredItem<Item> MIRRORSHADES_ROUND = clothing("mirrorshades_round", ModArmorMaterials.MIRRORSHADES_ROUND, EquipmentSlot.HEAD, UnaryOperator.identity());
    public static final DeferredItem<Item> BIKER_JACKET = clothing("biker_jacket", ModArmorMaterials.BIKER_JACKET, EquipmentSlot.CHEST, UnaryOperator.identity());
    /** Dyeable; dark grey until it's dyed. */
    public static final DeferredItem<Item> TRENCH_COAT = clothing("trench_coat", ModArmorMaterials.TRENCH_COAT, EquipmentSlot.CHEST,
            //? if >=26.3 {
            /*p -> p.component(DataComponents.DYED_COLOR, new DyedItemColor(TRENCH_COAT_COLOR)));
            *///?} else {
            p -> p.component(DataComponents.DYED_COLOR, new DyedItemColor(TRENCH_COAT_COLOR, true)));
            //?}

    public static final DeferredItem<Item> CYBERZOMBIE_SPAWN_EGG = spawnEgg("cyberzombie_spawn_egg", ModEntities.CYBERZOMBIE, 0x6B6B6B, 0x799C65);
    public static final DeferredItem<Item> CYBER_SKELETON_SPAWN_EGG = spawnEgg("cyber_skeleton_spawn_egg", ModEntities.CYBER_SKELETON, 0xC1C1C1, 0xC8202C);
    public static final DeferredItem<Item> EMP_CREEPER_SPAWN_EGG = spawnEgg("emp_creeper_spawn_egg", ModEntities.EMP_CREEPER, 0x0DA70B, 0x2EC8E6);
    public static final DeferredItem<Item> ELITE_PIGLIN_BRUTE_SPAWN_EGG = spawnEgg("elite_piglin_brute_spawn_egg", ModEntities.ELITE_PIGLIN_BRUTE, 0x592A10, 0x9AA2B4);
    public static final DeferredItem<Item> CHROMED_WARDEN_SPAWN_EGG = spawnEgg("chromed_warden_spawn_egg", ModEntities.CHROMED_WARDEN, 0x0F4649, 0xB8C2D2);
    public static final DeferredItem<Item> CYBERPSYCHO_SPAWN_EGG = spawnEgg("cyberpsycho_spawn_egg", ModEntities.CYBERPSYCHO, 0x24242A, 0xE0303A);
    public static final DeferredItem<Item> CYBER_HUSK_SPAWN_EGG = spawnEgg("cyber_husk_spawn_egg", ModEntities.CYBER_HUSK, 0x797061, 0x2EC8E6);
    public static final DeferredItem<Item> CYBER_DROWNED_SPAWN_EGG = spawnEgg("cyber_drowned_spawn_egg", ModEntities.CYBER_DROWNED, 0x8FF1D7, 0x9AA2B4);
    public static final DeferredItem<Item> CHROMED_WITHER_SKELETON_SPAWN_EGG = spawnEgg("chromed_wither_skeleton_spawn_egg", ModEntities.CHROMED_WITHER_SKELETON, 0x141414, 0xB8C2D2);
    public static final DeferredItem<Item> BIOHACKER_WITCH_SPAWN_EGG = spawnEgg("biohacker_witch_spawn_egg", ModEntities.BIOHACKER_WITCH, 0x340000, 0x51A03E);
    public static final DeferredItem<Item> MANTIS_VINDICATOR_SPAWN_EGG = spawnEgg("mantis_vindicator_spawn_egg", ModEntities.MANTIS_VINDICATOR, 0x959B9B, 0xC8202C);
    public static final DeferredItem<Item> NETRUNNER_EVOKER_SPAWN_EGG = spawnEgg("netrunner_evoker_spawn_egg", ModEntities.NETRUNNER_EVOKER, 0x959B9B, 0x2EC4DE);
    public static final DeferredItem<Item> DRONE_VEX_SPAWN_EGG = spawnEgg("drone_vex_spawn_egg", ModEntities.DRONE_VEX, 0x7A90A4, 0x2EC8E6);
    public static final DeferredItem<Item> CHROMED_HOGLIN_SPAWN_EGG = spawnEgg("chromed_hoglin_spawn_egg", ModEntities.CHROMED_HOGLIN, 0xC66E55, 0x9AA2B4);
    public static final DeferredItem<Item> CHROMED_ZOGLIN_SPAWN_EGG = spawnEgg("chromed_zoglin_spawn_egg", ModEntities.CHROMED_ZOGLIN, 0xC66E55, 0xC8202C);
    public static final DeferredItem<Item> SCRAP_PIGLIN_SPAWN_EGG = spawnEgg("scrap_piglin_spawn_egg", ModEntities.SCRAP_PIGLIN, 0x995F40, 0x9AA2B4);
    public static final DeferredItem<Item> CHROMED_ZOMBIFIED_PIGLIN_SPAWN_EGG = spawnEgg("chromed_zombified_piglin_spawn_egg", ModEntities.CHROMED_ZOMBIFIED_PIGLIN, 0xEA9393, 0xB87333);
    public static final DeferredItem<Item> CHROMED_POLAR_BEAR_SPAWN_EGG = spawnEgg("chromed_polar_bear_spawn_egg", ModEntities.CHROMED_POLAR_BEAR, 0xEEEEDE, 0x2EC8E6);
    public static final DeferredItem<Item> IRIDIUM_GOLEM_SPAWN_EGG = spawnEgg("iridium_golem_spawn_egg", ModEntities.IRIDIUM_GOLEM, 0xDBCDC1, 0x8E9BB5);
    public static final DeferredItem<Item> RIPPERDOC_SPAWN_EGG = spawnEgg("ripperdoc_spawn_egg", ModEntities.RIPPERDOC, 0xD8DEE4, 0x2EC4DE);

    /** The clothes, which other code treats like armor. */
    public static boolean isClothing(Item item) {
        return item == MIRRORSHADES.get() || item == MIRRORSHADES_ROUND.get() || item == BIKER_JACKET.get() || item == TRENCH_COAT.get();
    }

    //? if >=26.3 {
    /*private static DeferredItem<Item> clothing(String name, ArmorMaterial material, EquipmentSlot slot,
                                               UnaryOperator<Item.Properties> extra) {
        ArmorType type = java.util.Arrays.stream(ArmorType.values()).filter(t -> t.getSlot() == slot).findFirst().orElseThrow();
        return item(name, Item::new, p -> extra.apply(p.humanoidArmor(material, type)));
    }

    // Spawn eggs are drawn from their own textures here; the colors only apply to the older versions.
    private static DeferredItem<Item> spawnEgg(String name, Supplier<? extends EntityType<? extends Mob>> type, int base, int spots) {
        return item(name, SpawnEggItem::new, p -> p.spawnEgg(type.get()));
    }
    *///?} else {
    private static DeferredItem<Item> clothing(String name, Holder<ArmorMaterial> material, EquipmentSlot slot,
                                               UnaryOperator<Item.Properties> extra) {
        ArmorItem.Type type = java.util.Arrays.stream(ArmorItem.Type.values()).filter(t -> t.getSlot() == slot).findFirst().orElseThrow();
        return item(name, p -> new ArmorItem(material, type, p),
                p -> extra.apply(p.durability(type.getDurability(ModArmorMaterials.DURABILITY))));
    }

    private static DeferredItem<Item> spawnEgg(String name, Supplier<? extends EntityType<? extends Mob>> type, int base, int spots) {
        return ITEMS.register(name, () -> new DeferredSpawnEggItem(type, base, spots, new Item.Properties()));
    }
    //?}

    // ---- Natural body parts ----

    private static final Map<Essential, DeferredItem<ImplantItem>> NATURAL_PARTS = new EnumMap<>(Essential.class);

    static {
        for (Essential essential : Essential.values()) {
            String name = essential == Essential.ORGANS ? "human_stomach" : "human_" + essential.id();
            NATURAL_PARTS.put(essential, item(name,
                    p -> ImplantItem.builder(essential.slot()).natural().essential(essential).build(p), p -> p.stacksTo(1)));
        }
    }

    /** The body part a player is born with for the given role. */
    public static ImplantItem naturalPart(Essential essential) {
        return NATURAL_PARTS.get(essential).get();
    }

    // ---- Eyes ----

    /** Replacement eyes: immune to blindness, and the base for every cybereye upgrade. */
    public static final DeferredItem<ImplantItem> CYBEREYES = implant("cybereyes", BodySlot.EYES, b -> b
            .essential(Essential.EYES)
            .humanity(8)
            .energyUse(1)
            .onSecond(ImplantTickers::cybereyes));

    public static final DeferredItem<ImplantItem> LOW_LIGHT_VISION = implant("low_light_vision", BodySlot.EYES, b -> b
            .humanity(2)
            .toggleable()
            .requiresAnyOf(CYBEREYE_IDS)
            .onSecond(ImplantTickers::nightVision));

    public static final DeferredItem<ImplantItem> LIQUID_REFRACTION_CALIBRATOR = implant("liquid_refraction_calibrator", BodySlot.EYES, b -> b
            .humanity(2)
            .requiresAnyOf(CYBEREYE_IDS));

    /** Shows power and implant info on screen, and lets other implants draw on it. */
    public static final DeferredItem<ImplantItem> HUDJACK = implant("hudjack", BodySlot.EYES, b -> b
            .humanity(1)
            .requiresAnyOf(CYBEREYE_IDS)
            .incompatibleWith(MONOVISION_ID));

    public static final DeferredItem<ImplantItem> TARGETING_OVERLAY = implant("targeting_overlay", BodySlot.EYES, b -> b
            .humanity(1)
            .toggleable()
            .requiresAnyOf(CYBEREYE_IDS)
            .requiresAnyOf(HUDJACK_ID, MONOVISION_ID));

    public static final DeferredItem<ImplantItem> DISTANCE_ENHANCER = implant("distance_enhancer", BodySlot.EYES, b -> b
            .humanity(1)
            .requiresAnyOf(CYBEREYE_IDS));

    /** A visor in place of both eyes that is its own hudjack. Shrugs off blindness and darkness. */
    public static final DeferredItem<ImplantItem> MONOVISION = implant("monovision", BodySlot.EYES, b -> b
            .essential(Essential.EYES)
            .humanity(10)
            .energyUse(2)
            .onSecond(ImplantTickers::optics));

    /** Cybereyes with a different look. Shrug off blindness and darkness. */
    public static final DeferredItem<ImplantItem> MULTIOPTICS_1 = multioptics(1);
    public static final DeferredItem<ImplantItem> MULTIOPTICS_2 = multioptics(2);
    public static final DeferredItem<ImplantItem> MULTIOPTICS_3 = multioptics(3);
    public static final DeferredItem<ImplantItem> MULTIOPTICS_4 = multioptics(4);

    /** A minimap in the corner of your vision. */
    public static final DeferredItem<ImplantItem> NAVIGATION_CHIP = implant("navigation_chip", BodySlot.EYES, b -> b
            .humanity(2)
            .energyUse(1)
            .toggleable()
            .requiresAnyOf(CYBEREYE_IDS)
            .requiresAnyOf(HUDJACK_ID, MONOVISION_ID));

    /** Draws where a held bow, crossbow, trident or throwable will land. */
    public static final DeferredItem<ImplantItem> TRAJECTORY_CALCULATOR = implant("trajectory_calculator", BodySlot.EYES, b -> b
            .humanity(2)
            .energyUse(1)
            .toggleable()
            .requiresAnyOf(CYBEREYE_IDS)
            .requiresAnyOf(HUDJACK_ID, MONOVISION_ID));

    /** Shows the vitals, effects and implants of whatever you look at. */
    public static final DeferredItem<ImplantItem> BIOMONITOR = implant("biomonitor", BodySlot.EYES, b -> b
            .humanity(2)
            .energyUse(1)
            .toggleable()
            .requiresAnyOf(CYBEREYE_IDS)
            .requiresAnyOf(HUDJACK_ID, MONOVISION_ID));

    /** A HUD for organic eyes. */
    public static final DeferredItem<ImplantItem> HUDLENS = implant("hudlens", BodySlot.EYES, b -> b
            .humanity(1));

    // ---- Brain ----

    public static final DeferredItem<ImplantItem> CORTICAL_STACK = implant("cortical_stack", BodySlot.BRAIN, b -> b
            .humanity(3)
            .incompatibleWith(CONSCIOUSNESS_TRANSMITTER_ID));

    public static final DeferredItem<ImplantItem> ENDER_JAMMER = implant("ender_jammer", BodySlot.BRAIN, b -> b
            .humanity(10)
            .toggleable());

    public static final DeferredItem<ImplantItem> CONSCIOUSNESS_TRANSMITTER = implant("consciousness_transmitter", BodySlot.BRAIN, b -> b
            .humanity(2)
            .incompatibleWith(CORTICAL_STACK_ID));

    public static final DeferredItem<ImplantItem> NEURAL_CONTEXTUALIZER = implant("neural_contextualizer", BodySlot.BRAIN, b -> b
            .humanity(2)
            .energyUse(1)
            .toggleable());

    public static final DeferredItem<ImplantItem> THREAT_MATRIX = implant("threat_matrix", BodySlot.BRAIN, b -> b
            .humanity(8)
            .energyUse(4));

    public static final DeferredItem<ImplantItem> CRANIAL_BROADCASTER = implant("cranial_broadcaster", BodySlot.BRAIN, b -> b
            .humanity(2)
            .energyUse(2));

    // Netrunning: the cyberdeck casts quickhacks, ICE defends against them. One ICE at a time.

    public static final DeferredItem<ImplantItem> CYBERDECK = implant("cyberdeck", BodySlot.BRAIN, b -> b
            .humanity(6)
            .energyUse(2)
            .onSecond(com.benjaamonti.ripperdoc.netrun.Netrunning::regenerateRam));

    public static final DeferredItem<ImplantItem> FIREWALL = implant("firewall", BodySlot.BRAIN, b -> b
            .humanity(2)
            .energyUse(1)
            .incompatibleWith(MILITARY_ICE_ID)
            .incompatibleWith(BLACK_ICE_ID));

    public static final DeferredItem<ImplantItem> MILITARY_ICE = implant("military_ice", BodySlot.BRAIN, b -> b
            .humanity(4)
            .energyUse(2)
            .incompatibleWith(FIREWALL_ID)
            .incompatibleWith(BLACK_ICE_ID));

    public static final DeferredItem<ImplantItem> BLACK_ICE = implant("black_ice", BodySlot.BRAIN, b -> b
            .humanity(7)
            .energyUse(2)
            .incompatibleWith(FIREWALL_ID)
            .incompatibleWith(MILITARY_ICE_ID));

    /** Extra RAM for the cyberdeck, and faster RAM recovery while powered. */
    public static final DeferredItem<ImplantItem> RAMDECK = implant("ramdeck", BodySlot.BRAIN, b -> b
            .humanity(3)
            .energyUse(1)
            .maxInstalled(3)
            .requiresAnyOf(CYBERDECK_ID));

    // Brain upgrades adapted from Cybernetics.

    /** Faster thinking: quicker swings, more experience from orbs and a little extra RAM. */
    public static final DeferredItem<ImplantItem> NEURAL_PROCESSOR = implant("neural_processor", BodySlot.BRAIN, b -> b
            .humanity(6)
            .energyUse(2)
            .attribute(Attributes.ATTACK_SPEED, 0.5, Operation.ADD_VALUE));

    /** Reflex booster: sometimes sidesteps a blow and dashes out of the way. */
    public static final DeferredItem<ImplantItem> KERENZIKOV = implant("kerenzikov", BodySlot.BRAIN, b -> b
            .humanity(8)
            .energyUse(2)
            .incompatibleWith(BERSERK_ID)
            .incompatibleWith(SANDEVISTAN_ID));

    /** When badly hurt, floods the body with strength and speed for a while. */
    public static final DeferredItem<ImplantItem> BERSERK = implant("berserk", BodySlot.BRAIN, b -> b
            .humanity(10)
            .energyUse(1)
            .incompatibleWith(KERENZIKOV_ID)
            .incompatibleWith(SANDEVISTAN_ID)
            .onSecond(com.benjaamonti.ripperdoc.implant.BrainUpgrades::berserkTick));

    /** Slows time around you for a few seconds at the press of a key. The other reflex boosters don't fit beside it. */
    public static final DeferredItem<ImplantItem> SANDEVISTAN = implant("sandevistan", BodySlot.BRAIN, b -> b
            .humanity(14)
            .energyUse(2)
            .incompatibleWith(KERENZIKOV_ID)
            .incompatibleWith(BERSERK_ID));

    /** Blinks you away from incoming arrows and other projectiles. */
    public static final DeferredItem<ImplantItem> EYE_OF_DEFENDER = implant("eye_of_defender", BodySlot.BRAIN, b -> b
            .humanity(6)
            .energyUse(3)
            .toggleable());

    /** Shifts you to another dimension instead of taking a hit, then brings you back. */
    public static final DeferredItem<ImplantItem> IDEM = implant("idem", BodySlot.BRAIN, b -> b
            .humanity(12)
            .energyUse(1)
            .toggleable());

    /** Only the chromed warden carries one; there's no recipe. */
    public static final DeferredItem<ImplantItem> SONAR_IMPLANT = implant("sonar_implant", BodySlot.BRAIN, b -> b
            .humanity(6)
            .energyUse(2)
            .toggleable());

    /** Only a cyberpsycho carries one; there's no recipe. Each kill heals you and drives you on. */
    public static final DeferredItem<ImplantItem> PSYCHO_DRIVE = implant("psycho_drive", BodySlot.BRAIN, b -> b
            .humanity(18)
            .energyUse(2)
            .toggleable());

    // ---- Heart ----

    public static final DeferredItem<ImplantItem> CYBERHEART = implant("cyberheart", BodySlot.HEART, b -> b
            .essential(Essential.HEART)
            .humanity(5)
            .energyUse(2)
            .onSecond(ImplantTickers::cyberheart));

    /** Brings you back from death once, then it's spent. */
    public static final DeferredItem<ImplantItem> INTERNAL_DEFIBRILLATOR = implant("internal_defibrillator", BodySlot.HEART, b -> b
            .humanity(10)
            .incompatibleWith(CYBERHEART_ID));

    public static final DeferredItem<ImplantItem> PLATELET_DISPATCHER = implant("platelet_dispatcher", BodySlot.HEART, b -> b
            .humanity(5)
            .energyUse(2)
            .onSecond(ImplantTickers::platelets));

    public static final DeferredItem<ImplantItem> STEM_CELL_SYNTHESIZER = implant("stem_cell_synthesizer", BodySlot.HEART, b -> b
            .humanity(15)
            .energyUse(4)
            .onSecond(ImplantTickers::stemCells));

    public static final DeferredItem<ImplantItem> CARDIOVASCULAR_COUPLER = implant("cardiovascular_coupler", BodySlot.HEART, b -> b
            .humanity(10)
            .energyProduction(8)
            .incompatibleWith(CYBERHEART_ID));

    // ---- Lungs ----

    public static final DeferredItem<ImplantItem> COMPRESSED_OXYGEN = implant("compressed_oxygen", BodySlot.LUNGS, b -> b
            .humanity(15));

    public static final DeferredItem<ImplantItem> HYPEROXYGENATION_BOOST = implant("hyperoxygenation_boost", BodySlot.LUNGS, b -> b
            .humanityTotals(2, 4, 5)
            .energyUse(1));

    // ---- Lower organs ----

    public static final DeferredItem<ImplantItem> LIVER_FILTER = implant("liver_filter", BodySlot.ORGANS, b -> b
            .humanity(5));

    /** Burns food for energy. */
    public static final DeferredItem<ImplantItem> METABOLIC_GENERATOR = implant("metabolic_generator", BodySlot.ORGANS, b -> b
            .humanity(5)
            .energyProduction(ImplantTickers.METABOLIC_OUTPUT)
            .toggleable()
            .producer(ImplantTickers::metabolicProduction)
            .onSecond(ImplantTickers::metabolic));

    public static final DeferredItem<ImplantItem> INTERNAL_BATTERY = implant("internal_battery", BodySlot.ORGANS, b -> b
            .humanityTotals(5, 7, 9, 11)
            .energyCapacity(3000)
            .incompatibleWith(ULTRADENSE_CAPACITOR_ID));

    public static final DeferredItem<ImplantItem> ADRENALINE_PUMP = implant("adrenaline_pump", BodySlot.ORGANS, b -> b
            .humanity(5)
            .onSecond(ImplantTickers::adrenaline));

    public static final DeferredItem<ImplantItem> ULTRADENSE_CAPACITOR = implant("ultradense_capacitor", BodySlot.ORGANS, b -> b
            .humanity(15)
            .energyCapacity(60000)
            .incompatibleWith(INTERNAL_BATTERY_ID));

    /** Endless energy, for creative mode and testing. */
    public static final DeferredItem<ImplantItem> CREATIVE_CAPACITOR = item("creative_capacitor",
            p -> ImplantItem.builder(BodySlot.ORGANS)
                    .energyCapacity(1_000_000)
                    .energyProduction(1_000_000)
                    .build(p), p -> p.stacksTo(1).rarity(Rarity.EPIC));

    /**
     * A small reactor in place of the metabolic generator, rebuilt at the iridium forge. Burns iridium
     * fuel cells; a spent cell poisons the body. A full borg's runs without cells.
     */
    public static final DeferredItem<ImplantItem> INTERNAL_REACTOR = item("internal_reactor",
            p -> ImplantItem.builder(BodySlot.ORGANS)
                    .humanity(20)
                    .energyProduction(150)
                    .producer(com.benjaamonti.ripperdoc.implant.PowerSources::reactor)
                    .onSecond(com.benjaamonti.ripperdoc.implant.PowerSources::reactorSecond)
                    .incompatibleWith(METABOLIC_GENERATOR_ID)
                    .build(p), p -> p.stacksTo(16).fireResistant().rarity(Rarity.RARE));

    // ---- Skin ----

    public static final DeferredItem<ImplantItem> SOLARSKIN = implant("solarskin", BodySlot.SKIN, b -> b
            .humanity(12)
            .energyProduction(8)
            .producesWhen(ImplantTickers::inSunlight));

    public static final DeferredItem<ImplantItem> SUBDERMAL_SPIKES = implant("subdermal_spikes", BodySlot.SKIN, b -> b
            .humanity(12));

    /** Looks like skin. Hides cyberlimbs. */
    public static final DeferredItem<ImplantItem> SYNTHETIC_SKIN = implant("synthetic_skin", BodySlot.SKIN, b -> b);

    /** Gives back humanity, but needs a steady supply of power to keep the immune system in check. */
    public static final DeferredItem<ImplantItem> IMMUNOSUPPRESSANT = implant("immunosuppressant", BodySlot.SKIN, b -> b
            .humanity(-25)
            .energyUse(5)
            .onSecond(ImplantTickers::immunosuppressant));

    // Skin upgrades adapted from Cybernetics.

    /** A turbine in the arteries: makes energy from blood flow, more the harder you're working. */
    public static final DeferredItem<ImplantItem> ARTERIAL_TURBINE = implant("arterial_turbine", BodySlot.SKIN, b -> b
            .humanity(3)
            .maxInstalled(3)
            .energyProduction(com.benjaamonti.ripperdoc.implant.SkinUpgrades.TURBINE_STRAIN)
            .producer(com.benjaamonti.ripperdoc.implant.SkinUpgrades::turbine));

    /** The arterial turbine made over in iridium: nothing at rest, a lot when the body works hard. */
    public static final DeferredItem<ImplantItem> IRIDIUM_ARTERIAL_TURBINE = item("iridium_arterial_turbine",
            p -> ImplantItem.builder(BodySlot.SKIN)
                    .humanity(2)
                    .maxInstalled(3)
                    .energyProduction(com.benjaamonti.ripperdoc.implant.PowerSources.IRIDIUM_TURBINE_COMBAT)
                    .producer(com.benjaamonti.ripperdoc.implant.PowerSources::iridiumTurbine)
                    .incompatibleWith(ARTERIAL_TURBINE_ID)
                    .build(p), p -> p.stacksTo(16).fireResistant().rarity(Rarity.UNCOMMON));

    /** Camouflage skin: invisible while switched on, at a steep energy cost. */
    public static final DeferredItem<ImplantItem> SYNTHETIC_CHROMATOPHORES = implant("synthetic_chromatophores", BodySlot.SKIN, b -> b
            .humanity(8)
            .energyUse(6)
            .toggleable()
            .onSecond(com.benjaamonti.ripperdoc.implant.SkinUpgrades::chromatophores));

    /** Shows the name it was given at an anvil in place of yours. */
    public static final DeferredItem<ImplantItem> INTERCHANGEABLE_FACEPLATE = implant("interchangeable_faceplate", BodySlot.SKIN, b -> b
            .humanity(8)
            .toggleable()
            .onSecond(com.benjaamonti.ripperdoc.implant.SkinUpgrades::faceplate));

    /** Heat-proof plating: fire and lava can't hurt you. */
    public static final DeferredItem<ImplantItem> ISOTHERMAL_PLATING = implant("isothermal_plating", BodySlot.SKIN, b -> b
            .humanity(10)
            .energyUse(2)
            .onSecond(com.benjaamonti.ripperdoc.implant.SkinUpgrades::isothermal));

    public static final DeferredItem<ImplantItem> SUBDERMAL_ARMOR = implant("subdermal_armor", BodySlot.SKIN, b -> b
            .humanity(6)
            .maxInstalled(3)
            .attribute(Attributes.ARMOR, 4.0, Operation.ADD_VALUE));

    /** Microscopic hairs that grip any surface, so you can climb walls. */
    public static final DeferredItem<ImplantItem> SYNTHETIC_SETULES = implant("synthetic_setules", BodySlot.SKIN, b -> b
            .humanity(4)
            .energyUse(1)
            .toggleable());

    /** Titanium plates in place of skin. */
    public static final DeferredItem<ImplantItem> METAL_PLATING = implant("metal_plating", BodySlot.SKIN, b -> b
            .essential(Essential.SKIN)
            .humanity(4)
            .attribute(Attributes.ARMOR_TOUGHNESS, 6.0, Operation.ADD_VALUE)
            .onSecond(com.benjaamonti.ripperdoc.implant.SkinUpgrades::metalSparks));

    /** Shielding woven under the skin against electric attacks. */
    public static final DeferredItem<ImplantItem> EMP_THREADING = implant("emp_threading", BodySlot.SKIN, b -> b
            .humanity(4)
            .energyUse(1));

    // ---- Muscles ----

    public static final DeferredItem<ImplantItem> WIRED_REFLEXES = implant("wired_reflexes", BodySlot.MUSCLE, b -> b
            .humanityTotals(9, 10, 11)
            .energyUse(2)
            .toggleable()
            .attributesOnce()
            .attribute(Attributes.ATTACK_SPEED, 1.5, Operation.ADD_VALUE));

    /** Synthetic muscle fibers: faster and stronger, as long as they have power. */
    public static final DeferredItem<ImplantItem> MYOMER_MUSCLE = implant("myomer_muscle", BodySlot.MUSCLE, b -> b
            .essential(Essential.MUSCLE)
            .humanity(15)
            .energyUse(2)
            .attribute(Attributes.MOVEMENT_SPEED, 0.3, Operation.ADD_MULTIPLIED_BASE)
            .attribute(Attributes.ATTACK_DAMAGE, 3.0, Operation.ADD_VALUE));

    // Muscle upgrades adapted from Cybernetics.

    /** Takes a tenth off most hits; a critical hit from a player still lands in full. */
    public static final DeferredItem<ImplantItem> REINFORCED_TENDONS = implant("reinforced_tendons", BodySlot.MUSCLE, b -> b
            .humanity(5)
            .requiresAnyOf(MYOMER_MUSCLE_ID));

    /** Gel padding around the organs: tougher, and blasts hurt less. */
    public static final DeferredItem<ImplantItem> BALLISTIC_GEL = implant("ballistic_gel", BodySlot.MUSCLE, b -> b
            .humanity(7)
            .attribute(Attributes.ARMOR_TOUGHNESS, 5.0, Operation.ADD_VALUE));

    // ---- Bones ----

    public static final DeferredItem<ImplantItem> BONELACING = implant("bonelacing", BodySlot.BONE, b -> b
            .humanityTotals(3, 6, 9, 12, 15)
            .attribute(Attributes.MAX_HEALTH, 4.0, Operation.ADD_VALUE)
            .incompatibleWith(CITRATE_ENHANCEMENT_ID)
            .incompatibleWith(MARROW_BATTERY_ID));

    public static final DeferredItem<ImplantItem> CITRATE_ENHANCEMENT = implant("citrate_enhancement", BodySlot.BONE, b -> b
            .humanity(5)
            .incompatibleWith(BONELACING_ID)
            .incompatibleWith(MARROW_BATTERY_ID)
            .incompatibleWith(FLEXIBLE_SKELETON_ID));

    public static final DeferredItem<ImplantItem> MARROW_BATTERY = implant("marrow_battery", BodySlot.BONE, b -> b
            .humanityTotals(2, 3, 4, 5)
            .energyCapacity(900)
            .incompatibleWith(BONELACING_ID)
            .incompatibleWith(CITRATE_ENHANCEMENT_ID));

    /**
     * A powered exoskeleton laced along the bones: more health, steady footing and a stronger grip,
     * but heavy. Without power it drags you down. Adapted from Cybernetics' linear frame.
     */
    public static final DeferredItem<ImplantItem> LINEAR_FRAME = implant("linear_frame", BodySlot.BONE, b -> b
            .humanity(15)
            .energyUse(5)
            .attribute(Attributes.MAX_HEALTH, 8.0, Operation.ADD_VALUE)
            .attribute(Attributes.KNOCKBACK_RESISTANCE, 0.6, Operation.ADD_VALUE)
            .attribute(Attributes.BLOCK_BREAK_SPEED, 0.5, Operation.ADD_MULTIPLIED_BASE)
            .attribute(Attributes.MOVEMENT_SPEED, -0.15, Operation.ADD_MULTIPLIED_BASE)
            .onSecond(ImplantTickers::linearFrame)
            .incompatibleWith(FLEXIBLE_SKELETON_ID));

    /**
     * A jointed titanium skeleton that folds to squeeze through gaps one block high (sneak into one to
     * crawl) and flexes like citrate-treated bone, taking a third of the fall damage.
     */
    public static final DeferredItem<ImplantItem> FLEXIBLE_TITANIUM_SKELETON = implant("flexible_titanium_skeleton", BodySlot.BONE, b -> b
            .humanity(12)
            .incompatibleWith(LINEAR_FRAME_ID)
            .incompatibleWith(CITRATE_ENHANCEMENT_ID));

    /** The flexible skeleton made over in iridium: sturdier, and it never wears. */
    public static final DeferredItem<ImplantItem> FLEXIBLE_IRIDIUM_SKELETON = implant("flexible_iridium_skeleton", BodySlot.BONE, b -> b
            .humanity(10)
            .attribute(Attributes.MAX_HEALTH, 4.0, Operation.ADD_VALUE)
            .incompatibleWith(LINEAR_FRAME_ID)
            .incompatibleWith(CITRATE_ENHANCEMENT_ID)
            .incompatibleWith(FLEXIBLE_SKELETON_ID));

    /** A titanium skull: crashing into walls with an elytra does nothing, falling blocks hurt half as much. */
    public static final DeferredItem<ImplantItem> TITANIUM_SKULL = implant("titanium_skull", BodySlot.BONE, b -> b
            .humanity(10)
            .attribute(Attributes.ARMOR, 2.0, Operation.ADD_VALUE)
            .requiresAnyOf(LINEAR_FRAME_ID, FLEXIBLE_SKELETON_ID, FLEXIBLE_IRIDIUM_SKELETON_ID));

    /** The titanium skull made over in iridium: harder still, and it never wears. */
    public static final DeferredItem<ImplantItem> IRIDIUM_SKULL = implant("iridium_skull", BodySlot.BONE, b -> b
            .humanity(8)
            .attribute(Attributes.ARMOR, 3.0, Operation.ADD_VALUE)
            .attribute(Attributes.ARMOR_TOUGHNESS, 1.0, Operation.ADD_VALUE)
            .requiresAnyOf(LINEAR_FRAME_ID, FLEXIBLE_SKELETON_ID, FLEXIBLE_IRIDIUM_SKELETON_ID)
            .incompatibleWith(TITANIUM_SKULL_ID));

    // ---- Arms and hands ----

    public static final DeferredItem<ImplantItem> CYBERARM_LEFT = cyberlimb("cyberarm_left", BodySlot.ARM, Essential.LEFT_ARM, LimbTier.IRON);
    public static final DeferredItem<ImplantItem> CYBERARM_RIGHT = cyberlimb("cyberarm_right", BodySlot.ARM, Essential.RIGHT_ARM, LimbTier.IRON);
    public static final DeferredItem<ImplantItem> COPPER_CYBERARM_LEFT = cyberlimb("copper_cyberarm_left", BodySlot.ARM, Essential.LEFT_ARM, LimbTier.COPPER);
    public static final DeferredItem<ImplantItem> COPPER_CYBERARM_RIGHT = cyberlimb("copper_cyberarm_right", BodySlot.ARM, Essential.RIGHT_ARM, LimbTier.COPPER);
    public static final DeferredItem<ImplantItem> TITANIUM_CYBERARM_LEFT = cyberlimb("titanium_cyberarm_left", BodySlot.ARM, Essential.LEFT_ARM, LimbTier.TITANIUM);
    public static final DeferredItem<ImplantItem> TITANIUM_CYBERARM_RIGHT = cyberlimb("titanium_cyberarm_right", BodySlot.ARM, Essential.RIGHT_ARM, LimbTier.TITANIUM);
    public static final DeferredItem<ImplantItem> IRIDIUM_CYBERARM_LEFT = cyberlimb("iridium_cyberarm_left", BodySlot.ARM, Essential.LEFT_ARM, LimbTier.IRIDIUM);
    public static final DeferredItem<ImplantItem> IRIDIUM_CYBERARM_RIGHT = cyberlimb("iridium_cyberarm_right", BodySlot.ARM, Essential.RIGHT_ARM, LimbTier.IRIDIUM);

    public static final DeferredItem<ImplantItem> QUICKDRAW_FLYWHEELS = implant("quickdraw_flywheels", BodySlot.ARM, b -> b
            .humanity(3)
            .mountedIn(CYBERARM_IDS));

    public static final DeferredItem<ImplantItem> FINE_MANIPULATORS = implant("fine_manipulators", BodySlot.HAND, b -> b
            .humanity(2)
            .mountedIn(CYBERARM_IDS)
            .incompatibleWith(RETRACTABLE_CLAWS_ID)
            .incompatibleWith(REINFORCED_FIST_ID));

    public static final DeferredItem<ImplantItem> RETRACTABLE_CLAWS = implant("retractable_claws", BodySlot.HAND, b -> b
            .humanity(2)
            .toggleable()
            .mountedIn(CYBERARM_IDS)
            .incompatibleWith(FINE_MANIPULATORS_ID)
            .incompatibleWith(REINFORCED_FIST_ID));

    /** A monofilament line fired from the wrist: swing, reel in and jump off. */
    public static final DeferredItem<ImplantItem> MONOWIRE = implant("monowire", BodySlot.HAND, b -> b
            .humanity(4)
            .mountedIn(CYBERARM_IDS));

    /** A cannon built into a cyberarm that fires missiles, nuggets, charges, rockets and TNT from its magazine. */
    public static final DeferredItem<ImplantItem> ARM_CANNON = implant("arm_cannon", BodySlot.ARM, b -> b
            .humanity(7)
            .mountedIn(CYBERARM_IDS));

    /** A rotary gun in the forearm that fires arrows and mini missiles as fast as they feed in. */
    public static final DeferredItem<ImplantItem> ARM_MACHINE_GUN = implant("arm_machine_gun", BodySlot.ARM, b -> b
            .humanity(8)
            .mountedIn(CYBERARM_IDS)
            .incompatibleWith(ARM_CANNON_ID)
            .incompatibleWith(ARC_CANNON_ID));

    public static final DeferredItem<ImplantItem> REINFORCED_FIST = implant("reinforced_fist", BodySlot.HAND, b -> b
            .humanity(1)
            .mountedIn(CYBERARM_IDS)
            .incompatibleWith(FINE_MANIPULATORS_ID)
            .incompatibleWith(RETRACTABLE_CLAWS_ID));

    /** Mines anything at diamond pickaxe speed with an empty cyber hand. */
    public static final DeferredItem<ImplantItem> DRILL_FIST = implant("drill_fist", BodySlot.HAND, b -> handTool(b, "drill_fist")
            .humanity(6)
            .energyUse(1)
            .toggleable());

    /** Sneak and right-click with an empty cyber hand to light a block or set a creature on fire. */
    public static final DeferredItem<ImplantItem> FIRESTARTER = implant("firestarter", BodySlot.HAND, b -> b
            .humanity(2)
            .toggleable()
            .mountedIn(CYBERARM_IDS));

    /** More reach and knockback. */
    public static final DeferredItem<ImplantItem> PNEUMATIC_WRIST = implant("pneumatic_wrist", BodySlot.ARM, b -> b
            .humanity(3)
            .energyUse(2)
            .toggleable()
            .attribute(Attributes.BLOCK_INTERACTION_RANGE, 2.0, Operation.ADD_VALUE)
            .attribute(Attributes.ENTITY_INTERACTION_RANGE, 2.0, Operation.ADD_VALUE)
            .attribute(Attributes.ATTACK_KNOCKBACK, 1.0, Operation.ADD_VALUE)
            .mountedIn(CYBERARM_IDS));

    /** A surgeon's claw: hits harder and salvages more implants from cyberzombies. */
    public static final DeferredItem<ImplantItem> RIPPER_CLAW = implant("ripper_claw", BodySlot.HAND, b -> handTool(b, "ripper_claw")
            .humanity(3)
            .toggleable());

    /** Fires an arc of lightning at what you aim at, on a long recharge. */
    public static final DeferredItem<ImplantItem> ARC_CANNON = implant("arc_cannon", BodySlot.ARM, b -> b
            .humanity(12)
            .energyUse(1)
            .toggleable()
            .mountedIn(CYBERARM_IDS)
            .incompatibleWith(ARM_CANNON_ID));

    /** Heavy fists: slow, hard blows, and a ground slam that grows with the fall. */
    public static final DeferredItem<ImplantItem> HEAVY_KNUCKLES = implant("heavy_knuckles", BodySlot.HAND, b -> handTool(b, "heavy_knuckles")
            .humanity(5)
            .toggleable());

    public static final DeferredItem<ImplantItem> COPPER_MANTIS_BLADE = mantisBlade("copper_mantis_blade", 7);
    public static final DeferredItem<ImplantItem> IRON_MANTIS_BLADE = mantisBlade("iron_mantis_blade", 6);
    public static final DeferredItem<ImplantItem> TITANIUM_MANTIS_BLADE = mantisBlade("titanium_mantis_blade", 5);
    public static final DeferredItem<ImplantItem> IRIDIUM_MANTIS_BLADE = mantisBlade("iridium_mantis_blade", 4);

    // ---- Legs and feet ----

    public static final DeferredItem<ImplantItem> CYBERLEG_LEFT = cyberlimb("cyberleg_left", BodySlot.LEG, Essential.LEFT_LEG, LimbTier.IRON);
    public static final DeferredItem<ImplantItem> CYBERLEG_RIGHT = cyberlimb("cyberleg_right", BodySlot.LEG, Essential.RIGHT_LEG, LimbTier.IRON);
    public static final DeferredItem<ImplantItem> COPPER_CYBERLEG_LEFT = cyberlimb("copper_cyberleg_left", BodySlot.LEG, Essential.LEFT_LEG, LimbTier.COPPER);
    public static final DeferredItem<ImplantItem> COPPER_CYBERLEG_RIGHT = cyberlimb("copper_cyberleg_right", BodySlot.LEG, Essential.RIGHT_LEG, LimbTier.COPPER);
    public static final DeferredItem<ImplantItem> TITANIUM_CYBERLEG_LEFT = cyberlimb("titanium_cyberleg_left", BodySlot.LEG, Essential.LEFT_LEG, LimbTier.TITANIUM);
    public static final DeferredItem<ImplantItem> TITANIUM_CYBERLEG_RIGHT = cyberlimb("titanium_cyberleg_right", BodySlot.LEG, Essential.RIGHT_LEG, LimbTier.TITANIUM);
    public static final DeferredItem<ImplantItem> IRIDIUM_CYBERLEG_LEFT = cyberlimb("iridium_cyberleg_left", BodySlot.LEG, Essential.LEFT_LEG, LimbTier.IRIDIUM);
    public static final DeferredItem<ImplantItem> IRIDIUM_CYBERLEG_RIGHT = cyberlimb("iridium_cyberleg_right", BodySlot.LEG, Essential.RIGHT_LEG, LimbTier.IRIDIUM);

    public static final DeferredItem<ImplantItem> LINEAR_ACTUATORS = implant("linear_actuators", BodySlot.LEG, b -> b
            .humanity(3)
            .mountedIn(CYBERLEG_IDS));

    public static final DeferredItem<ImplantItem> FALL_BRACERS = implant("fall_bracers", BodySlot.LEG, b -> b
            .humanity(2)
            .mountedIn(CYBERLEG_IDS));

    public static final DeferredItem<ImplantItem> IMPLANTED_SPURS = implant("implanted_spurs", BodySlot.FOOT, b -> b
            .humanity(1));

    public static final DeferredItem<ImplantItem> AQUATIC_PROPULSION = implant("aquatic_propulsion", BodySlot.FOOT, b -> b
            .humanity(2)
            .energyUse(1)
            .mountedIn(CYBERLEG_IDS));

    /** Walk straight up full blocks. */
    public static final DeferredItem<ImplantItem> DEPLOYABLE_WHEELS = implant("deployable_wheels", BodySlot.FOOT, b -> b
            .humanity(3)
            .energyUse(2)
            .toggleable()
            .attribute(Attributes.STEP_HEIGHT, 0.4, Operation.ADD_VALUE));

    public static final DeferredItem<ImplantItem> METAL_DETECTOR = implant("metal_detector", BodySlot.LEG, b -> b
            .humanity(2)
            .energyUse(2)
            .toggleable()
            .mountedIn(CYBERLEG_IDS));

    public static final DeferredItem<ImplantItem> OCELOT_PAWS = implant("ocelot_paws", BodySlot.FOOT, b -> b
            .humanity(2)
            .mountedIn(CYBERLEG_IDS));

    // ---- Helpers ----

    /** A blade folded into the forearm that comes out over an empty cyber hand. */
    private static DeferredItem<ImplantItem> mantisBlade(String name, int humanity) {
        return implant(name, BodySlot.HAND, b -> handTool(b, name)
                .humanity(humanity)
                .energyUse(3)
                .toggleable());
    }

    /** Needs a cyberarm and rules out the other tools that take over the main hand. */
    private static ImplantItem.Builder handTool(ImplantItem.Builder builder, String self) {
        builder.mountedIn(CYBERARM_IDS);
        for (ResourceLocation id : HAND_TOOL_IDS) {
            if (!id.getPath().equals(self)) builder.incompatibleWith(id);
        }
        return builder;
    }

    private static DeferredItem<ImplantItem> implant(String name, BodySlot slot, UnaryOperator<ImplantItem.Builder> setup) {
        return item(name, p -> setup.apply(ImplantItem.builder(slot)).build(p), p -> p.stacksTo(16));
    }

    /**
     * A cyberarm or cyberleg. Copper ones are cheap and crude, iron ones the standard, titanium ones
     * stronger, faster and kinder to the body, and iridium ones the best there is.
     */
    private static DeferredItem<ImplantItem> cyberlimb(String name, BodySlot slot, Essential side, LimbTier tier) {
        return implant(name, slot, b -> {
            b.essential(side).humanity(tier.humanity()).energyUse(tier.energyUse());
            if (slot == BodySlot.ARM) {
                if (tier.attackDamage() > 0) b.attribute(Attributes.ATTACK_DAMAGE, tier.attackDamage(), Operation.ADD_VALUE);
                if (tier.miningSpeed() > 0) b.attribute(Attributes.BLOCK_BREAK_SPEED, tier.miningSpeed(), Operation.ADD_MULTIPLIED_BASE);
            } else {
                if (tier.speed() > 0) b.attribute(Attributes.MOVEMENT_SPEED, tier.speed(), Operation.ADD_MULTIPLIED_BASE);
                if (tier.jump() > 0) b.attribute(Attributes.JUMP_STRENGTH, tier.jump(), Operation.ADD_VALUE);
            }
            if (tier.armor() > 0) b.attribute(Attributes.ARMOR, tier.armor(), Operation.ADD_VALUE);
            return b;
        });
    }

    private static DeferredItem<ImplantItem> multioptics(int variant) {
        return implant("multioptics_" + variant, BodySlot.EYES, b -> b
                .essential(Essential.EYES)
                .humanity(8)
                .energyUse(1)
                .onSecond(ImplantTickers::optics));
    }

    private static ResourceLocation[] limbIds(String limb) {
        return new ResourceLocation[] {
                Ripperdoc.id(limb + "_left"), Ripperdoc.id(limb + "_right"),
                Ripperdoc.id("copper_" + limb + "_left"), Ripperdoc.id("copper_" + limb + "_right"),
                Ripperdoc.id("titanium_" + limb + "_left"), Ripperdoc.id("titanium_" + limb + "_right"),
                Ripperdoc.id("iridium_" + limb + "_left"), Ripperdoc.id("iridium_" + limb + "_right")};
    }

    /** Registers an item built from its properties, so the registry can give the properties the item's id. */
    private static <I extends Item> DeferredItem<I> item(String name, Function<Item.Properties, ? extends I> factory,
                                                         UnaryOperator<Item.Properties> properties) {
        //? if >=26.3 {
        /*return ITEMS.registerItem(name, factory, properties);
        *///?} else {
        return ITEMS.registerItem(name, factory, properties.apply(new Item.Properties()));
        //?}
    }

    private ModItems() {}
}
