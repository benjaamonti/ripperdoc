package com.benjaamonti.ripperdoc.cyberware;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class HumanityTest {
    @Test
    void implantsReduceHumanity() {
        List<ImplantStats> implants = List.of(new ImplantStats(10, 0, 0, 0), new ImplantStats(5, 0, 0, 0));
        assertEquals(85, Humanity.compute(100, implants));
    }

    @Test
    void humanityCanGoNegative() {
        assertEquals(-20, Humanity.compute(10, List.of(new ImplantStats(30, 0, 0, 0))));
    }

    @Test
    void psychosisLevels() {
        assertEquals(0, Humanity.psychosisLevel(25, 25, 15, 0));
        assertEquals(1, Humanity.psychosisLevel(24, 25, 15, 0));
        assertEquals(1, Humanity.psychosisLevel(15, 25, 15, 0));
        assertEquals(2, Humanity.psychosisLevel(14, 25, 15, 0));
        assertEquals(2, Humanity.psychosisLevel(0, 25, 15, 0));
        assertEquals(3, Humanity.psychosisLevel(-1, 25, 15, 0));
    }
}
