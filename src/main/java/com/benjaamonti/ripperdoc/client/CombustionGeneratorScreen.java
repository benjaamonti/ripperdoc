package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlockEntity;
import com.benjaamonti.ripperdoc.machine.CombustionGeneratorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The fuel slot with a flame over it that burns down, and a bar of the energy stored. */
public class CombustionGeneratorScreen extends MachineScreen<CombustionGeneratorMenu> {
    private static final int FLAME_X = CombustionGeneratorMenu.FUEL_X + 2;
    private static final int FLAME_Y = 36;
    private static final int FLAME_SIZE = 12;
    private static final int BAR_X = 116;
    private static final int BAR_Y = 18;
    private static final int BAR_WIDTH = 14;
    private static final int BAR_HEIGHT = 52;

    public CombustionGeneratorScreen(CombustionGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 166);
    }

    @Override
    protected void renderExtras(GuiGraphics graphics, int x, int y) {
        // Flame: an empty grey shape, filled orange from the bottom by the fuel left.
        int fx = x + FLAME_X;
        int fy = y + FLAME_Y;
        graphics.fill(fx + 4, fy, fx + 8, fy + FLAME_SIZE, 0xFF8B8B8B);
        graphics.fill(fx + 2, fy + 4, fx + 10, fy + FLAME_SIZE, 0xFF8B8B8B);
        graphics.fill(fx, fy + 7, fx + FLAME_SIZE, fy + FLAME_SIZE, 0xFF8B8B8B);
        int lit = Math.round(FLAME_SIZE * Math.min(1f, menu.burn()));
        if (lit > 0) {
            int top = fy + FLAME_SIZE - lit;
            graphics.fill(fx + 4, Math.max(top, fy), fx + 8, fy + FLAME_SIZE, 0xFFFFC23A);
            graphics.fill(fx + 2, Math.max(top, fy + 4), fx + 10, fy + FLAME_SIZE, 0xFFFF8A1C);
            graphics.fill(fx, Math.max(top, fy + 7), fx + FLAME_SIZE, fy + FLAME_SIZE, 0xFFE0461C);
        }

        // Energy bar, filled from the bottom.
        int bx = x + BAR_X;
        int by = y + BAR_Y;
        graphics.fill(bx - 1, by - 1, bx + BAR_WIDTH + 1, by + BAR_HEIGHT + 1, 0xFF373737);
        graphics.fill(bx, by, bx + BAR_WIDTH, by + BAR_HEIGHT, 0xFF1E1E1E);
        int filled = (int) ((long) BAR_HEIGHT * menu.energy() / CombustionGeneratorBlockEntity.CAPACITY);
        if (filled > 0) graphics.fill(bx, by + BAR_HEIGHT - filled, bx + BAR_WIDTH, by + BAR_HEIGHT, 0xFF3FD0E0);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component rate = menu.burn() > 0
                ? Component.translatable("ripperdoc.generator.burning", CombustionGeneratorBlockEntity.perTick())
                : Component.translatable("ripperdoc.generator.idle");
        graphics.drawString(font, rate, 8, 20, TEXT, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int x, int y) {
        super.renderTooltip(graphics, x, y);
        if (x >= leftPos + BAR_X - 1 && x < leftPos + BAR_X + BAR_WIDTH + 1 && y >= topPos + BAR_Y - 1 && y < topPos + BAR_Y + BAR_HEIGHT + 1) {
            graphics.renderTooltip(font, Component.translatable("ripperdoc.generator.stored", menu.energy(),
                    CombustionGeneratorBlockEntity.CAPACITY), x, y);
        } else if (hoveredSlot != null && hoveredSlot.index == CombustionGeneratorBlockEntity.FUEL && !hoveredSlot.hasItem()
                && menu.getCarried().isEmpty()) {
            graphics.renderTooltip(font, Component.translatable("ripperdoc.generator.fuel"), x, y);
        }
    }
}
