package com.benjaamonti.ripperdoc.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.benjaamonti.ripperdoc.RipperdocClientConfig;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Lets the player drag the HUD pieces where they want them. A piece is tied to the nearest corner,
 * edge or the center when dropped, so it keeps its place on other window sizes.
 */
public final class HudEditorScreen extends Screen {
    private static final int FRAME = 0xFF30C0E0;
    private static final int SELECTED = 0xFFF0E040;
    private static final int HIDDEN = 0xFF606060;
    private static final int FILL = 0xA010303C;
    private static final int GUIDE = 0x30FFFFFF;
    private static final int SNAP = 4;

    @Nullable
    private final Screen parent;
    private final Map<HudLayout.Element, HudLayout.Placement> placements = new EnumMap<>(HudLayout.Element.class);
    @Nullable
    private HudLayout.Element dragging;
    @Nullable
    private HudLayout.Element selected;
    private int grabX;
    private int grabY;

    public HudEditorScreen(@Nullable Screen parent) {
        super(Component.translatable("ripperdoc.hud_editor.title"));
        this.parent = parent;
        for (HudLayout.Element element : HudLayout.Element.values()) placements.put(element, RipperdocClientConfig.hud(element));
    }

    @Override
    protected void init() {
        // Above the hearts, clear of the pieces' usual places.
        int y = height - 64;
        addRenderableWidget(Button.builder(Component.translatable("ripperdoc.hud_editor.reset"), button -> {
            for (HudLayout.Element element : HudLayout.Element.values()) placements.put(element, element.defaults());
        }).bounds(width / 2 - 82, y, 80, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 + 2, y, 80, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.fill(width / 3, 0, width / 3 + 1, height, GUIDE);
        graphics.fill(width * 2 / 3, 0, width * 2 / 3 + 1, height, GUIDE);
        graphics.fill(0, height / 3, width, height / 3 + 1, GUIDE);
        graphics.fill(0, height * 2 / 3, width, height * 2 / 3 + 1, GUIDE);

        int ty = 8;
        graphics.drawCenteredString(font, title, width / 2, ty, 0xFFFFFFFF);
        ty += 12;
        for (Component help : new Component[]{Component.translatable("ripperdoc.hud_editor.help"),
                Component.translatable("ripperdoc.hud_editor.help_more")}) {
            ty = text(graphics, help, width / 2, ty + 1, helpWidth(), 0xFFB0B0B0, true);
        }

        // The pieces go on top, so none hides behind the text or the buttons.
        for (HudLayout.Element element : HudLayout.Element.values()) {
            HudLayout.Placement placement = placements.get(element);
            int left = placement.left(element, width);
            int top = placement.top(element, height);
            int color = element == selected || element == dragging ? SELECTED : placement.shown() ? FRAME : HIDDEN;
            graphics.fill(left, top, left + element.width, top + element.height, FILL);
            graphics.renderOutline(left, top, element.width, element.height, color);
            int cy = text(graphics, Component.translatable("ripperdoc.hud_editor." + element.key),
                    left + element.width / 2, top + 4, element.width - 6, color, false);
            if (!placement.shown()) text(graphics, Component.translatable("ripperdoc.hud_editor.hidden"),
                    left + element.width / 2, cy + 2, element.width - 6, HIDDEN, false);
        }
    }

    private int helpWidth() {
        return Math.min(220, width / 3 + 40);
    }

    /** Draws wrapped, centered text and returns where the next line would start. */
    private int text(GuiGraphics graphics, Component text, int centerX, int y, int maxWidth, int color, boolean shadow) {
        for (var line : font.split(text, Math.max(20, maxWidth))) {
            graphics.drawString(font, line, centerX - font.width(line) / 2, y, color, shadow);
            y += 10;
        }
        return y;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // In a world, keep the game visible so the pieces can be lined up with it.
        if (minecraft == null || minecraft.level == null) super.renderBackground(graphics, mouseX, mouseY, partialTick);
    }

    @Nullable
    private HudLayout.Element at(double mouseX, double mouseY) {
        HudLayout.Element[] elements = HudLayout.Element.values();
        for (int i = elements.length - 1; i >= 0; i--) {
            HudLayout.Element element = elements[i];
            HudLayout.Placement placement = placements.get(element);
            int left = placement.left(element, width);
            int top = placement.top(element, height);
            if (mouseX >= left && mouseX < left + element.width && mouseY >= top && mouseY < top + element.height) return element;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        HudLayout.Element element = at(mouseX, mouseY);
        selected = element;
        if (element == null) return super.mouseClicked(mouseX, mouseY, button);
        HudLayout.Placement placement = placements.get(element);
        if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            placements.put(element, new HudLayout.Placement(!placement.shown(), placement.anchor(), placement.x(), placement.y()));
            return true;
        }
        dragging = element;
        grabX = (int) mouseX - placement.left(element, width);
        grabY = (int) mouseY - placement.top(element, height);
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging == null) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        HudLayout.Element element = dragging;
        int left = snap((int) mouseX - grabX, width - element.width);
        int top = snap((int) mouseY - grabY, height - element.height);
        moveTo(element, left, top);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (selected != null) {
            int step = Screen.hasShiftDown() ? 10 : 1;
            int dx = keyCode == InputConstants.KEY_LEFT ? -step : keyCode == InputConstants.KEY_RIGHT ? step : 0;
            int dy = keyCode == InputConstants.KEY_UP ? -step : keyCode == InputConstants.KEY_DOWN ? step : 0;
            if (dx != 0 || dy != 0) {
                HudLayout.Placement placement = placements.get(selected);
                moveTo(selected, placement.left(selected, width) + dx, placement.top(selected, height) + dy);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void moveTo(HudLayout.Element element, int left, int top) {
        left = Math.max(0, Math.min(left, width - element.width));
        top = Math.max(0, Math.min(top, height - element.height));
        placements.put(element, HudLayout.Placement.around(placements.get(element).shown(), element, left, top, width, height));
    }

    /** Lines a box up a few pixels from the screen's edge when it comes close. */
    private static int snap(int position, int far) {
        if (position <= SNAP * 2) return SNAP;
        if (position >= far - SNAP * 2) return far - SNAP;
        return position;
    }

    @Override
    public void onClose() {
        RipperdocClientConfig.saveHud(placements);
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
