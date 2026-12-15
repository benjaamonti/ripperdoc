package com.benjaamonti.ripperdoc.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * The Ripperdoc Field Manual: a list of chapters on the left and the open chapter on the
 * right, with the items it talks about above its text. The text lives in the lang files under
 * {@code ripperdoc.guide.<chapter>.text}; {@code **bold**} marks names to highlight, and key
 * names are filled in from the player's own key binds.
 */
public final class GuideScreen extends Screen {
    private static final int PANEL = 0xF00C1016;
    private static final int FRAME = 0xFF2FB8D0;
    private static final int DIVIDER = 0xFF1E3A44;
    private static final int TEXT = 0xFFD4DCE4;
    private static final int DIM = 0xFF7890A0;
    private static final int HIGHLIGHT = 0xFF5FE0F0;
    private static final int TITLE = 0xFFF0C040;
    private static final int ROW_SELECTED = 0x6030A0C0;
    private static final int ROW_HOVER = 0x30FFFFFF;
    private static final int ROW = 18;
    private static final int LINE = 10;

    private record Chapter(String id, Supplier<? extends ItemLike> icon, List<Supplier<? extends ItemLike>> items,
            List<KeyMapping> keys) {}

    private static final List<Chapter> CHAPTERS = List.of(
            new Chapter("welcome", ModItems.FIELD_MANUAL, List.of(), List.of()),
            new Chapter("finding", ModItems.CYBERZOMBIE_SPAWN_EGG, List.of(ModItems.CYBERZOMBIE_SPAWN_EGG,
                    ModItems.CYBER_SKELETON_SPAWN_EGG, ModItems.EMP_CREEPER_SPAWN_EGG, ModItems.ELITE_PIGLIN_BRUTE_SPAWN_EGG,
                    ModItems.CHROMED_WARDEN_SPAWN_EGG, ModItems.RIPPER_CLAW), List.of()),
            new Chapter("cyber_mobs", ModItems.MANTIS_VINDICATOR_SPAWN_EGG, List.of(ModItems.CYBER_HUSK_SPAWN_EGG,
                    ModItems.CYBER_DROWNED_SPAWN_EGG, ModItems.CHROMED_WITHER_SKELETON_SPAWN_EGG,
                    ModItems.MANTIS_VINDICATOR_SPAWN_EGG, ModItems.NETRUNNER_EVOKER_SPAWN_EGG, ModItems.BIOHACKER_WITCH_SPAWN_EGG,
                    ModItems.CHROMED_HOGLIN_SPAWN_EGG, ModItems.SCRAP_PIGLIN_SPAWN_EGG, ModItems.CHROMED_POLAR_BEAR_SPAWN_EGG,
                    ModItems.IRIDIUM_GOLEM_SPAWN_EGG), List.of()),
            new Chapter("engineering", ModBlocks.ENGINEERING_TABLE_ITEM, List.of(ModBlocks.ENGINEERING_TABLE_ITEM,
                    ModBlocks.SCANNER_ITEM, ModBlocks.BLUEPRINT_ARCHIVE_ITEM, ModBlocks.COMPONENT_BOX_ITEM, () -> Items.PAPER),
                    List.of()),
            new Chapter("surgery", ModBlocks.SURGERY_CHAMBER_ITEM, List.of(ModBlocks.SURGERY_CHAMBER_ITEM,
                    ModBlocks.ROBOSURGEON_ITEM), List.of()),
            new Chapter("ripperdoc", ModItems.RIPPERDOC_SPAWN_EGG, List.of(ModBlocks.SCRAPPER_ITEM, ModItems.BROKEN_CHIP,
                    ModItems.BURNT_CIRCUIT, ModItems.DAMAGED_CORE, ModItems.NEUROPOZYNE, ModItems.CYBEREYES,
                    ModItems.PET_ARMOR_PLATING, ModItems.CYBERPSYCHO_SPAWN_EGG, ModItems.PSYCHO_DRIVE), List.of()),
            new Chapter("body", ModItems.CYBEREYES, List.of(ModItems.CYBEREYES, ModItems.CYBERHEART,
                    ModItems.CYBERARM_RIGHT, ModItems.CYBERLEG_RIGHT, ModItems.HUDJACK), List.of()),
            new Chapter("energy", ModItems.INTERNAL_BATTERY, List.of(ModItems.METABOLIC_GENERATOR, ModItems.SOLARSKIN,
                    ModItems.CARDIOVASCULAR_COUPLER, ModItems.INTERNAL_BATTERY, ModItems.MARROW_BATTERY,
                    ModItems.ULTRADENSE_CAPACITOR, ModItems.CHARGE_CAPSULE, ModBlocks.CHARGER_ITEM), List.of()),
            new Chapter("power", ModItems.INTERNAL_REACTOR, List.of(ModItems.INTERNAL_REACTOR, ModItems.IRIDIUM_FUEL_CELL,
                    ModItems.IRIDIUM_ARTERIAL_TURBINE, ModBlocks.COMBUSTION_GENERATOR_ITEM, ModBlocks.CHARGER_ITEM), List.of()),
            new Chapter("humanity", ModItems.MEMORY_ENGRAM, List.of(ModItems.MEMORY_ENGRAM, ModItems.NEUROPOZYNE,
                    ModItems.IMMUNOSUPPRESSANT, ModItems.BIOMONITOR), List.of()),
            new Chapter("wear", component(Components.CHROME_PLATING), List.of(component(Components.CHROME_PLATING),
                    () -> Items.ANVIL), List.of()),
            new Chapter("limbs", ModItems.TITANIUM_CYBERARM_RIGHT, List.of(ModItems.COPPER_CYBERARM_RIGHT,
                    ModItems.CYBERARM_RIGHT, ModItems.TITANIUM_CYBERARM_RIGHT, ModBlocks.DEEPSLATE_TITANIUM_ORE_ITEM,
                    ModItems.RAW_TITANIUM, ModItems.TITANIUM_INGOT), List.of()),
            new Chapter("iridium", ModItems.IRIDIUM_INGOT, List.of(ModBlocks.DEEPSLATE_IRIDIUM_ORE_ITEM,
                    ModBlocks.END_IRIDIUM_ORE_ITEM, ModItems.IRIDIUM_SCRAP, ModItems.IRIDIUM_INGOT, ModBlocks.IRIDIUM_FORGE_ITEM,
                    ModItems.IRIDIUM_CYBERARM_RIGHT), List.of()),
            new Chapter("borg", ModItems.NEURAL_CORE, List.of(ModItems.NEURAL_CORE, ModItems.CYBERPSYCHO_SPAWN_EGG,
                    ModItems.TITANIUM_SKULL, ModItems.FLEXIBLE_TITANIUM_SKELETON, ModBlocks.SURGERY_CHAMBER_ITEM), List.of()),
            new Chapter("weapons", ModItems.IRON_MANTIS_BLADE, List.of(ModItems.MONOWIRE, ModItems.ARM_CANNON,
                    ModItems.IRON_MANTIS_BLADE, ModItems.DRILL_FIST, ModItems.HEAVY_KNUCKLES, ModItems.RIPPER_CLAW),
                    List.of(KeyBinds.MONOWIRE, KeyBinds.ARM_CANNON_MAGAZINE, KeyBinds.ARM_CANNON_CYCLE)),
            new Chapter("netrunning", ModItems.CYBERDECK, List.of(ModItems.CYBERDECK, ModItems.RAMDECK,
                    ModItems.FIREWALL, ModItems.MILITARY_ICE, ModItems.BLACK_ICE), List.of(KeyBinds.NETRUN)),
            new Chapter("pets", ModItems.PET_ARMOR_PLATING, List.of(ModItems.PET_ARMOR_PLATING, ModItems.PET_TITANIUM_JAW,
                    ModItems.PET_LEG_SERVOS, ModItems.PET_NANITE_REGENERATOR), List.of()),
            new Chapter("controls", ModItems.HUDJACK, List.of(ModItems.HUDJACK, ModItems.SANDEVISTAN),
                    List.of(KeyBinds.MENU, KeyBinds.SANDEVISTAN)));

