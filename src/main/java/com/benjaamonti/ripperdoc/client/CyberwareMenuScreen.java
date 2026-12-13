package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.network.ModNetwork;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A ring of the implants that can be switched on and off, plus zoom and the crafting grid.
 * Hold the menu key, point at an entry and let go; or click entries while it's open.
 */
public class CyberwareMenuScreen extends Screen {
    private static final int BOX = 22;
    private static final int ON = 0xFF40D0A0;
    private static final int OFF = 0xFF606870;
    private static final int HOVER = 0xFFFFFFFF;
    private static final int BACKGROUND = 0xC0101418;
    private static final int TEXT = 0xFFC8D0D8;
    private static final int DIM = 0x50000000;

    private record Option(ItemStack icon, Runnable action, Kind kind, int slot, int index) {}

    private enum Kind { TOGGLE, ZOOM, CRAFTING }

    private final List<Option> options = new ArrayList<>();
    private final boolean heldOpen;
    private int hovered = -1;

    public CyberwareMenuScreen(boolean heldOpen) {
        super(Component.translatable("ripperdoc.menu.title"));
        this.heldOpen = heldOpen;
    }

    /** True if the player has anything this menu could show. */
    public static boolean hasOptions(Player player) {
        CyberwareData data = CyberwareManager.data(player);
        if (!data.isInitialized()) return false;
        for (CyberwareData.Entry entry : data.entries()) {
            if (entry.stack().getItem() instanceof ImplantItem implant && implant.isToggleable()) return true;
        }
        return Zoom.available(player) || Implants.isActive(player, ModItems.FINE_MANIPULATORS);
    }

    @Override
    protected void init() {
        options.clear();
        Player player = minecraft.player;
        if (player == null) return;
        for (CyberwareData.Entry entry : CyberwareManager.data(player).entries()) {
            if (entry.stack().getItem() instanceof ImplantItem implant && implant.isToggleable()) {
                int slot = entry.slot().ordinal();
                int index = entry.index();
                options.add(new Option(entry.stack(), () -> PacketDistributor.sendToServer(new ModNetwork.ToggleImplant(slot, index)),
                        Kind.TOGGLE, slot, index));
            }
        }
        if (Zoom.available(player)) {
            options.add(new Option(new ItemStack(ModItems.DISTANCE_ENHANCER.get()), () -> Zoom.cycle(Screen.hasShiftDown()), Kind.ZOOM, -1, -1));
        }
        if (Implants.isActive(player, ModItems.FINE_MANIPULATORS)) {
            options.add(new Option(new ItemStack(ModItems.FINE_MANIPULATORS.get()), () -> {
                PacketDistributor.sendToServer(ModNetwork.Action.Kind.OPEN_CRAFTING.payload());
                onClose();
            }, Kind.CRAFTING, -1, -1));
        }
    }

    private int radius() {
        return Math.max(36, options.size() * 9);
    }

    private int optionX(int i) {
        double angle = Math.PI * 2 * i / options.size() - Math.PI / 2;
        return width / 2 + (int) Math.round(Math.cos(angle) * radius()) - BOX / 2;
    }

    private int optionY(int i) {
        double angle = Math.PI * 2 * i / options.size() - Math.PI / 2;
        return height / 2 + (int) Math.round(Math.sin(angle) * radius()) - BOX / 2;
    }

    private int optionAt(double mouseX, double mouseY) {
        for (int i = 0; i < options.size(); i++) {
            int x = optionX(i);
            int y = optionY(i);
            if (mouseX >= x && mouseX < x + BOX && mouseY >= y && mouseY < y + BOX) return i;
        }
        return -1;
    }

    /** The live copy of an installed implant, so the ring shows its current state. */
    private ItemStack current(Option option) {
        if (option.kind() != Kind.TOGGLE || minecraft.player == null) return option.icon();
        for (CyberwareData.Entry entry : CyberwareManager.data(minecraft.player).entries()) {
            if (entry.slot().ordinal() == option.slot() && entry.index() == option.index()) return entry.stack();
        }
        return option.icon();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (options.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("ripperdoc.menu.empty"), width / 2, height / 2 - 4, TEXT);
            return;
        }
        hovered = optionAt(mouseX, mouseY);
        for (int i = 0; i < options.size(); i++) {
            Option option = options.get(i);
            ItemStack stack = current(option);
            boolean on = option.kind() != Kind.TOGGLE || ImplantItem.isEnabled(stack);
            int x = optionX(i);
            int y = optionY(i);
            int border = i == hovered ? HOVER : on ? ON : OFF;
            graphics.fill(x, y, x + BOX, y + BOX, border);
            graphics.fill(x + 1, y + 1, x + BOX - 1, y + BOX - 1, BACKGROUND);
            graphics.renderItem(stack, x + 3, y + 3);
        }
        if (hovered >= 0) {
            Option option = options.get(hovered);
            ItemStack stack = current(option);
            Component name = switch (option.kind()) {
                case TOGGLE -> stack.getHoverName().copy().append(" ").append(Component.translatable(
                        ImplantItem.isEnabled(stack) ? "ripperdoc.menu.on" : "ripperdoc.menu.off"));
                case ZOOM -> Zoom.label();
                case CRAFTING -> Component.translatable("ripperdoc.menu.crafting");
            };
            graphics.drawCenteredString(font, name, width / 2, height / 2 - 4, HOVER);
        } else {
            graphics.drawCenteredString(font, title, width / 2, height / 2 - 4, TEXT);
        }
    }

    /** A light dim instead of the menu blur, so the world stays visible while picking. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, DIM);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int i = optionAt(mouseX, mouseY);
        if (i >= 0) {
            options.get(i).action().run();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (heldOpen && KeyBinds.MENU.matches(keyCode, scanCode)) {
            if (hovered >= 0 && hovered < options.size()) options.get(hovered).action().run();
            onClose();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!heldOpen && KeyBinds.MENU.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
