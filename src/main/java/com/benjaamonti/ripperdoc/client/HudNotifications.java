package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.implant.BrainEffects;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Short messages shown on the HUD for a few seconds. */
public final class HudNotifications {
    public static final int SHOW_TICKS = 100;
    private static final int MAX = 4;

    public record Notification(Component text, int color, long shownAt) {}

    private static final Deque<Notification> SHOWN = new ArrayDeque<>();
    private static Boolean lightArmor;

    private HudNotifications() {}

    public static void add(Component text, int color) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        SHOWN.addFirst(new Notification(text, color, mc.level.getGameTime()));
        while (SHOWN.size() > MAX) SHOWN.removeLast();
    }

    public static void dodged() {
        add(Component.translatable("ripperdoc.hud.dodged"), 0xFF60E0A0);
    }

    public static Iterable<Notification> shown() {
        return SHOWN;
    }

    /** Drops old messages and watches the armor the threat matrix cares about. */
    static void tick(Player player) {
        long now = player.level().getGameTime();
        SHOWN.removeIf(n -> now - n.shownAt() > SHOW_TICKS || now < n.shownAt());

        if (!Implants.isInstalled(player, ModItems.THREAT_MATRIX)) {
            lightArmor = null;
            return;
        }
        boolean light = true;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) continue;
            ItemStack worn = player.getItemBySlot(slot);
            if (!worn.isEmpty() && BrainEffects.isHeavy(worn)) light = false;
        }
        if (lightArmor != null && lightArmor != light) {
            add(Component.translatable(light ? "ripperdoc.hud.armor.light" : "ripperdoc.hud.armor.heavy"),
                    light ? 0xFF60E0A0 : 0xFFE06040);
        }
        lightArmor = light;
    }

    static void clear() {
        SHOWN.clear();
        lightArmor = null;
    }
}
