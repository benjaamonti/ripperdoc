package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.cannon.ArmCannon;
import com.benjaamonti.ripperdoc.cannon.ArmCannonMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The arm cannon's magazine, with the selected slot lit. */
public class ArmCannonScreen extends MachineScreen<ArmCannonMenu> {
    private static final int SELECTED = 0xFFE08A20;

    public ArmCannonScreen(ArmCannonMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 133);
    }

    @Override
    protected void renderExtras(GuiGraphics graphics, int x, int y) {
        if (minecraft == null || minecraft.player == null) return;
        int slot = ArmCannon.selected(ArmCannon.installed(minecraft.player));
        int sx = x + 44 + slot * 18;
        int sy = y + 20;
        graphics.fill(sx - 2, sy - 2, sx + 18, sy - 1, SELECTED);
        graphics.fill(sx - 2, sy + 17, sx + 18, sy + 18, SELECTED);
        graphics.fill(sx - 2, sy - 1, sx - 1, sy + 17, SELECTED);
        graphics.fill(sx + 17, sy - 1, sx + 18, sy + 17, SELECTED);
    }
}
