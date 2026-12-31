package com.starkworkshop.suits.suit;

import com.starkworkshop.suits.lockon.LockOnServer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The chest beam: a one second charge, then one second of fire that sweeps with the pilot's aim. */
final class Unibeam {
    private static final int CHARGE_TICKS = 20;
    private static final int FIRE_TICKS = 20;
    private static final int TICKS_PER_HIT = 10;
    private static final float DAMAGE = 12;
    private static final double RANGE = 48;
    private static final double RADIUS = 0.6;

    private static final Map<UUID, Beam> BEAMS = new HashMap<>();

    private Unibeam() {
    }

    static void start(ServerPlayer player) {
        if (BEAMS.containsKey(player.getUUID()) || !SuitServer.spend(player, Power.UNIBEAM)) {
            return;
        }
        BEAMS.put(player.getUUID(), new Beam(player));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    static void tickAll() {
        BEAMS.values().removeIf(beam -> !beam.tick());
    }

    static void clear() {
        BEAMS.clear();
    }

    private static final class Beam {
        private final ServerPlayer player;
        private int age;

        private Beam(ServerPlayer player) {
            this.player = player;
        }

        private boolean tick() {
            if (player.isRemoved() || !player.isAlive() || SuitServer.profileOf(player) == null) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            Vec3 chest = player.position().add(0, player.getBbHeight() * 0.65, 0)
                    .add(player.getLookAngle().scale(0.4));
            if (age++ < CHARGE_TICKS) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, chest.x, chest.y, chest.z,
                        4, 0.15, 0.15, 0.15, 0.02);
                return true;
            }
            int firing = age - CHARGE_TICKS;
            if (firing == 1) {
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM,
                        SoundSource.PLAYERS, 1.0F, 1.5F);
            }

            // Aim where the pilot looks, stopping at the first solid block.
            Vec3 eye = player.getEyePosition();
            Vec3 aim = eye.add(player.getLookAngle().scale(RANGE));
            HitResult wall = level.clip(new ClipContext(eye, aim,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 end = wall.getType() == HitResult.Type.MISS ? aim : wall.getLocation();

            double length = chest.distanceTo(end);
            for (double d = 1; d < length; d += 0.6) {
                Vec3 point = chest.lerp(end, d / length);
                level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 2, 0.08, 0.08, 0.08, 0);
            }
            if (firing % TICKS_PER_HIT == 1) {
                for (Entity entity : level.getEntities(player, new AABB(chest, end).inflate(RADIUS + 1),
                        e -> LockOnServer.canTarget(player, e))) {
                    AABB box = entity.getBoundingBox().inflate(RADIUS);
                    if (box.contains(chest) || box.clip(chest, end).isPresent()) {
                        entity.hurt(level.damageSources().playerAttack(player), DAMAGE);
                    }
                }
            }
            return firing < FIRE_TICKS;
        }
    }
}
