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
 * Status lines, in the bottom-left corner unless moved: the arm weapon's ammo, the cyberdeck's RAM and, with a
 * hudjack, hudlens or monovision, short notifications. Humanity and energy live in the vanilla HUD instead
 * (see {@link VitalsHud}).
 */
public final class CyberwareHud {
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
        if (!HudLayout.shown(HudLayout.Element.STATUS)) return;

        // Top to bottom: notifications, arm cannon or machine gun, RAM.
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

        if (rows.isEmpty()) return;

        int width = 0;
        int height = 0;
        for (Row row : rows) {
            width = Math.max(width, font.width(row.text()));
            height += row.height();
        }
        HudLayout.Spot spot = HudLayout.place(HudLayout.Element.STATUS, graphics.guiWidth(), graphics.guiHeight(), width, height);
        int y = spot.y();
        for (Row row : rows) {
            graphics.drawString(font, row.text(), spot.line(width, font.width(row.text())), y, row.color(), true);
            y += row.height();
        }
    }

    private record Row(Component text, int color) {
        static Row text(Component text, int color) {
            return new Row(text, color);
        }

        int height() {
            return 10;
        }
    }

    /** A working hudjack (on cybereyes), monovision or hudlens. */
    public static boolean hasHud(Player player) {
        return Implants.isActive(player, ModItems.HUDJACK) || Implants.isActive(player, ModItems.MONOVISION)
                || Implants.isActive(player, ModItems.HUDLENS);
    }
}
