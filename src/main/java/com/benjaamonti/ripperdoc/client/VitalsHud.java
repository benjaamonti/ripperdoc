package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.VitalsMath;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModEffects;
//? if <26.3 {
import com.mojang.blaze3d.systems.RenderSystem;
//?}
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
//? if <26.3 {
import net.minecraft.client.gui.LayeredDraw;
//?}
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Humanity and energy as part of the vanilla HUD. Lost humanity turns the health hearts to chrome, one heart at
 * a time, and a spent internal reactor's poisoning turns them to iridium. Stored energy is a row of charges just above the food bar, drawn the way vanilla draws food and air, and a
 * full borg, who no longer eats, sees batteries where the food was instead.
 */
public final class VitalsHud {
    private static final ResourceLocation HEART_CONTAINER = sprite("cyber_heart/container");
    private static final ResourceLocation HEART_CONTAINER_BLINKING = sprite("cyber_heart/container_blinking");
    private static final ResourceLocation HEART_FULL = sprite("cyber_heart/full");
    private static final ResourceLocation HEART_FULL_BLINKING = sprite("cyber_heart/full_blinking");
    private static final ResourceLocation HEART_HALF = sprite("cyber_heart/half");
    private static final ResourceLocation HEART_HALF_BLINKING = sprite("cyber_heart/half_blinking");

    private static final ResourceLocation POISONED_FULL = sprite("iridium_heart/full");
    private static final ResourceLocation POISONED_FULL_BLINKING = sprite("iridium_heart/full_blinking");
    private static final ResourceLocation POISONED_HALF = sprite("iridium_heart/half");
    private static final ResourceLocation POISONED_HALF_BLINKING = sprite("iridium_heart/half_blinking");

    private static final Icons CHARGES = new Icons("energy");
    private static final Icons BATTERIES = new Icons("battery");
    /** Batteries at or below this many half icons show red. */
    private static final int LOW_BATTERY = 4;

    // The heart row being drawn: vanilla draws it last heart first, each one starting with its container.
    private static boolean drawingHearts;
    private static int nextHeart;
    private static int healthHearts;
    private static int chromeHearts;
    private static boolean poisoned;

    private VitalsHud() {}

    private static ResourceLocation sprite(String name) {
        return Ripperdoc.id("hud/" + name);
    }

    private record Icons(ResourceLocation empty, ResourceLocation half, ResourceLocation full,
                         ResourceLocation emptyLow, ResourceLocation halfLow, ResourceLocation fullLow) {
        Icons(String kind) {
            this(sprite(kind + "/empty"), sprite(kind + "/half"), sprite(kind + "/full"),
                    sprite(kind + "/empty_low"), sprite(kind + "/half_low"), sprite(kind + "/full_low"));
        }
    }

    // --- Hearts ---

    public static void beginHearts(Player player, float maxHealth, int absorption) {
        CyberwareData data = player.getData(ModAttachments.CYBERWARE);
        healthHearts = Mth.ceil(maxHealth / 2.0);
        nextHeart = healthHearts + Mth.ceil(absorption / 2.0);
        if (!data.isInitialized()) {
            chromeHearts = 0;
        } else if (Hallucinations.glitching() && !data.isBorg()) {
            // A glitching mind can't tell what's left of it.
            chromeHearts = player.getRandom().nextInt(healthHearts + 1);
        } else {
            chromeHearts = VitalsMath.cyberHearts(data.humanity(), data.maxHumanity(), healthHearts, data.isBorg());
        }
        poisoned = player.hasEffect(ModEffects.IRIDIUM_POISONING);
        drawingHearts = chromeHearts > 0 || poisoned;
    }

    public static void endHearts() {
        drawingHearts = false;
    }

