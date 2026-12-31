package com.starkworkshop.suits.lockon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class InterceptTest {
    @Test
    void stationaryTargetTakesDistanceOverSpeed() {
        assertEquals(10, Intercept.time(30, 0, 0, 0, 0, 0, 3).orElseThrow(), 1.0e-9);
    }

    @Test
    void crossingTargetIsMetWhereItWillBe() {
        double t = Intercept.time(0, 0, 40, 1.5, 0, 0, 4).orElseThrow();
        assertEquals(4 * t, Math.hypot(1.5 * t, 40), 1.0e-9);
    }

    @Test
    void approachingTargetAsFastAsTheBoltIsMetHalfway() {
        assertEquals(5, Intercept.time(20, 0, 0, -2, 0, 0, 2).orElseThrow(), 1.0e-9);
    }

    @Test
    void fasterTargetFlyingAwayCannotBeHit() {
        assertFalse(Intercept.time(20, 0, 0, 5, 0, 0, 3).isPresent());
    }
}
