package com.benjaamonti.ripperdoc.cyberware;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class EnergyMathTest {
    private static ImplantStats battery(int capacity) {
        return new ImplantStats(0, 0, 0, capacity);
    }

    private static ImplantStats generator(int perSecond) {
        return new ImplantStats(0, 0, perSecond, 0);
    }

    private static ImplantStats consumer(int perSecond) {
        return new ImplantStats(0, perSecond, 0, 0);
    }

    @Test
    void noImplantsDoesNothing() {
        EnergyMath.Result result = EnergyMath.tick(List.of(), 0, 0);
        assertEquals(0, result.stored());
        assertEquals(0, result.capacity());
    }

    @Test
    void generatorChargesBattery() {
        EnergyMath.Result result = EnergyMath.tick(List.of(battery(100), generator(4)), 10, 0);
        assertEquals(14, result.stored());
        assertEquals(100, result.capacity());
        assertEquals(4, result.production());
    }

    @Test
    void storedEnergyIsCappedAtCapacity() {
        EnergyMath.Result result = EnergyMath.tick(List.of(battery(100), generator(50)), 90, 0);
        assertEquals(100, result.stored());
    }

    @Test
    void generatorWithoutBatteryStillPowersSameSecond() {
        EnergyMath.Result result = EnergyMath.tick(List.of(generator(4), consumer(3)), 0, 0);
        assertArrayEquals(new boolean[] {true, true}, result.powered());
        assertEquals(0, result.stored());
        assertEquals(3, result.consumption());
    }

    @Test
    void consumersArePoweredInOrderUntilEnergyRunsOut() {
        EnergyMath.Result result = EnergyMath.tick(List.of(battery(100), consumer(5), consumer(10), consumer(2)), 8, 0);
        assertArrayEquals(new boolean[] {true, true, false, true}, result.powered());
        assertEquals(1, result.stored());
        assertEquals(7, result.consumption());
        assertEquals(17, result.demand());
    }

    @Test
    void baseCapacityAllowsStorageWithoutBattery() {
        EnergyMath.Result result = EnergyMath.tick(List.of(generator(5)), 0, 20);
        assertEquals(5, result.stored());
        assertEquals(20, result.capacity());
    }

    @Test
    void storedAboveCapacityIsClampedFirst() {
        EnergyMath.Result result = EnergyMath.tick(List.of(battery(10), consumer(5)), 1000, 0);
        assertEquals(5, result.stored());
    }

    @Test
    void bodyPartsAreFedBeforeOtherImplants() {
        // Brain implants come before the heart in install order, but the heart must not starve.
        ImplantStats threatMatrix = new ImplantStats(0, 8, 0, 0);
        ImplantStats broadcaster = new ImplantStats(0, 2, 0, 0);
        ImplantStats cyberheart = new ImplantStats(0, 2, 0, 0, ImplantStats.VITAL);
        EnergyMath.Result result = EnergyMath.tick(List.of(battery(100), threatMatrix, broadcaster, cyberheart), 10, 0);
        assertArrayEquals(new boolean[] {true, true, false, true}, result.powered());
        assertEquals(0, result.stored());
    }

    @Test
    void vitalPartsComeBeforeOtherBodyParts() {
        ImplantStats cybereyes = new ImplantStats(0, 1, 0, 0, ImplantStats.ESSENTIAL);
        ImplantStats cyberheart = new ImplantStats(0, 2, 0, 0, ImplantStats.VITAL);
        EnergyMath.Result result = EnergyMath.tick(List.of(battery(100), cybereyes, cyberheart), 2, 0);
        assertArrayEquals(new boolean[] {true, false, true}, result.powered());
    }
}
