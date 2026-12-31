package com.starkworkshop.suits.lockon;

import com.starkworkshop.suits.StarkSuitWorkshop;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Per-suit targeting behaviour. A suit is recognised by its helmet being in the item tag
 * {@code starkworkshop:lockon/<id>}. The numbers are first guesses, to be tuned in play.
 */
public enum SuitProfile {
    /** Long reach and a hard-hitting, fast bolt, but a narrow cone and a slower lock. */
    MODEL_50("model_50", 128, 12, 20, 4.0, 8.0F, 14),
    /** Snaps on quickly across a wide cone and fires often, at shorter range. */
    MARK_42("mark_42", 80, 22, 8, 3.0, 5.0F, 7);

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
    public final TagKey<Item> helmets;

    SuitProfile(String id, double range, double coneDegrees, int lockTicks,
                double boltSpeed, float damage, int cooldownTicks) {
        this.id = id;
        this.range = range;
        this.coneDegrees = coneDegrees;
        this.lockTicks = lockTicks;
        this.boltSpeed = boltSpeed;
        this.damage = damage;
        this.cooldownTicks = cooldownTicks;
        this.helmets = TagKey.create(Registries.ITEM,
                new ResourceLocation(StarkSuitWorkshop.MOD_ID, "lockon/" + id));
    }
}
