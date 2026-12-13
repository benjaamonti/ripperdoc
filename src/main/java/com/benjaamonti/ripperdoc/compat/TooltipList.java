//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.compat;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;

// Tooltip lines now go to a consumer instead of a list. This list hands every line it gets
// on to that consumer, so tooltip code can keep adding to a list.
public class TooltipList extends AbstractList<Component> {
    private final Consumer<Component> sink;
    private final List<Component> lines = new ArrayList<>();

    public TooltipList(Consumer<Component> sink) {
        this.sink = sink;
    }

    @Override
    public void add(int index, Component line) {
        lines.add(index, line);
        sink.accept(line);
    }

    @Override
    public Component get(int index) {
        return lines.get(index);
    }

    @Override
    public int size() {
        return lines.size();
    }
}
*///?}
