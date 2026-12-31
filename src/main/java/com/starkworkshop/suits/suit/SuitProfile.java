package com.starkworkshop.suits.suit;

import com.starkworkshop.suits.StarkSuitWorkshop;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Per-suit behaviour. A suit is recognised by its helmet being in the item tag
 * {@code starkworkshop:suit/<id>}. The numbers are first guesses, to be tuned in play.
 */
public enum SuitProfile {
    /** Long reach and a hard-hitting, fast bolt, but a narrow cone and a slower lock. */
    MODEL_50("model_50", 128, 12, 20, 4.0, 8.0F, 14, 6, true),
    /** Snaps on quickly across a wide cone and fires often, at shorter range. */
    MARK_42("mark_42", 80, 22, 8, 3.0, 5.0F, 7, 4, false);

    public final String id;
    /** Blocks. */
    public final double range;
    /** Half-angle of the cone a target must be inside to be picked up, in degrees. */
    public final double coneDegrees;
    public final int lockTicks;
    /** Blocks per tick. */
    public final double boltSpeed;
    public final float damage;
    public final int cooldownTicks;
    /** Most micro-missiles in one salvo. */
    public final int missiles;
    /** Only the nanotech suit can form a shield. */
    public final boolean nanoShield;
    public final TagKey<Item> helmets;

    SuitProfile(String id, double range, double coneDegrees, int lockTicks,
                double boltSpeed, float damage, int cooldownTicks, int missiles, boolean nanoShield) {
        this.missiles = missiles;
        this.nanoShield = nanoShield;
        this.id = id;
        this.range = range;
        this.coneDegrees = coneDegrees;
        this.lockTicks = lockTicks;
        this.boltSpeed = boltSpeed;
        this.damage = damage;
        this.cooldownTicks = cooldownTicks;
        this.helmets = TagKey.create(Registries.ITEM,
                new ResourceLocation(StarkSuitWorkshop.MOD_ID, "suit/" + id));
    }
}
