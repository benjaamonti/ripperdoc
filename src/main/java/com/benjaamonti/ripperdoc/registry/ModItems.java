package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Ripperdoc.MOD_ID);

    // ---- Materials ----

    public static final DeferredItem<Item> TITANIUM_INGOT = ITEMS.registerSimpleItem("titanium_ingot", new Item.Properties());

    // ---- Implants ----

    /** Stores energy for other implants. */
    public static final DeferredItem<ImplantItem> INTERNAL_BATTERY = ITEMS.register("internal_battery",
            () -> ImplantItem.builder(BodySlot.ORGANS)
                    .humanity(2)
                    .energyCapacity(2000)
                    .build(implantProperties()));

    /** Turns the body's own metabolism into a trickle of energy. */
    public static final DeferredItem<ImplantItem> METABOLIC_GENERATOR = ITEMS.register("metabolic_generator",
            () -> ImplantItem.builder(BodySlot.ORGANS)
                    .humanity(5)
                    .energyProduction(4)
                    .build(implantProperties()));

    /** Synthetic muscle fibers: faster and stronger, as long as they have power. */
    public static final DeferredItem<ImplantItem> MYOMER_MUSCLE = ITEMS.register("myomer_muscle",
            () -> ImplantItem.builder(BodySlot.MUSCLE)
                    .humanity(10)
                    .energyUse(3)
                    .attribute(Attributes.MOVEMENT_SPEED, 0.2, Operation.ADD_MULTIPLIED_BASE)
                    .attribute(Attributes.ATTACK_DAMAGE, 1.0, Operation.ADD_VALUE)
                    .build(implantProperties()));

    /** Reinforced bones. Passive, and can be installed up to three times. */
    public static final DeferredItem<ImplantItem> BONELACING = ITEMS.register("bonelacing",
            () -> ImplantItem.builder(BodySlot.BONE)
                    .humanity(3)
                    .maxInstalled(3)
                    .attribute(Attributes.MAX_HEALTH, 4.0, Operation.ADD_VALUE)
                    .build(implantProperties()));

    private static Item.Properties implantProperties() {
        return new Item.Properties().stacksTo(16);
    }

    private ModItems() {}
}
