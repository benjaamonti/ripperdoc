package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.fabrication.ScannerBlockEntity;
import com.benjaamonti.ripperdoc.fabrication.ScannerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The implant being studied, a progress bar, and the blueprint chance for each finished scan. */
public class ScannerScreen extends MachineScreen<ScannerMenu> {
    private static final int BAR_X = 60;
    private static final int BAR_Y = 40;
    private static final int BAR_WIDTH = 72;

    public ScannerScreen(ScannerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 166);
    }

    @Override
    protected void renderExtras(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + BAR_X - 1, y + BAR_Y - 1, x + BAR_X + BAR_WIDTH + 1, y + BAR_Y + 7, 0xFF373737);
        graphics.fill(x + BAR_X, y + BAR_Y, x + BAR_X + BAR_WIDTH, y + BAR_Y + 6, 0xFF8B8B8B);
        int done = (int) (BAR_WIDTH * Math.min(1f, menu.progress()));
        if (done > 0) graphics.fill(x + BAR_X, y + BAR_Y, x + BAR_X + done, y + BAR_Y + 6, 0xFF3FD0E0);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        if (menu.slots.get(ScannerBlockEntity.SCAN).hasItem()) {
            graphics.drawString(font, Component.translatable("ripperdoc.scanner.chance", menu.chance()), BAR_X, BAR_Y + 10, TEXT, false);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int x, int y) {
        super.renderTooltip(graphics, x, y);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            String key = switch (hoveredSlot.index) {
                case ScannerBlockEntity.SCAN -> "ripperdoc.scanner.input";
                case ScannerBlockEntity.PAPER -> "ripperdoc.engineering.paper";
                default -> null;
            };
            if (key != null) graphics.renderTooltip(font, Component.translatable(key), x, y);
        }
    }
}
