package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.machine.ScrapperBlockEntity;
import com.benjaamonti.ripperdoc.machine.ScrapperMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The implant slot, an arrow that fills while it comes apart, and the scrap slots. */
public class ScrapperScreen extends MachineScreen<ScrapperMenu> {
    private static final int ARROW_X = 62;
    private static final int ARROW_Y = 36;
    private static final int ARROW_WIDTH = 24;

    public ScrapperScreen(ScrapperMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 166);
    }

    @Override
    protected void renderExtras(GuiGraphics graphics, int x, int y) {
        int ax = x + ARROW_X;
        int ay = y + ARROW_Y;
        arrow(graphics, ax, ay, ARROW_WIDTH, 0xFF8B8B8B);
        int done = Math.round(ARROW_WIDTH * Math.min(1f, menu.progress()));
        if (done > 0) {
            graphics.enableScissor(ax, ay, ax + done, ay + 16);
            arrow(graphics, ax, ay, ARROW_WIDTH, 0xFFE0A030);
            graphics.disableScissor();
        }
    }

    /** A shaft and a pointed head, pointing right. */
    private static void arrow(GuiGraphics graphics, int x, int y, int width, int color) {
        graphics.fill(x, y + 5, x + width - 8, y + 10, color);
        for (int i = 0; i < 8; i++) {
            graphics.fill(x + width - 8 + i, y + i, x + width - 7 + i, y + 15 - i, color);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int x, int y) {
        super.renderTooltip(graphics, x, y);
        if (hoveredSlot != null && hoveredSlot.index == ScrapperBlockEntity.INPUT && !hoveredSlot.hasItem()
                && menu.getCarried().isEmpty()) {
            graphics.renderTooltip(font, Component.translatable("ripperdoc.scrapper.input"), x, y);
        }
    }
}
