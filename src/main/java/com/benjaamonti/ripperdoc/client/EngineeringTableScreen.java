package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.fabrication.EngineeringTableBlockEntity;
import com.benjaamonti.ripperdoc.fabrication.EngineeringTableMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Left: the implant to take apart and the paper for blueprints, with the Dismantle button.
 * Middle: the parts. Right: what the blueprint builds from those parts.
 */
public class EngineeringTableScreen extends MachineScreen<EngineeringTableMenu> {
    public EngineeringTableScreen(EngineeringTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 166);
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("ripperdoc.engineering.dismantle"), button ->
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, EngineeringTableMenu.BUTTON_DISMANTLE))
                .bounds(leftPos + 6, topPos + 37, 52, 16)
                .build());
    }

    @Override
    protected void renderExtras(GuiGraphics graphics, int x, int y) {
        // An arrow from the blueprint to the result.
        graphics.fill(x + 126, y + 36, x + 138, y + 38, 0xFF8B8B8B);
        graphics.fill(x + 136, y + 33, x + 138, y + 41, 0xFF8B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Slot paper = menu.slots.get(EngineeringTableBlockEntity.PAPER);
        if (paper.hasItem()) {
            graphics.drawString(font, Component.translatable("ripperdoc.engineering.chance", menu.blueprintChance()),
                    35, 60, TEXT, false);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int x, int y) {
        super.renderTooltip(graphics, x, y);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            String key = switch (hoveredSlot.index) {
                case EngineeringTableBlockEntity.INPUT -> "ripperdoc.engineering.input";
                case EngineeringTableBlockEntity.PAPER -> "ripperdoc.engineering.paper";
                case EngineeringTableBlockEntity.BLUEPRINT -> "ripperdoc.engineering.blueprint";
                default -> null;
            };
            if (key != null) graphics.renderTooltip(font, Component.translatable(key), x, y);
        }
    }
}
