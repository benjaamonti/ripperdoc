package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.optics.Biomonitor;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** The biomonitor's readout of whatever its user is looking at, beside the crosshair. */
public final class BiomonitorHud {
    private static final int SCAN_INTERVAL = 10;
    private static final int MAX_IMPLANT_LINES = 8;
    private static final int PANEL = 0xB0081014;
    private static final int FRAME = 0xFF30C060;
    private static final int TEXT = 0xFF80F0A0;
    private static final int DIM = 0xFF50A070;
    private static final int HEALTH = 0xFFE04848;
    private static final int HUMANITY = 0xFFE0A030;
    private static final int[] PSYCHOSIS = {0xFFE07020, 0xFFD03030, 0xFFFF2020};

    @Nullable
    private static LivingEntity target;
    @Nullable
    private static Biomonitor.Report report;
    private static int cooldown;

    private BiomonitorHud() {}

    static void tick(Player player) {
        if (!Implants.isActive(player, ModItems.BIOMONITOR)) {
            clear();
            return;
        }
        LivingEntity seen = lookedAt(player);
        if (seen != target) {
            target = seen;
            report = null;
            cooldown = 0;
        }
        if (target != null && --cooldown <= 0) {
            cooldown = SCAN_INTERVAL;
            PacketDistributor.sendToServer(new Biomonitor.Scan(target.getId()));
        }
    }

    public static void receive(Biomonitor.Report incoming) {
        if (target != null && incoming.entityId() == target.getId()) report = incoming;
    }

    static void clear() {
        target = null;
        report = null;
        cooldown = 0;
    }

    @Nullable
    private static LivingEntity lookedAt(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0f);
        Vec3 end = eye.add(look.scale(Biomonitor.RANGE));
        HitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        AABB area = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, area,
                entity -> entity instanceof LivingEntity && !entity.isSpectator() && entity.isAlive() && !entity.isInvisibleTo(player),
                eye.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity seen = target;
        if (seen == null || mc.player == null || mc.options.hideGui || !seen.isAlive()
                || !HudLayout.shown(HudLayout.Element.BIOMONITOR)) return;
        Font font = mc.font;

        List<Line> lines = new ArrayList<>();
        lines.add(new Line(Component.translatable("ripperdoc.biomonitor.subject", seen.getDisplayName()), TEXT));
        float health = seen.getMaxHealth() > 0 ? seen.getHealth() / seen.getMaxHealth() : 0f;
        lines.add(new Line(Component.translatable("ripperdoc.biomonitor.health",
                format(seen.getHealth()), format(seen.getMaxHealth())), TEXT, health, HEALTH));
        lines.add(new Line(Component.translatable("ripperdoc.biomonitor.armor", format(seen.getAttributeValue(Attributes.ARMOR))), TEXT));

        Biomonitor.Report data = report;
        if (data == null) {
            lines.add(new Line(Component.translatable("ripperdoc.biomonitor.scanning"), DIM));
        } else {
            data.mind().ifPresent(mind -> {
                float left = mind.maxHumanity() > 0 ? (float) mind.humanity() / mind.maxHumanity() : 0f;
                int level = Math.min(mind.psychosis(), 3);
                lines.add(new Line(Component.translatable("ripperdoc.biomonitor.humanity", mind.humanity(), mind.maxHumanity()),
                        HUMANITY, left, level > 0 ? PSYCHOSIS[level - 1] : HUMANITY));
                lines.add(new Line(Component.translatable("ripperdoc.biomonitor.mind",
                        Component.translatable("ripperdoc.biomonitor.mind." + Math.max(level, 0))),
                        level > 0 ? PSYCHOSIS[level - 1] : TEXT));
            });
            if (data.food() >= 0) {
                lines.add(new Line(Component.translatable("ripperdoc.biomonitor.hunger", data.food(), format(data.saturation())), TEXT));
            }
            lines.add(new Line(Component.translatable("ripperdoc.biomonitor.effects"), TEXT));
            if (data.effects().isEmpty()) lines.add(new Line(Component.translatable("ripperdoc.biomonitor.none"), DIM));
            for (Biomonitor.Effect effect : data.effects()) lines.add(new Line(effectLine(effect), DIM));
            lines.add(new Line(Component.translatable("ripperdoc.biomonitor.implants"), TEXT));
            if (data.implants().isEmpty()) lines.add(new Line(Component.translatable("ripperdoc.biomonitor.none"), DIM));
            Map<String, Integer> counts = new LinkedHashMap<>();
            Map<String, Component> names = new LinkedHashMap<>();
            for (ItemStack stack : data.implants()) {
                String key = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                counts.merge(key, 1, Integer::sum);
                names.putIfAbsent(key, stack.getHoverName());
            }
            int shown = 0;
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                if (shown++ == MAX_IMPLANT_LINES) {
                    lines.add(new Line(Component.translatable("ripperdoc.biomonitor.more", counts.size() - MAX_IMPLANT_LINES), DIM));
                    break;
                }
                Component name = names.get(entry.getKey());
                lines.add(new Line(entry.getValue() > 1
                        ? Component.translatable("ripperdoc.biomonitor.implant_multiple", name, entry.getValue())
                        : Component.translatable("ripperdoc.biomonitor.implant", name), DIM));
            }
        }

        int width = 0;
        for (Line line : lines) width = Math.max(width, font.width(line.text()));
        int height = lines.size() * 10 + 10;
        HudLayout.Spot spot = HudLayout.place(HudLayout.Element.BIOMONITOR, graphics.guiWidth(), graphics.guiHeight(), width + 10, height);
        int x = spot.x();
        int y = spot.y();
        graphics.fill(x, y, x + width + 10, y + height, PANEL);
        graphics.fill(x, y, x + 2, y + height, FRAME);
        graphics.fill(x, y, x + 12, y + 1, FRAME);
        graphics.fill(x, y + height - 1, x + 12, y + height, FRAME);

        int ty = y + 5;
        for (Line line : lines) {
            graphics.drawString(font, line.text(), x + 6, ty, line.color(), true);
            ty += 10;
            if (line.bar() >= 0) {
                graphics.fill(x + 6, ty - 2, x + 6 + width, ty - 1, 0xFF301010);
                graphics.fill(x + 6, ty - 2, x + 6 + Math.round(width * Mth.clamp(line.bar(), 0f, 1f)), ty - 1, line.barColor());
            }
        }
    }

    private static Component effectLine(Biomonitor.Effect effect) {
        ResourceLocation id = ResourceLocation.tryParse(effect.id());
        MobEffect type = id == null ? null : BuiltInRegistries.MOB_EFFECT.get(id);
        Component name = type == null ? Component.literal(effect.id()) : type.getDisplayName();
        Component time = effect.duration() < 0
                ? Component.translatable("ripperdoc.biomonitor.infinite")
                : Component.literal(StringUtil.formatTickDuration(effect.duration(), 20f));
        return effect.amplifier() > 0
                ? Component.translatable("ripperdoc.biomonitor.effect_amplified", name,
                        Component.translatable("enchantment.level." + (effect.amplifier() + 1)), time)
                : Component.translatable("ripperdoc.biomonitor.effect", name, time);
    }

    private static String format(double value) {
        return value == Math.floor(value) ? Integer.toString((int) value) : String.format("%.1f", value);
    }

    /** One line of the readout, with a thin bar under it when bar is 0 to 1. */
    private record Line(Component text, int color, float bar, int barColor) {
        Line(Component text, int color) {
            this(text, color, -1f, 0);
        }
    }
}
