package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.npc.RipperdocPrices;
import com.benjaamonti.ripperdoc.npc.RipperdocService;
import com.benjaamonti.ripperdoc.npc.RipperdocService.Quote;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** A ripperdoc's quote for putting in the implant the player is holding. */
public class RipperdocQuoteScreen extends Screen {
    private static final int WIDTH = 236;
    private static final int CYAN = 0xFF5FE0F0;
    private static final int TEXT = 0xFFD8E0E8;
    private static final int DIM = 0xFF8A96A4;

    private final Quote quote;
    private final Component doctor;
    private int top;
    private int panelHeight;

    public RipperdocQuoteScreen(Quote quote, Component doctor) {
        super(Component.translatable("ripperdoc.npc.quote.title"));
        this.quote = quote;
        this.doctor = doctor;
    }

    public static void open(Quote quote) {
        Minecraft mc = Minecraft.getInstance();
        Entity npc = mc.level == null ? null : mc.level.getEntity(quote.npcId());
        mc.setScreen(new RipperdocQuoteScreen(quote, npc == null ? Component.translatable("entity.ripperdoc.ripperdoc") : npc.getDisplayName()));
    }

    private static int have(ItemStack cost) {
        var player = Minecraft.getInstance().player;
        return player == null ? 0 : RipperdocPrices.have(player, cost.getItem());
    }

    private boolean canAfford() {
        var player = Minecraft.getInstance().player;
        return player != null && RipperdocPrices.canPay(player, quote.price());
    }

    private List<Line> lines() {
        List<Line> lines = new ArrayList<>();
        lines.add(new Line(Component.translatable("ripperdoc.npc.quote.offer", doctor, quote.implant().getHoverName()), TEXT));
        if (quote.price().isEmpty()) {
            lines.add(new Line(Component.translatable("ripperdoc.npc.quote.free"), TEXT));
        } else {
            lines.add(new Line(Component.translatable("ripperdoc.npc.quote.price"), TEXT));
            for (ItemStack cost : quote.price()) {
                int have = have(cost);
                lines.add(new Line(Component.translatable("ripperdoc.npc.quote.cost", cost.getCount(), cost.getHoverName(), have),
                        have >= cost.getCount() ? TEXT : 0xFFFF6060));
            }
        }
        int after = quote.humanityAfter();
        int color = after < quote.maxHumanity() / 4 ? 0xFFFF6060 : after < quote.maxHumanity() / 2 ? 0xFFE0A030 : TEXT;
        lines.add(new Line(Component.translatable("ripperdoc.npc.quote.humanity", quote.humanityNow(), after, quote.maxHumanity()), color));
        if (quote.streetExtra() > 0) {
            lines.add(new Line(Component.translatable("ripperdoc.npc.quote.street", quote.streetExtra()), 0xFFE0A030));
        }
        if (!quote.returned().isEmpty()) {
            MutableComponent back = Component.empty();
            for (int i = 0; i < quote.returned().size(); i++) {
                if (i > 0) back.append(", ");
                back.append(quote.returned().get(i).getHoverName());
            }
            lines.add(new Line(Component.translatable("ripperdoc.npc.quote.returned", back), DIM));
        }
        lines.add(new Line(Component.translatable("ripperdoc.npc.quote.after"), DIM));
        return lines;
    }

    private record Line(Component text, int color) {}

    @Override
    protected void init() {
        int lineCount = 0;
        for (Line line : lines()) lineCount += font.split(line.text(), WIDTH - 20).size();
        panelHeight = 34 + lineCount * 11 + 30;
        top = (height - panelHeight) / 2;
        int left = (width - WIDTH) / 2;
        int y = top + panelHeight - 26;
        boolean afford = canAfford();
        Button pay = Button.builder(Component.translatable("ripperdoc.npc.quote.pay"), b -> {
            PacketDistributor.sendToServer(new RipperdocService.Accept(quote.npcId(), quote.mainHand()));
            onClose();
        }).bounds(left + 10, y, 120, 20).build();
        pay.active = afford;
        addRenderableWidget(pay);
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(left + WIDTH - 10 - 86, y, 86, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = (width - WIDTH) / 2;
        graphics.fill(left, top, left + WIDTH, top + panelHeight, 0xE0101418);
        graphics.renderOutline(left, top, WIDTH, panelHeight, CYAN);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = (width - WIDTH) / 2;
        ItemStack icon = quote.implant();
        graphics.renderItem(icon, left + 8, top + 7);
        graphics.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), left + 30, top + 11, CYAN, false);
        int y = top + 30;
        for (Line line : lines()) {
            for (var part : font.split(line.text(), WIDTH - 20)) {
                graphics.drawString(font, part, left + 10, y, line.color(), false);
                y += 11;
            }
        }
        if (mouseX >= left + 8 && mouseX < left + 24 && mouseY >= top + 7 && mouseY < top + 23) {
            graphics.renderTooltip(font, icon, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
