package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.surgery.RobosurgeonBlockEntity;
import com.benjaamonti.ripperdoc.surgery.SurgeryMenu;
import com.benjaamonti.ripperdoc.surgery.SurgeryPlan;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Shows the patient's body (the player's own, or whoever stands in the chamber), two columns of body parts with what's installed in each.
 * Click an installed implant to plan its removal; put new implants in the slots below.
 * The text under the slots says how the body would end up.
 */
public class SurgeryScreen extends AbstractContainerScreen<SurgeryMenu> {
    private static final int BODY_Y = 18;
    private static final int ROW_HEIGHT = 17;
    private static final int ROWS = 6;
    private static final int LABEL_WIDTH = 30;
    private static final int CELL = 16;
    private static final int CELLS = 6;
    private static final int[] COLUMN_X = {8, 128};
    private static final int INFO_Y = 144;

    private final Map<BodySlot, Integer> scroll = new EnumMap<>(BodySlot.class);

    public SurgeryScreen(SurgeryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 256;
        imageHeight = 248;
    }

    private CyberwareData body() {
        CyberwareData other = menu.otherPatient();
        return other != null ? other : minecraft.player.getData(ModAttachments.CYBERWARE);
    }

    // ---- Layout of the body grid ----

    private record Cell(BodySlot slot, int x, int y, int entryIndex, ItemStack stack, boolean more) {}

    private List<Cell> cells() {
        List<CyberwareData.Entry> entries = body().entries();
        List<Cell> cells = new ArrayList<>();
        BodySlot[] slots = BodySlot.values();
        for (int s = 0; s < slots.length; s++) {
            BodySlot slot = slots[s];
            int x = leftPos + COLUMN_X[s / ROWS] + LABEL_WIDTH;
            int y = topPos + BODY_Y + (s % ROWS) * ROW_HEIGHT;

            List<Integer> inSlot = new ArrayList<>();
            for (int i = 0; i < entries.size(); i++) {
                if (entries.get(i).slot() == slot) inSlot.add(i);
            }
            boolean paged = inSlot.size() > CELLS;
            int shown = paged ? CELLS - 1 : CELLS;
            int offset = paged ? scroll.getOrDefault(slot, 0) % inSlot.size() : 0;
            for (int c = 0; c < shown && offset + c < inSlot.size(); c++) {
                int entry = inSlot.get(offset + c);
                cells.add(new Cell(slot, x + c * CELL, y, entry, entries.get(entry).stack(), false));
            }
            if (paged) cells.add(new Cell(slot, x + shown * CELL, y, -1, ItemStack.EMPTY, true));
        }
        return cells;
    }

    private static boolean inside(Cell cell, double mouseX, double mouseY) {
        return mouseX >= cell.x() && mouseX < cell.x() + CELL && mouseY >= cell.y() && mouseY < cell.y() + CELL;
    }

    // ---- Preview ----

