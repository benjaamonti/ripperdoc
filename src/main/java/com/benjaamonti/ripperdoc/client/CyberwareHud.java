package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.cannon.ArmCannon;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.netrun.Netrunning;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Humanity readout in the bottom-left corner. With a hudjack or hudlens it also shows stored
 * energy and short notifications, as the original's power display did.
 */
public final class CyberwareHud {
    private static final int BAR_WIDTH = 80;
    private static final int BAR_HEIGHT = 3;

    private static final int HUMANITY_COLOR = 0xFFE0A030;
    private static final int[] PSYCHOSIS_COLORS = {0xFFE07020, 0xFFD03030, 0xFF900000};
    private static final int ENERGY_COLOR = 0xFF40D0E0;
    private static final int LOW_ENERGY_COLOR = 0xFFE04040;
    private static final int BAR_BACKGROUND = 0xA0101418;
    private static final int CANNON_COLOR = 0xFFE0A040;
    private static final int RAM_COLOR = 0xFF60E0A0;

    private CyberwareHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) return;

        CyberwareData data = player.getData(ModAttachments.CYBERWARE);
        if (!data.isInitialized() || data.hasNoCyberware()) return;

        Font font = mc.font;
        NetrunClient.renderHud(graphics, font);
        int x = 6;
        int y = graphics.guiHeight() - 34;

        int level = data.psychosisLevel();
        int humanityColor = level > 0 ? PSYCHOSIS_COLORS[Math.min(level, 3) - 1] : HUMANITY_COLOR;
        // A glitching mind can't read its own numbers.
        int shownHumanity = Hallucinations.glitching() ? player.getRandom().nextInt(1000) - 500 : data.humanity();
        graphics.drawString(font, Component.translatable("ripperdoc.hud.humanity", shownHumanity, data.maxHumanity()),
                x, y, humanityColor, true);
        drawBar(graphics, x, y + 10, data.humanity(), data.maxHumanity(), humanityColor);

        int ny = y - 12;
        ItemStack cannon = ArmCannon.installed(player);
        if (!cannon.isEmpty()) {
            ItemStack ammo = ArmCannon.selectedAmmo(cannon);
            Component line = ammo.isEmpty()
                    ? Component.translatable("ripperdoc.hud.arm_cannon.empty")
                    : Component.translatable("ripperdoc.hud.arm_cannon", ammo.getHoverName(), ammo.getCount());
            graphics.drawString(font, line, x, ny, CANNON_COLOR, true);
            ny -= 10;
        }
        ItemStack deck = Netrunning.deck(player);
        if (!deck.isEmpty()) {
            graphics.drawString(font, Component.translatable("ripperdoc.hud.ram", Netrunning.ram(player), Netrunning.maxRam(player)),
                    x, ny, RAM_COLOR, true);
            ny -= 10;
        }

        if (!hasHud(player)) return;

        for (HudNotifications.Notification note : HudNotifications.shown()) {
            graphics.drawString(font, note.text(), x, ny, note.color(), true);
            ny -= 10;
        }

        if (data.energyCapacity() > 0 || data.energyDemand() > 0 || data.energyProduction() > 0) {
            boolean starving = data.energyDemand() > data.energyProduction() + data.storedEnergy();
            int energyColor = starving ? LOW_ENERGY_COLOR : ENERGY_COLOR;
            int ey = y + 16;
            graphics.drawString(font, Component.translatable("ripperdoc.hud.energy", data.storedEnergy(), data.energyCapacity()),
                    x, ey, energyColor, true);
            drawBar(graphics, x, ey + 10, data.storedEnergy(), data.energyCapacity(), energyColor);
        }
    }

    /** A working hudjack (on cybereyes), monovision or hudlens. */
    public static boolean hasHud(Player player) {
        return Implants.isActive(player, ModItems.HUDJACK) || Implants.isActive(player, ModItems.MONOVISION)
                || Implants.isActive(player, ModItems.HUDLENS);
    }

    private static void drawBar(GuiGraphics graphics, int x, int y, int value, int max, int color) {
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, BAR_BACKGROUND);
        if (max <= 0 || value <= 0) return;
        int filled = (int) Math.round(BAR_WIDTH * Math.min(1.0, (double) value / max));
        graphics.fill(x, y, x + filled, y + BAR_HEIGHT, color);
    }
}
