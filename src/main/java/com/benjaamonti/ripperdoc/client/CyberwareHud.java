package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.cannon.ArmWeapon;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.netrun.Netrunning;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Humanity readout, in the bottom-left corner unless moved. With a hudjack or hudlens it also shows stored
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
    private static final int BORG_COLOR = 0xFF60D0FF;

    private CyberwareHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) return;

        CyberwareData data = player.getData(ModAttachments.CYBERWARE);
        if (!data.isInitialized() || data.hasNoCyberware()) return;

        Font font = mc.font;
        NetrunClient.renderHud(graphics, font);
        if (!HudLayout.shown(HudLayout.Element.STATUS)) return;

        // Top to bottom: notifications, arm cannon or machine gun, RAM, humanity, energy.
        List<Row> rows = new ArrayList<>();
        boolean hud = hasHud(player);
        if (hud) {
            List<HudNotifications.Notification> notes = new ArrayList<>();
            HudNotifications.shown().forEach(notes::add);
            Collections.reverse(notes);
            for (HudNotifications.Notification note : notes) rows.add(Row.text(note.text(), note.color()));
        }
        ArmWeapon weapon = ArmWeapon.of(player);
        if (weapon != null) {
            String key = weapon == ArmWeapon.CANNON ? "ripperdoc.hud.arm_cannon" : "ripperdoc.hud.arm_machine_gun";
            ItemStack ammo = ArmWeapon.selectedAmmo(weapon.installed(player));
            rows.add(Row.text(ammo.isEmpty()
                    ? Component.translatable(key + ".empty")
                    : Component.translatable(key, ammo.getHoverName(), ammo.getCount()), CANNON_COLOR));
        }
        ItemStack deck = Netrunning.deck(player);
        if (!deck.isEmpty()) {
            rows.add(Row.text(Component.translatable("ripperdoc.hud.ram", Netrunning.ram(player), Netrunning.maxRam(player)), RAM_COLOR));
        }

        int level = data.psychosisLevel();
        int humanityColor = level > 0 ? PSYCHOSIS_COLORS[Math.min(level, 3) - 1] : HUMANITY_COLOR;
        // A glitching mind can't read its own numbers.
        int shownHumanity = Hallucinations.glitching() ? player.getRandom().nextInt(1000) - 500 : data.humanity();
        if (data.isBorg()) {
            // Nothing human left to count.
            rows.add(Row.text(Component.translatable("ripperdoc.hud.full_borg"), BORG_COLOR));
        } else {
            rows.add(Row.bar(Component.translatable("ripperdoc.hud.humanity", shownHumanity, data.maxHumanity()),
                    humanityColor, data.humanity(), data.maxHumanity(), rows.isEmpty() ? 0 : 2));
        }

        if (hud && (data.energyCapacity() > 0 || data.energyDemand() > 0 || data.energyProduction() > 0)) {
            boolean starving = data.energyDemand() > data.energyProduction() + data.storedEnergy();
            rows.add(Row.bar(Component.translatable("ripperdoc.hud.energy", data.storedEnergy(), data.energyCapacity()),
                    starving ? LOW_ENERGY_COLOR : ENERGY_COLOR, data.storedEnergy(), data.energyCapacity(), 3));
        }

        int width = BAR_WIDTH;
        int height = 0;
        for (Row row : rows) {
            width = Math.max(width, font.width(row.text()));
            height += row.height();
        }
        HudLayout.Spot spot = HudLayout.place(HudLayout.Element.STATUS, graphics.guiWidth(), graphics.guiHeight(), width, height);
        int y = spot.y();
        for (Row row : rows) {
            y += row.gap();
            graphics.drawString(font, row.text(), spot.line(width, font.width(row.text())), y, row.color(), true);
            if (row.max() >= 0) drawBar(graphics, spot.line(width, BAR_WIDTH), y + 10, row.value(), row.max(), row.color());
            y += row.height() - row.gap();
        }
    }

    private record Row(Component text, int color, int value, int max, int gap) {
        static Row text(Component text, int color) {
            return new Row(text, color, 0, -1, 0);
        }

        static Row bar(Component text, int color, int value, int max, int gap) {
            return new Row(text, color, value, max, gap);
        }

        int height() {
            return gap + (max >= 0 ? 13 : 10);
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
