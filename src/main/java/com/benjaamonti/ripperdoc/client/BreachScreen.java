package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.netrun.BreachPuzzle;
import com.benjaamonti.ripperdoc.netrun.NetrunNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The breach protocol puzzle. Pick codes into the buffer: the first from the top row, then from
 * the column of the last pick, then its row, and so on. Each daemon whose codes end up in the
 * buffer in order runs. The answer is sent when the buffer is full, on Run, on closing, or when
 * time runs out.
 */
public class BreachScreen extends Screen {
    private static final int CELL = 22;
    private static final int GRID = CELL * BreachPuzzle.SIZE;
    private static final int PANEL_WIDTH = GRID + 170;
    private static final int PANEL_HEIGHT = GRID + 70;
    private static final int ACCENT = 0xFFD8F040;
    private static final int[] DAEMON_COLORS = {0xFF40D0E0, 0xFFE0A040, 0xFFFF5050};

    private final NetrunNetwork.BreachStart start;
    private final List<Integer> path = new ArrayList<>();
    private int ticksLeft;
    private boolean sent;
    private int left;
    private int top;

    public BreachScreen(NetrunNetwork.BreachStart start) {
        super(Component.translatable("ripperdoc.breach.title"));
        this.start = start;
        this.ticksLeft = start.ticks();
    }

    @Override
    protected void init() {
        left = (width - PANEL_WIDTH) / 2;
        top = (height - PANEL_HEIGHT) / 2;
        addRenderableWidget(Button.builder(Component.translatable("ripperdoc.breach.run"), b -> send())
                .bounds(left + PANEL_WIDTH - 70, top + PANEL_HEIGHT - 26, 60, 20).build());
    }

    @Override
    public void tick() {
        if (--ticksLeft <= 0) send();
    }

    private void send() {
        if (sent) return;
        sent = true;
        PacketDistributor.sendToServer(new NetrunNetwork.BreachSubmit(start.session(), List.copyOf(path)));
        onClose();
    }

    /** Closes without answering, when the server already ended the breach. */
    public void closeWithoutSending() {
        sent = true;
        onClose();
    }

    @Override
    public void onClose() {
        if (!sent) {
            send();
            return;
        }
        super.onClose();
    }

    private int gridLeft() {
        return left + 10;
    }

    private int gridTop() {
        return top + 48;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int column = (int) Math.floor((mouseX - gridLeft()) / CELL);
        int row = (int) Math.floor((mouseY - gridTop()) / CELL);
        if (column >= 0 && column < BreachPuzzle.SIZE && row >= 0 && row < BreachPuzzle.SIZE) {
            int index = row * BreachPuzzle.SIZE + column;
            if (path.size() < start.buffer() && BreachPuzzle.canPick(path, index)) {
                path.add(index);
                if (path.size() >= start.buffer()) send();
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xE0101418);
        graphics.renderOutline(left, top, PANEL_WIDTH, PANEL_HEIGHT, ACCENT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, title, left + 10, top + 6, ACCENT, false);

        // Time left.
        float fraction = Math.max(0, ticksLeft - partialTick) / Math.max(1f, start.ticks());
        int barWidth = PANEL_WIDTH - 20;
        graphics.fill(left + 10, top + 17, left + 10 + barWidth, top + 20, 0xFF303840);
        graphics.fill(left + 10, top + 17, left + 10 + Math.round(barWidth * fraction), top + 20, fraction < 0.25f ? 0xFFFF5050 : ACCENT);

        // Buffer.
        List<String> buffer = path.stream().map(start.grid()::get).toList();
        for (int i = 0; i < start.buffer(); i++) {
            int x = left + 10 + i * 24;
            graphics.renderOutline(x, top + 25, 22, 16, 0xFF607080);
            if (i < buffer.size()) graphics.drawCenteredString(font, buffer.get(i), x + 11, top + 29, ACCENT);
        }

        // Grid: the line the next pick must come from is highlighted.
        boolean pickInRow = path.size() % 2 == 0;
        int line = path.isEmpty() ? 0 : pickInRow ? path.getLast() / BreachPuzzle.SIZE : path.getLast() % BreachPuzzle.SIZE;
        boolean full = path.size() >= start.buffer();
        for (int row = 0; row < BreachPuzzle.SIZE; row++) {
            for (int column = 0; column < BreachPuzzle.SIZE; column++) {
                int index = row * BreachPuzzle.SIZE + column;
                int x = gridLeft() + column * CELL;
                int y = gridTop() + row * CELL;
                boolean onLine = !full && (pickInRow ? row == line : column == line);
                boolean used = path.contains(index);
                boolean hover = mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL;
                if (onLine) graphics.fill(x, y, x + CELL, y + CELL, 0x40D8F040);
                if (hover && onLine && !used) graphics.fill(x, y, x + CELL, y + CELL, 0x80D8F040);
                int color = used ? 0xFF505860 : onLine ? 0xFFFFFFFF : 0xFFA0A8B0;
                graphics.drawCenteredString(font, used ? "[]" : start.grid().get(index), x + CELL / 2, y + 7, color);
            }
        }

        // Daemons, with the codes already in the buffer lit.
        int dx = gridLeft() + GRID + 14;
        for (int d = 0; d < start.daemons().size(); d++) {
            List<String> daemon = start.daemons().get(d);
            int y = gridTop() + d * 34;
            int color = DAEMON_COLORS[d % DAEMON_COLORS.length];
            boolean done = BreachPuzzle.contains(buffer, daemon);
            graphics.drawString(font, Component.translatable("ripperdoc.breach.daemon." + d), dx, y, color, false);
            int matched = done ? daemon.size() : progress(buffer, daemon);
            for (int i = 0; i < daemon.size(); i++) {
                int tokenColor = i < matched ? color : 0xFF808890;
                graphics.drawString(font, daemon.get(i), dx + i * 20, y + 12, tokenColor, false);
            }
            if (done) graphics.drawString(font, "✔", dx + daemon.size() * 20 + 2, y + 12, color, false);
        }
    }

    /** How many of the daemon's first codes end the buffer right now. */
    private static int progress(List<String> buffer, List<String> daemon) {
        for (int length = Math.min(buffer.size(), daemon.size() - 1); length > 0; length--) {
            if (buffer.subList(buffer.size() - length, buffer.size()).equals(daemon.subList(0, length))) return length;
        }
        return 0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