    /** The chapter the manual was last open at, so it opens there again. */
    private static int lastChapter;

    private int left;
    private int listWidth;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int textX;
    private int textY;
    private int textWidth;
    private int textHeight;
    private int scroll;
    private int listScroll;
    private List<FormattedCharSequence> lines = List.of();

    private GuideScreen() {
        super(Component.translatable("ripperdoc.guide.title"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new GuideScreen());
    }

    private static Supplier<ItemLike> component(String name) {
        return () -> BuiltInRegistries.ITEM.get(Ripperdoc.id(name));
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 16, 420);
        panelHeight = Math.min(height - 16, 250);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int widest = 0;
        for (Chapter chapter : CHAPTERS) {
            widest = Math.max(widest, font.width(Component.translatable("ripperdoc.guide." + chapter.id())));
        }
        listWidth = Mth.clamp(widest + 26, 100, panelWidth * 2 / 5);
        lastChapter = Mth.clamp(lastChapter, 0, CHAPTERS.size() - 1);
        listScroll = Mth.clamp(listScroll, 0, maxListScroll());
        layout();
    }

    private Chapter chapter() {
        return CHAPTERS.get(lastChapter);
    }

    private void layout() {
        Chapter chapter = chapter();
        textX = left + listWidth + 12;
        textWidth = left + panelWidth - 14 - textX;
        textY = top + (chapter.items().isEmpty() ? 24 : 44);
        textHeight = top + panelHeight - 8 - textY;
        lines = wrap(chapter);
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private List<FormattedCharSequence> wrap(Chapter chapter) {
        Object[] keys = chapter.keys().stream().map(key -> "**" + key.getTranslatedKeyMessage().getString() + "**").toArray();
        String raw = Component.translatable("ripperdoc.guide." + chapter.id() + ".text", keys).getString();
        List<FormattedCharSequence> out = new ArrayList<>();
        for (String paragraph : raw.split("\n")) {
            if (paragraph.isBlank()) out.add(FormattedCharSequence.EMPTY);
            else out.addAll(font.split(highlight(paragraph), textWidth));
        }
        return out;
    }

    /** Text between pairs of ** is drawn in the highlight color. */
    private static Component highlight(String paragraph) {
        MutableComponent out = Component.empty();
        String[] parts = paragraph.split("\\*\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].isEmpty()) out.append(Component.literal(parts[i]).withColor(i % 2 == 1 ? HIGHLIGHT : TEXT));
        }
        return out;
    }

    private int visibleLines() {
        return Math.max(1, textHeight / LINE);
    }

    private int maxScroll() {
        return Math.max(0, lines.size() - visibleLines());
    }

    private int visibleRows() {
        return Math.max(1, (panelHeight - 30) / ROW);
    }

    private int maxListScroll() {
        return Math.max(0, CHAPTERS.size() - visibleRows());
    }

    /** The chapter row under the mouse, or -1. */
    private int rowAt(double mouseX, double mouseY) {
        int listTop = top + 22;
        if (mouseX < left + 4 || mouseX >= left + listWidth + 4 || mouseY < listTop) return -1;
        int row = (int) ((mouseY - listTop) / ROW);
        if (row >= visibleRows()) return -1;
        int index = row + listScroll;
        return index < CHAPTERS.size() ? index : -1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.renderOutline(left, top, panelWidth, panelHeight, FRAME);
        graphics.fill(left + listWidth + 6, top + 6, left + listWidth + 7, top + panelHeight - 6, DIVIDER);

        graphics.drawString(font, Component.translatable("ripperdoc.guide.chapters"), left + 8, top + 9, DIM, false);
        int hovered = rowAt(mouseX, mouseY);
        int rows = Math.min(visibleRows(), CHAPTERS.size() - listScroll);
        for (int row = 0; row < rows; row++) {
            int index = row + listScroll;
            Chapter chapter = CHAPTERS.get(index);
            int x = left + 4;
            int y = top + 22 + row * ROW;
            if (index == lastChapter) graphics.fill(x, y, x + listWidth, y + ROW, ROW_SELECTED);
            else if (index == hovered) graphics.fill(x, y, x + listWidth, y + ROW, ROW_HOVER);
            graphics.renderItem(new ItemStack(chapter.icon().get()), x + 2, y + 1);
            String name = Component.translatable("ripperdoc.guide." + chapter.id()).getString();
            graphics.drawString(font, font.plainSubstrByWidth(name, listWidth - 24), x + 21, y + 5,
                    index == lastChapter ? HIGHLIGHT : TEXT, false);
        }
        if (listScroll > 0) graphics.drawString(font, "▲", left + listWidth - 6, top + 9, DIM, false);
        if (listScroll < maxListScroll()) {
            graphics.drawString(font, "▼", left + listWidth - 6, top + panelHeight - 12, DIM, false);
        }

        Chapter chapter = chapter();
        graphics.drawString(font, Component.translatable("ripperdoc.guide." + chapter.id()), textX, top + 9, TITLE, false);
        ItemStack hoveredItem = ItemStack.EMPTY;
        for (int i = 0; i < chapter.items().size(); i++) {
            int x = textX + i * 18;
            int y = top + 22;
            if (x + 16 > textX + textWidth) break;
            ItemStack stack = new ItemStack(chapter.items().get(i).get());
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0x40203840);
            graphics.renderItem(stack, x, y);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) hoveredItem = stack;
        }

