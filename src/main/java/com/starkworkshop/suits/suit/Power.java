package com.starkworkshop.suits.suit;

/** Arc reactor charge, from 0 to 100. */
public final class Power {
    public static final float MAX = 100;
    public static final float REPULSOR = 3;
    public static final float UNIBEAM = 45;
    public static final float PER_MISSILE = 4;
    public static final float SHIELD_PER_TICK = 0.4F;
    /** 5 per second, so an empty reactor refills in 20 seconds. */
    private static final float RECHARGE_PER_TICK = 0.25F;

    private float charge = MAX;

    public float charge() {
        return charge;
    }

    /** Takes the amount if there is enough of it; otherwise takes nothing. */
    public boolean spend(float amount) {
        if (amount > charge) {
            return false;
        }
        charge -= amount;
        return true;
    }

    public void recharge() {
        charge = Math.min(MAX, charge + RECHARGE_PER_TICK);
    }
}