    private SurgeryPlan.Outcome preview() {
        CyberwareData data = body();
        List<CyberwareData.Entry> entries = data.entries();
        List<SurgeryPlan.Mark> marks = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            if (menu.isMarked(i)) {
                CyberwareData.Entry entry = entries.get(i);
                marks.add(new SurgeryPlan.Mark(entry.slot(), entry.index(), entry.stack().getItem()));
            }
        }
        List<ItemStack> staged = new ArrayList<>();
        for (int i = 0; i < RobosurgeonBlockEntity.STAGED_SLOTS; i++) staged.add(menu.slots.get(i).getItem().copy());
        return SurgeryPlan.simulate(data, marks, staged, data.maxHumanity());
    }

    private List<Component> describe(SurgeryPlan.Outcome outcome) {
        List<Component> lines = new ArrayList<>();
        int max = body().maxHumanity();
        ChatFormatting color = outcome.humanity() < RipperdocConfig.LEVEL_2_BELOW.get() ? ChatFormatting.RED
                : outcome.humanity() < RipperdocConfig.LEVEL_1_BELOW.get() ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY;
        lines.add(Component.translatable("ripperdoc.surgery.humanity_after", outcome.humanity(), max).withStyle(color));

        if (outcome.fatal()) {
            lines.add(Component.translatable("ripperdoc.surgery.fatal", joined(outcome.missing(), true)).withStyle(ChatFormatting.DARK_RED));
        } else if (!outcome.stranded().isEmpty()) {
            MutableComponent names = Component.empty();
            for (int i = 0; i < outcome.stranded().size(); i++) {
                if (i > 0) names.append(", ");
                names.append(outcome.stranded().get(i).getHoverName());
            }
            lines.add(Component.translatable("ripperdoc.surgery.stranded", names).withStyle(ChatFormatting.DARK_RED));
        } else if (!outcome.failures().isEmpty()) {
            SurgeryPlan.Failure failure = outcome.failures().get(0);
            lines.add(Component.translatable("ripperdoc.surgery.failed", failure.stack().getHoverName(), failure.reason().message())
                    .withStyle(ChatFormatting.DARK_RED));
        } else if (!outcome.missing().isEmpty()) {
            lines.add(Component.translatable("ripperdoc.surgery.missing", joined(outcome.missing(), false)).withStyle(ChatFormatting.GOLD));
        } else if (outcome.unpowered()) {
            lines.add(Component.translatable("ripperdoc.surgery.unpowered").withStyle(ChatFormatting.GOLD));
        } else if (!outcome.changes()) {
            lines.add(Component.translatable("ripperdoc.surgery.hint").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            lines.add(Component.translatable("ripperdoc.surgery.ready").withStyle(ChatFormatting.DARK_GREEN));
        }
        return lines;
    }

    private static Component joined(List<Essential> parts, boolean fatalOnly) {
        MutableComponent text = Component.empty();
        boolean first = true;
        for (Essential part : parts) {
            if (fatalOnly && !SurgeryPlan.FATAL.contains(part)) continue;
            if (!first) text.append(", ");
            text.append(part.displayName());
            first = false;
        }
        return text;
    }

    // ---- Drawing ----

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B2B2B);
        graphics.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);
        graphics.fill(x + 4, y + BODY_Y - 2, x + imageWidth - 4, y + BODY_Y + ROWS * ROW_HEIGHT + 1, 0xFFB0B0B0);

        for (Slot slot : menu.slots) {
            drawSlot(graphics, x + slot.x, y + slot.y);
        }

        BodySlot[] slots = BodySlot.values();
        for (int s = 0; s < slots.length; s++) {
            int rx = x + COLUMN_X[s / ROWS];
            int ry = y + BODY_Y + (s % ROWS) * ROW_HEIGHT;
            graphics.pose().pushPose();
            graphics.pose().translate(rx, ry + 5, 0);
            graphics.pose().scale(0.75f, 0.75f, 1);
            graphics.drawString(font, slots[s].displayName(), 0, 0, 0xFF3F3F3F, false);
            graphics.pose().popPose();
            for (int c = 0; c < CELLS; c++) {
                graphics.fill(rx + LABEL_WIDTH + c * CELL, ry, rx + LABEL_WIDTH + c * CELL + CELL, ry + CELL, 0xFF8B8B8B);
                graphics.fill(rx + LABEL_WIDTH + c * CELL + 1, ry + 1, rx + LABEL_WIDTH + c * CELL + CELL - 1, ry + CELL - 1, 0xFF9C9C9C);
            }
        }

        for (Cell cell : cells()) {
            if (cell.more()) {
                graphics.drawCenteredString(font, ">", cell.x() + CELL / 2, cell.y() + 4, 0xFFFFFFFF);
                continue;
            }
            graphics.renderItem(cell.stack(), cell.x(), cell.y());
            if (menu.isMarked(cell.entryIndex())) {
                graphics.fill(cell.x(), cell.y(), cell.x() + CELL, cell.y() + CELL, 200, 0x90E02020);
            }
        }
    }

    private static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
        graphics.fill(x, y, x + 17, y + 17, 0xFFFFFFFF);
        graphics.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, 0xFF3F3F3F, false);
        graphics.drawString(font, Component.translatable("ripperdoc.surgery.install"), 8, SurgeryMenu.STAGED_Y + 4, 0xFF3F3F3F, false);

        int y = INFO_Y;
        for (Component line : describe(preview())) {
            for (FormattedCharSequence part : font.split(line, imageWidth - 16)) {
                if (y > SurgeryMenu.INVENTORY_Y - 10) break;
                graphics.drawString(font, part, 8, y, 0xFF3F3F3F, false);
                y += 9;
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        for (Cell cell : cells()) {
            if (!inside(cell, mouseX, mouseY)) continue;
            List<Component> lines = new ArrayList<>();
            if (cell.more()) {
                lines.add(Component.translatable("ripperdoc.surgery.more", cell.slot().displayName()));
            } else {
                lines.addAll(getTooltipFromContainerItem(cell.stack()));
                lines.add(Component.translatable(menu.isMarked(cell.entryIndex())
                        ? "ripperdoc.surgery.click_to_keep" : "ripperdoc.surgery.click_to_remove").withStyle(ChatFormatting.YELLOW));
            }
            graphics.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (Cell cell : cells()) {
                if (!inside(cell, mouseX, mouseY)) continue;
                if (cell.more()) {
                    scroll.merge(cell.slot(), CELLS - 1, Integer::sum);
                } else {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, cell.entryIndex());
                }
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
