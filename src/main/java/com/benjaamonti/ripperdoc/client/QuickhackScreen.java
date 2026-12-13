package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.netrun.NetrunNetwork;
import com.benjaamonti.ripperdoc.netrun.Quickhack;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Picks a quickhack for the target under the crosshair. The game keeps running behind it. */
public class QuickhackScreen extends Screen {
    private static final int WIDTH = 180;
    private static final int ROW = 22;
    private static final int ICON = 20;

    private final NetrunNetwork.Menu menu;
    private int left;
    private int top;
    private int iconsTop;

    public QuickhackScreen(NetrunNetwork.Menu menu) {
        super(Component.translatable("ripperdoc.netrun.menu"));
        this.menu = menu;
    }

    @Override
    protected void init() {
        int rows = menu.options().size();
        int height = 34 + rows * ROW + (menu.implants().isEmpty() ? 0 : 16 + ICON + 6);
        left = (width - WIDTH) / 2;
        top = (this.height - height) / 2;
        int y = top + 30;
        for (NetrunNetwork.Option option : menu.options()) {
            Quickhack hack = Quickhack.byId(option.hack());
            if (hack == null) continue;
            Component label = Component.translatable("ripperdoc.netrun.option", hack.displayName(), option.ram());
            Button button = Button.builder(label, b -> cast(hack, -1))
                    .bounds(left + 8, y, WIDTH - 16, 20)
                    .tooltip(Tooltip.create(hack.description()))
                    .build();
            button.active = option.available();
            addRenderableWidget(button);
            y += ROW;
        }
        iconsTop = y + 14;
    }

    private void cast(Quickhack hack, int implant) {
        PacketDistributor.sendToServer(new NetrunNetwork.Cast(menu.entityId(), hack.id(), implant));
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, Component.literal(menu.targetName()), width / 2, top + 6, 0xFF40D0E0);
        graphics.drawCenteredString(font, Component.translatable("ripperdoc.netrun.ram", menu.ram(), menu.maxRam()),
                width / 2, top + 17, 0xFFB0B0B0);
        List<ItemStack> implants = menu.implants();
        if (implants.isEmpty()) return;
        graphics.drawString(font, Component.translatable("ripperdoc.netrun.shutdown_pick"), left + 8, iconsTop - 11, 0xFFE0A040);
        int perRow = (WIDTH - 16) / ICON;
        for (int i = 0; i < implants.size() && i < perRow; i++) {
            int x = left + 8 + i * ICON;
            boolean hover = mouseX >= x && mouseX < x + ICON && mouseY >= iconsTop && mouseY < iconsTop + ICON;
            graphics.fill(x, iconsTop, x + ICON - 2, iconsTop + ICON - 2, hover ? 0xC040D0E0 : 0x80303840);
            graphics.renderItem(implants.get(i), x + 1, iconsTop + 1);
            if (hover) {
                graphics.renderTooltip(font, List.of(implants.get(i).getHoverName(),
                        Component.translatable("ripperdoc.netrun.option", Quickhack.SHUTDOWN.displayName(), shutdownCost())),
                        java.util.Optional.empty(), mouseX, mouseY);
            }
        }
    }

    private int shutdownCost() {
        return Math.max(1, Quickhack.SHUTDOWN.ram() - 1);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int bottom = iconsTop + (menu.implants().isEmpty() ? -8 : ICON + 4);
        graphics.fill(left, top, left + WIDTH, bottom, 0xD0101418);
        graphics.renderOutline(left, top, WIDTH, bottom - top, 0xFF40D0E0);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        List<ItemStack> implants = menu.implants();
        if (!implants.isEmpty() && mouseY >= iconsTop && mouseY < iconsTop + ICON && mouseX >= left + 8) {
            int i = (int) ((mouseX - left - 8) / ICON);
            if (i >= 0 && i < implants.size() && menu.ram() >= shutdownCost()) {
                cast(Quickhack.SHUTDOWN, i);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
