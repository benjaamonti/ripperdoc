//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.compat;

import java.util.List;
import java.util.Optional;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

// The GuiGraphics calls this mod makes, on top of GuiGraphicsExtractor. The build points them here.
public final class Gui {
    private Gui() {}

    // Text with no alpha used to be drawn opaque; now it isn't drawn at all.
    private static int opaque(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }

    public static int drawString(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        return drawString(g, font, text, x, y, color, true);
    }

    public static int drawString(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color, boolean shadow) {
        g.text(font, text, x, y, opaque(color), shadow);
        return x + font.width(text) + (shadow ? 1 : 0);
    }

    public static int drawString(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color) {
        return drawString(g, font, text, x, y, color, true);
    }

    public static int drawString(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color, boolean shadow) {
        g.text(font, text, x, y, opaque(color), shadow);
        return x + font.width(text) + (shadow ? 1 : 0);
    }

    public static int drawString(GuiGraphicsExtractor g, Font font, FormattedCharSequence text, int x, int y, int color) {
        return drawString(g, font, text, x, y, color, true);
    }

    public static int drawString(GuiGraphicsExtractor g, Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        g.text(font, text, x, y, opaque(color), shadow);
        return x + font.width(text) + (shadow ? 1 : 0);
    }

    public static void drawCenteredString(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        g.centeredText(font, text, x, y, opaque(color));
    }

    public static void drawCenteredString(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color) {
        g.centeredText(font, text, x, y, opaque(color));
    }

    public static void drawCenteredString(GuiGraphicsExtractor g, Font font, FormattedCharSequence text, int x, int y, int color) {
        g.centeredText(font, text, x, y, opaque(color));
    }

    public static void renderTooltip(GuiGraphicsExtractor g, Font font, Component text, int x, int y) {
        g.setTooltipForNextFrame(font, text, x, y);
    }

    public static void renderTooltip(GuiGraphicsExtractor g, Font font, ItemStack stack, int x, int y) {
        g.setTooltipForNextFrame(font, stack, x, y);
    }

    public static void renderTooltip(GuiGraphicsExtractor g, Font font, List<Component> lines,
                                     Optional<TooltipComponent> image, int x, int y) {
        g.setTooltipForNextFrame(font, lines, image, x, y);
    }

    public static void renderItem(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
        g.item(stack, x, y);
    }

    public static void renderOutline(GuiGraphicsExtractor g, int x, int y, int width, int height, int color) {
        g.outline(x, y, width, height, color);
    }

    public static void blitSprite(GuiGraphicsExtractor g, ResourceLocation sprite, int x, int y, int width, int height) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
    }

    public static void blitSprite(GuiGraphicsExtractor g, ResourceLocation sprite, int spriteWidth, int spriteHeight,
                                  int u, int v, int x, int y, int width, int height) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, spriteWidth, spriteHeight, u, v, x, y, width, height);
    }

    public static void blitSprite(GuiGraphicsExtractor g, RenderPipeline pipeline, ResourceLocation sprite, int x, int y,
                                  int width, int height) {
        g.blitSprite(pipeline, sprite, x, y, width, height);
    }

    public static void blitSprite(GuiGraphicsExtractor g, RenderPipeline pipeline, ResourceLocation sprite, int spriteWidth,
                                  int spriteHeight, int u, int v, int x, int y, int width, int height) {
        g.blitSprite(pipeline, sprite, spriteWidth, spriteHeight, u, v, x, y, width, height);
    }

    public static void blit(GuiGraphicsExtractor g, ResourceLocation texture, int x, int y, float u, float v,
                            int width, int height, int textureWidth, int textureHeight) {
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight);
    }
}
*///?}
