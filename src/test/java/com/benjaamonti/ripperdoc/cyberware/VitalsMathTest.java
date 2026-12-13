package com.benjaamonti.ripperdoc.cyberware;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VitalsMathTest {
    @Test
    void fullHumanityKeepsEveryHeartRed() {
        assertEquals(0, VitalsMath.cyberHearts(100, 100, 10, false));
    }

    @Test
    void heartsTurnOneAtATimeAsHumanityGoes() {
        assertEquals(0, VitalsMath.cyberHearts(91, 100, 10, false));
        assertEquals(1, VitalsMath.cyberHearts(90, 100, 10, false));
        assertEquals(5, VitalsMath.cyberHearts(50, 100, 10, false));
        assertEquals(9, VitalsMath.cyberHearts(1, 100, 10, false));
        assertEquals(10, VitalsMath.cyberHearts(0, 100, 10, false));
    }

    @Test
    void negativeHumanityIsAllChrome() {
        assertEquals(10, VitalsMath.cyberHearts(-40, 100, 10, false));
    }

    @Test
    void extraHeartsFollowTheSameShare() {
        // Twenty hearts from health upgrades: half the humanity gone is ten of them.
        assertEquals(10, VitalsMath.cyberHearts(50, 100, 20, false));
        assertEquals(3, VitalsMath.cyberHearts(40, 60, 10, false));
    }

    @Test
    void aFullBorgIsAllChrome() {
        assertEquals(10, VitalsMath.cyberHearts(100, 100, 10, true));
        assertEquals(0, VitalsMath.cyberHearts(0, 100, 0, true));
    }

    @Test
    void chargeFillsHalfIcons() {
        assertEquals(0, VitalsMath.charge(0, 3000));
        assertEquals(1, VitalsMath.charge(1, 3000));
        assertEquals(10, VitalsMath.charge(1500, 3000));
        assertEquals(20, VitalsMath.charge(3000, 3000));
        assertEquals(20, VitalsMath.charge(9000, 3000));
        assertEquals(0, VitalsMath.charge(500, 0));
    }
}
