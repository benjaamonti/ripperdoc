package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.forge.IridiumForgeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class IridiumForgeScreen extends ItemCombinerScreen<IridiumForgeMenu> {
    private static final ResourceLocation TEXTURE = Ripperdoc.id("textures/gui/iridium_forge.png");
    private static final ResourceLocation ERROR = ResourceLocation.withDefaultNamespace("container/anvil/error");

    public IridiumForgeScreen(IridiumForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, TEXTURE);
        titleLabelX = 60;
        titleLabelY = 18;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        // Drawn like the mod's other machines, with an iridium trim.
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B2B2B);
        graphics.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + imageWidth - 1, y + 4, 0xFF8C94C8);
        for (net.minecraft.world.inventory.Slot slot : menu.slots) {
            graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF373737);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 17, y + slot.y + 17, 0xFFFFFFFF);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF8B8B8B);
        }
        // A plus between the inputs and an arrow to the result.
        graphics.fill(x + 53, y + 54, x + 65, y + 56, 0xFF555555);
        graphics.fill(x + 58, y + 49, x + 60, y + 61, 0xFF555555);
        graphics.fill(x + 101, y + 53, x + 117, y + 57, 0xFF555555);
        for (int i = 0; i < 6; i++) graphics.fill(x + 117 + i, y + 49 + i, x + 118 + i, y + 61 - i, 0xFF555555);
        drawErrorIcon(graphics, x, y);
    }

    @Override
    protected void renderErrorIcon(GuiGraphics graphics, int x, int y) {
        // Drawn at the end of renderBg instead, over the forge's own background.
    }

    private void drawErrorIcon(GuiGraphics graphics, int x, int y) {
        if ((menu.getSlot(IridiumForgeMenu.IMPLANT_SLOT).hasItem() && menu.getSlot(IridiumForgeMenu.MATERIAL_SLOT).hasItem())
                && !menu.getSlot(IridiumForgeMenu.RESULT_SLOT).hasItem()) {
            graphics.blitSprite(ERROR, x + 99, y + 45, 28, 21);
        }
    }
}