        int visible = visibleLines();
        for (int i = 0; i < visible && scroll + i < lines.size(); i++) {
            graphics.drawString(font, lines.get(scroll + i), textX, textY + i * LINE, TEXT, false);
        }
        int max = maxScroll();
        if (max > 0) {
            int trackX = left + panelWidth - 9;
            int trackHeight = visible * LINE;
            int thumb = Math.max(10, trackHeight * visible / lines.size());
            int thumbY = textY + (trackHeight - thumb) * scroll / max;
            graphics.fill(trackX, textY, trackX + 2, textY + trackHeight, DIVIDER);
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumb, FRAME);
        }

        if (!hoveredItem.isEmpty()) graphics.renderTooltip(font, hoveredItem, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = rowAt(mouseX, mouseY);
        if (button == 0 && row >= 0) {
            select(row);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void select(int index) {
        if (index == lastChapter) return;
        lastChapter = index;
        scroll = 0;
        if (index < listScroll) listScroll = index;
        if (index >= listScroll + visibleRows()) listScroll = index - visibleRows() + 1;
        layout();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = scrollY > 0 ? -1 : scrollY < 0 ? 1 : 0;
        if (mouseX < left + listWidth + 6) listScroll = Mth.clamp(listScroll + step, 0, maxListScroll());
        else scroll = Mth.clamp(scroll + step * 3, 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        switch (keyCode) {
            case InputConstants.KEY_UP -> scroll = Math.max(0, scroll - 1);
            case InputConstants.KEY_DOWN -> scroll = Math.min(maxScroll(), scroll + 1);
            case InputConstants.KEY_PAGEUP -> select(Math.max(0, lastChapter - 1));
            case InputConstants.KEY_PAGEDOWN -> select(Math.min(CHAPTERS.size() - 1, lastChapter + 1));
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        return true;
    }
}
