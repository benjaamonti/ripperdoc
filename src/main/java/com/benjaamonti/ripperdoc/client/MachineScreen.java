package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.fabrication.SlotMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** A plain machine window drawn in code: a grey panel with a frame behind every slot. */
public abstract class MachineScreen<M extends SlotMenu> extends AbstractContainerScreen<M> {
    protected static final int TEXT = 0xFF3F3F3F;

    protected MachineScreen(M menu, Inventory inventory, Component title, int height) {
        //? if >=26.3 {
        /*super(menu, inventory, title, 176, height);
        *///?} else {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = height;
        //?}
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        //? if <26.3 {
        renderTooltip(graphics, mouseX, mouseY);
        //?}
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B2B2B);
        graphics.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);
        for (Slot slot : menu.slots) slotFrame(graphics, x + slot.x, y + slot.y);
        renderExtras(graphics, x, y);
    }

    protected void renderExtras(GuiGraphics graphics, int x, int y) {}

    protected static void slotFrame(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
        graphics.fill(x, y, x + 17, y + 17, 0xFFFFFFFF);
        graphics.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
    }
}
