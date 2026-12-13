package com.benjaamonti.ripperdoc.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

/** What the mods list opens: NeoForge's settings screen and the HUD editor. */
public final class RipperdocConfigScreen extends Screen {
    private final ModContainer mod;
    private final Screen parent;

    public RipperdocConfigScreen(ModContainer mod, Screen parent) {
        super(Component.translatable("ripperdoc.config_screen.title"));
        this.mod = mod;
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 34;
        addRenderableWidget(Button.builder(Component.translatable("ripperdoc.config_screen.settings"),
                button -> minecraft.setScreen(new ConfigurationScreen(mod, this))).bounds(x, y, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("ripperdoc.hud_editor.open"),
                button -> minecraft.setScreen(new HudEditorScreen(this))).bounds(x, y + 24, 200, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(x, y + 56, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 56, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