    /** Draws one heart in chrome if it is one of the lost ones. Absorption and status hearts stay vanilla. */
    public static boolean drawHeart(GuiGraphics graphics, Gui.HeartType type, int x, int y, boolean blinking, boolean half) {
        if (!drawingHearts) return false;
        if (type == Gui.HeartType.CONTAINER) nextHeart--;
        if (nextHeart < 0 || nextHeart >= healthHearts) return false;
        // A spent reactor's poisoning shows on every health heart, the way vanilla's poison and wither do.
        if (poisoned && type == Gui.HeartType.NORMAL) {
            ResourceLocation sprite = half ? (blinking ? POISONED_HALF_BLINKING : POISONED_HALF)
                    : (blinking ? POISONED_FULL_BLINKING : POISONED_FULL);
            //? if <26.3 {
            RenderSystem.enableBlend();
            //?}
            graphics.blitSprite(sprite, x, y, 9, 9);
            //? if <26.3 {
            RenderSystem.disableBlend();
            //?}
            return true;
        }
        if (nextHeart >= chromeHearts) return false;
        ResourceLocation sprite;
        if (type == Gui.HeartType.CONTAINER) {
            sprite = blinking ? HEART_CONTAINER_BLINKING : HEART_CONTAINER;
        } else if (type == Gui.HeartType.NORMAL) {
            sprite = half ? (blinking ? HEART_HALF_BLINKING : HEART_HALF) : (blinking ? HEART_FULL_BLINKING : HEART_FULL);
        } else {
            return false;
        }
        //? if <26.3 {
        RenderSystem.enableBlend();
        //?}
        graphics.blitSprite(sprite, x, y, 9, 9);
        //? if <26.3 {
        RenderSystem.disableBlend();
        //?}
        return true;
    }

    // --- Energy and batteries ---

    /**
     * The charge row above the food bar, for anyone whose body stores or needs energy but still eats. Reading your
     * own power takes a hudjack, hudlens or monovision, as it always has.
     */
    public static void renderEnergy(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = cameraPlayer(mc);
        if (player == null || mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        CyberwareData data = player.getData(ModAttachments.CYBERWARE);
        if (!data.isInitialized() || data.isBorg() || !CyberwareHud.hasHud(player)) return;
        if (data.energyCapacity() <= 0 && data.energyDemand() <= 0) return;
        drawRow(graphics, mc, player, CHARGES, VitalsMath.charge(data.storedEnergy(), data.energyCapacity()), starving(data));
    }

    /** Wraps vanilla's food row: a full borg gets batteries there instead. */
    public static LayeredDraw.Layer food(LayeredDraw.Layer vanilla) {
        return (graphics, delta) -> {
            if (!renderBatteries(graphics)) vanilla.render(graphics, delta);
        };
    }

    private static boolean renderBatteries(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        Player player = cameraPlayer(mc);
        if (player == null) return false;
        CyberwareData data = player.getData(ModAttachments.CYBERWARE);
        if (!data.isInitialized() || !data.isBorg()) return false;
        // Vanilla leaves this row to the mount's hearts while riding something alive.
        if (player.getVehicle() instanceof LivingEntity mount && mount.showVehicleHealth()) return true;
        int charge = VitalsMath.charge(data.storedEnergy(), data.energyCapacity());
        drawRow(graphics, mc, player, BATTERIES, charge, starving(data) || charge <= LOW_BATTERY);
        return true;
    }

    private static boolean starving(CyberwareData data) {
        return data.energyDemand() > data.energyProduction() + data.storedEnergy();
    }

    /** Ten icons from the right edge of the hotbar leftwards, like food; they shiver when the body runs short. */
    private static void drawRow(GuiGraphics graphics, Minecraft mc, Player player, Icons icons, int charge, boolean low) {
        //? if >=26.3 {
        /*net.minecraft.client.gui.Hud gui = mc.gui.hud;
        *///?} else {
        Gui gui = mc.gui;
        //?}
        int right = graphics.guiWidth() / 2 + 91;
        int top = graphics.guiHeight() - gui.rightHeight;
        //? if <26.3 {
        RenderSystem.enableBlend();
        //?}
        for (int i = 0; i < 10; i++) {
            int x = right - i * 8 - 9;
            int y = top;
            if (low && player.tickCount % (charge * 3 + 1) == 0) y += player.getRandom().nextInt(3) - 1;
            graphics.blitSprite(low ? icons.emptyLow() : icons.empty(), x, y, 9, 9);
            if (i * 2 + 1 < charge) {
                graphics.blitSprite(low ? icons.fullLow() : icons.full(), x, y, 9, 9);
            } else if (i * 2 + 1 == charge) {
                graphics.blitSprite(low ? icons.halfLow() : icons.half(), x, y, 9, 9);
            }
        }
        //? if <26.3 {
        RenderSystem.disableBlend();
        //?}
        gui.rightHeight += 10;
    }

    private static Player cameraPlayer(Minecraft mc) {
        return mc.getCameraEntity() instanceof Player player ? player : null;
    }
}
