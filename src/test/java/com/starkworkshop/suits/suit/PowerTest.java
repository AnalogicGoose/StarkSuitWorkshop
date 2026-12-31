package com.starkworkshop.suits.suit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PowerTest {
    @Test
    void refusesToSpendMoreThanItHoldsAndKeepsTheRest() {
        Power power = new Power();
        assertTrue(power.spend(70));
        assertFalse(power.spend(31));
        assertEquals(30, power.charge());
    }

    @Test
    void rechargeStopsAtFull() {
        Power power = new Power();
        power.spend(0.1F);
        power.recharge();
        assertEquals(Power.MAX, power.charge());
    }
}
