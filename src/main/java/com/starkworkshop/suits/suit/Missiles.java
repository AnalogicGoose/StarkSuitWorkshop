package com.starkworkshop.suits.suit;

import com.starkworkshop.suits.lockon.LockOnServer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Shoulder micro-missiles. A salvo is shared out between hostile mobs in front of the pilot, plus
 * whatever is locked, so villagers and animals are never picked. They do not damage blocks.
 */
final class Missiles {
    private static final double RANGE = 48;
    private static final double CONE_DEGREES = 45;
    private static final double SPEED = 1.4;
    /** How sharply a missile turns towards its target each tick, from 0 to 1. */
    private static final double TURN = 0.35;
    private static final int LIFE_TICKS = 80;
    private static final float DAMAGE = 6;
    private static final int COOLDOWN_TICKS = 40;

    private static final List<Missile> FLYING = new ArrayList<>();
    private static final java.util.Map<java.util.UUID, Long> READY_AT = new java.util.HashMap<>();

    private Missiles() {
    }

    static void launch(ServerPlayer player, SuitProfile profile) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (now < READY_AT.getOrDefault(player.getUUID(), 0L)) {
            return;
        }
        List<Entity> targets = new ArrayList<>(level.getEntities(player,
                player.getBoundingBox().inflate(RANGE),
                e -> e instanceof Enemy && LockOnServer.canTarget(player, e)
                        && player.distanceTo(e) <= RANGE
                        && LockOnServer.angleTo(player, e) <= CONE_DEGREES && player.hasLineOfSight(e)));
        targets.sort(Comparator.comparingDouble(e -> LockOnServer.angleTo(player, e)));
        Entity locked = LockOnServer.lockedTarget(player);
        if (locked != null) {
            targets.remove(locked);
            targets.add(0, locked);
        }
        if (targets.isEmpty()) {
            LockOnServer.tell(player, "message.starkworkshop.no_target");
            return;
        }
        if (!SuitServer.spend(player, Power.PER_MISSILE * profile.missiles)) {
            return;
        }
        READY_AT.put(player.getUUID(), now + COOLDOWN_TICKS);

        Vec3 look = player.getLookAngle();
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
        for (int i = 0; i < profile.missiles; i++) {
            // Pop up and out from alternate shoulders before homing in.
            double shoulder = i % 2 == 0 ? 1 : -1;
            Vec3 from = player.getEyePosition().add(side.scale(shoulder * 0.45)).add(0, -0.2, 0);
            Vec3 heading = look.scale(0.5).add(side.scale(shoulder * (0.2 + 0.1 * (i / 2)))).add(0, 0.7, 0);
            FLYING.add(new Missile(player, level, targets.get(i % targets.size()),
                    from, heading.normalize().scale(SPEED)));
        }
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH,
                SoundSource.PLAYERS, 1.5F, 1.2F);
    }

    static void tickAll() {
        FLYING.removeIf(missile -> !missile.tick());
    }

    static void clear() {
        FLYING.clear();
        READY_AT.clear();
    }

    private static final class Missile {
        private final ServerPlayer owner;
        private final ServerLevel level;
        private final Entity target;
        private Vec3 position;
        private Vec3 velocity;
        private int age;

        private Missile(ServerPlayer owner, ServerLevel level, Entity target, Vec3 position, Vec3 velocity) {
            this.owner = owner;
            this.level = level;
            this.target = target;
            this.position = position;
            this.velocity = velocity;
        }

        private boolean tick() {
            if (++age > LIFE_TICKS || !level.isLoaded(BlockPos.containing(position))) {
                return false;
            }
            // A few ticks of launch before the seeker takes over.
            if (age > 4 && target.isAlive() && target.level() == level) {
                Vec3 wanted = target.getBoundingBox().getCenter().subtract(position).normalize().scale(SPEED);
                velocity = velocity.lerp(wanted, age > 20 ? 1 : TURN).normalize().scale(SPEED);
            }
            Vec3 next = position.add(velocity);
            HitResult block = level.clip(new ClipContext(position, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            if (block.getType() != HitResult.Type.MISS) {
                next = block.getLocation();
            }
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, owner, position, next,
                    new AABB(position, next).inflate(1.0),
                    e -> (e == target || e instanceof Enemy) && LockOnServer.canTarget(owner, e));
            level.sendParticles(ParticleTypes.SMOKE, position.x, position.y, position.z, 2, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.SMALL_FLAME, next.x, next.y, next.z, 1, 0, 0, 0, 0);

            if (hit == null && block.getType() == HitResult.Type.MISS) {
                position = next;
                return true;
            }
            if (hit != null) {
                // Otherwise the rest of a salvo is ignored during the target's brief immunity.
                hit.getEntity().invulnerableTime = 0;
                hit.getEntity().hurt(level.damageSources().playerAttack(owner), DAMAGE);
            }
            Vec3 end = hit != null ? hit.getEntity().getBoundingBox().getCenter() : next;
            level.sendParticles(ParticleTypes.EXPLOSION, end.x, end.y, end.z, 1, 0, 0, 0, 0);
            level.playSound(null, BlockPos.containing(end), SoundEvents.GENERIC_EXPLODE,
                    SoundSource.PLAYERS, 0.6F, 1.6F);
            return false;
        }
    }
}
