package com.example.minseo9;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FirstArrivalDetectorTest {

    @Test
    public void etaZero_isArrival() {
        assertTrue(FirstArrivalDetector.hasArrived(1, "A", 0, "A"));
        assertTrue(FirstArrivalDetector.hasArrived(-1, "", 0, "A"));
    }

    @Test
    public void firstPoll_isNotArrival() {
        assertFalse(FirstArrivalDetector.hasArrived(-1, "", 2, "A"));
    }

    @Test
    public void sameBusApproaching_isNotArrival() {
        assertFalse(FirstArrivalDetector.hasArrived(2, "A", 1, "A"));
        assertFalse(FirstArrivalDetector.hasArrived(1, "A", 1, "A"));
    }

    @Test
    public void closeBusReplacedByAnotherPlate_isArrival() {
        assertTrue(FirstArrivalDetector.hasArrived(1, "A", 12, "B"));
        assertTrue(FirstArrivalDetector.hasArrived(2, "A", 2, "B"));
    }

    @Test
    public void farBusReplacedByAnotherPlate_isNotArrival() {
        assertFalse(FirstArrivalDetector.hasArrived(8, "A", 15, "B"));
    }

    @Test
    public void closeBusVanishes_isArrival() {
        assertTrue(FirstArrivalDetector.hasArrived(1, "A", -1, ""));
    }

    @Test
    public void farBusVanishes_isNotArrival() {
        assertFalse(FirstArrivalDetector.hasArrived(7, "A", -1, ""));
    }

    @Test
    public void platesUnknown_usesEtaJump() {
        assertTrue(FirstArrivalDetector.hasArrived(1, "", 10, ""));
        assertFalse(FirstArrivalDetector.hasArrived(1, "", 2, ""));
        assertTrue(FirstArrivalDetector.hasArrived(2, "A", 5, ""));
    }
}
