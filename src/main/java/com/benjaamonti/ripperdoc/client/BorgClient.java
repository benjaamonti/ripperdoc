package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.borg.BorgState;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** What the borg conversion looks like from inside: the surgery's countdown, the trial's clock and a shutdown. */
public final class BorgClient {
    private static final int SURGERY_COLOR = 0xFFC070FF;
    private static final int TRIAL_COLOR = 0xFFFF4050;
    private static final int BAR_WIDTH = 140;

    private BorgClient() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || player.isSpectator()) return;
        BorgState state = player.getData(ModAttachments.BORG);
        Font font = mc.font;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        if (state.isShutDown()) {
            graphics.fill(0, 0, width, height, 0xE0000000);
            Component title = Component.translatable("ripperdoc.borg.hud.shutdown").withStyle(ChatFormatting.BOLD);
            Component line = Component.translatable("ripperdoc.borg.hud.rebooting", state.shutdownLeft());
            graphics.drawCenteredString(font, title, width / 2, height / 2 - 12, 0xFFFF5050);
            // A blinking cursor, like a terminal waiting for the system to come back.
            boolean cursor = (player.tickCount / 10) % 2 == 0;
            graphics.drawCenteredString(font, Component.literal(line.getString() + (cursor ? " _" : "  ")), width / 2, height / 2 + 2,
                    0xFFB0B0B0);
            return;
        }
        if (mc.options.hideGui) return;

        switch (state.stage()) {
            case SURGERY -> drawClock(graphics, font, width,
                    Component.translatable("ripperdoc.borg.hud.surgery", state.secondsLeft()), SURGERY_COLOR, state);
            case TRIAL -> drawClock(graphics, font, width,
                    Component.translatable("ripperdoc.borg.hud.trial", clock(state.secondsLeft()), state.wavesSent(), state.totalWaves()),
                    TRIAL_COLOR, state);
            default -> {
            }
        }
    }

    private static void drawClock(GuiGraphics graphics, Font font, int width, Component text, int color, BorgState state) {
        int y = 24;
        graphics.drawCenteredString(font, text, width / 2, y, color);
        int x = width / 2 - BAR_WIDTH / 2;
        graphics.fill(x - 1, y + 11, x + BAR_WIDTH + 1, y + 15, 0xA0101418);
        int filled = state.totalSeconds() <= 0 ? 0 : BAR_WIDTH * state.elapsed() / state.totalSeconds();
        graphics.fill(x, y + 12, x + filled, y + 14, color);
    }

    private static String clock(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
