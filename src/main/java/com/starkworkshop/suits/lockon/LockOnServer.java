package com.starkworkshop.suits.lockon;

import com.starkworkshop.suits.Network;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

/** Server-side targeting and repulsor bolts. The client only asks to lock or fire. */
public final class LockOnServer {
    /** A target moving further than this in one tick has teleported, so it is not led. */
    private static final double MAX_TRACKED_SPEED = 8.0;

    private static final Map<UUID, Lock> LOCKS = new HashMap<>();
    private static final Map<UUID, SuitProfile> TEST_PROFILES = new HashMap<>();
    private static final Map<UUID, Long> READY_AT = new HashMap<>();
    private static final List<Bolt> BOLTS = new ArrayList<>();

    private LockOnServer() {
    }

    /** Lets an operator try a profile without the suit; {@code null} turns the override off. */
    public static void setTestProfile(ServerPlayer player, SuitProfile profile) {
        if (profile == null) {
            TEST_PROFILES.remove(player.getUUID());
        } else {
            TEST_PROFILES.put(player.getUUID(), profile);
        }
        release(player);
    }

    private static SuitProfile profileOf(ServerPlayer player) {
        SuitProfile test = TEST_PROFILES.get(player.getUUID());
        if (test != null) {
            return test;
        }
        for (SuitProfile profile : SuitProfile.values()) {
            if (player.getItemBySlot(EquipmentSlot.HEAD).is(profile.helmets)) {
                return profile;
            }
        }
        return null;
    }

    public static void toggle(ServerPlayer player) {
        if (LOCKS.containsKey(player.getUUID())) {
            release(player);
            return;
        }
        SuitProfile profile = profileOf(player);
        if (profile == null) {
            tell(player, "message.starkworkshop.no_suit");
            return;
        }
        Entity target = findTarget(player, profile);
        if (target == null) {
            tell(player, "message.starkworkshop.no_target");
            return;
        }
        LOCKS.put(player.getUUID(), new Lock(player, target, profile));
    }

    public static void fire(ServerPlayer player) {
        SuitProfile profile = profileOf(player);
        if (profile == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (now < READY_AT.getOrDefault(player.getUUID(), 0L)) {
            return;
        }
        READY_AT.put(player.getUUID(), now + profile.cooldownTicks);

        Vec3 from = player.getEyePosition();
        Vec3 direction = player.getLookAngle();
        Lock lock = LOCKS.get(player.getUUID());
        if (lock != null && lock.isLocked() && lock.profile == profile) {
            direction = lock.leadPoint().subtract(from).normalize();
        }
        ServerLevel level = player.serverLevel();
        BOLTS.add(new Bolt(player, level, from, direction.scale(profile.boltSpeed), profile));
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.PLAYERS, 1.0F, 1.6F);
    }

    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (Iterator<Lock> locks = LOCKS.values().iterator(); locks.hasNext(); ) {
            Lock lock = locks.next();
            if (lock.tick()) {
                Network.sendLock(lock.player, lock.target.getId(), lock.fraction(),
                        lock.target.getBoundingBox().getCenter(), lock.leadPoint());
            } else {
                locks.remove();
                Network.sendNoLock(lock.player);
            }
        }
        BOLTS.removeIf(bolt -> !bolt.tick());
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        LOCKS.clear();
        TEST_PROFILES.clear();
        READY_AT.clear();
        BOLTS.clear();
    }

    private static void release(ServerPlayer player) {
        if (LOCKS.remove(player.getUUID()) != null) {
            Network.sendNoLock(player);
        }
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    private static boolean canTarget(ServerPlayer player, Entity entity) {
        return entity != player && entity.isAlive() && entity.isPickable() && !entity.isSpectator()
                && !entity.isInvisible() && entity.getRootVehicle() != player.getRootVehicle();
    }

    private static double angleTo(ServerPlayer player, Entity entity) {
        Vec3 toTarget = entity.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize();
        double cosine = Math.max(-1, Math.min(1, toTarget.dot(player.getLookAngle())));
        return Math.toDegrees(Math.acos(cosine));
    }

    /** The visible entity closest to the crosshair, inside the profile's range and cone. */
    private static Entity findTarget(ServerPlayer player, SuitProfile profile) {
        Entity best = null;
        double bestAngle = profile.coneDegrees;
        for (Entity entity : player.level().getEntities(player,
                player.getBoundingBox().inflate(profile.range), e -> canTarget(player, e))) {
            double angle = angleTo(player, entity);
            if (angle <= bestAngle && player.distanceTo(entity) <= profile.range && player.hasLineOfSight(entity)) {
                best = entity;
                bestAngle = angle;
            }
        }
        return best;
    }

    private static final class Lock {
        private final ServerPlayer player;
        private final Entity target;
        private final SuitProfile profile;
        private Vec3 lastPosition;
        private Vec3 velocity = Vec3.ZERO;
        private int progress;

        private Lock(ServerPlayer player, Entity target, SuitProfile profile) {
            this.player = player;
            this.target = target;
            this.profile = profile;
            this.lastPosition = target.position();
        }

        /** Returns false once the lock is lost. */
        private boolean tick() {
            if (player.isRemoved() || !player.isAlive() || player.hasDisconnected()
                    || profileOf(player) != profile || target.level() != player.level()
                    || !canTarget(player, target) || player.distanceTo(target) > profile.range
                    || !player.hasLineOfSight(target)) {
                return false;
            }
            // While acquiring, the pilot has to keep the target roughly in view.
            if (!isLocked() && angleTo(player, target) > profile.coneDegrees * 2) {
                return false;
            }
            // Measured from positions, since getDeltaMovement is unreliable for players and vehicles.
            Vec3 moved = target.position().subtract(lastPosition);
            velocity = moved.length() > MAX_TRACKED_SPEED ? Vec3.ZERO : moved;
            lastPosition = target.position();
            progress = Math.min(progress + 1, profile.lockTicks);
            return true;
        }

        private boolean isLocked() {
            return progress >= profile.lockTicks;
        }

        private float fraction() {
            return (float) progress / profile.lockTicks;
        }

        private Vec3 leadPoint() {
            Vec3 centre = target.getBoundingBox().getCenter();
            Vec3 relative = centre.subtract(player.getEyePosition());
            OptionalDouble time = Intercept.time(relative.x, relative.y, relative.z,
                    velocity.x, velocity.y, velocity.z, profile.boltSpeed);
            return time.isPresent() ? centre.add(velocity.scale(time.getAsDouble())) : centre;
        }
    }

    private static final class Bolt {
        private final ServerPlayer owner;
        private final ServerLevel level;
        private final Vec3 step;
        private final SuitProfile profile;
        private Vec3 position;
        private double travelled;

        private Bolt(ServerPlayer owner, ServerLevel level, Vec3 position, Vec3 step, SuitProfile profile) {
            this.owner = owner;
            this.level = level;
            this.position = position;
            this.step = step;
            this.profile = profile;
        }

        /** Advances one tick; returns false once the bolt is spent. */
        private boolean tick() {
            if (!level.isLoaded(net.minecraft.core.BlockPos.containing(position))) {
                return false;
            }
            Vec3 next = position.add(step);
            HitResult block = level.clip(new ClipContext(position, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            if (block.getType() != HitResult.Type.MISS) {
                next = block.getLocation();
            }
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, owner, position, next,
                    new net.minecraft.world.phys.AABB(position, next).inflate(1.0),
                    e -> canTarget(owner, e));

            // Trail particles, skipping the first blocks so they do not fill the pilot's view.
            double length = position.distanceTo(next);
            for (double d = 0; d < length; d += 0.5) {
                if (travelled + d > 2) {
                    Vec3 point = position.lerp(next, d / length);
                    level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0, 0, 0, 0);
                }
            }

            if (hit != null) {
                hit.getEntity().hurt(level.damageSources().playerAttack(owner), profile.damage);
            }
            if (hit != null || block.getType() != HitResult.Type.MISS) {
                Vec3 end = hit != null ? hit.getEntity().getBoundingBox().getCenter() : next;
                level.sendParticles(ParticleTypes.EXPLOSION, end.x, end.y, end.z, 1, 0, 0, 0, 0);
                return false;
            }
            position = next;
            travelled += length;
            return travelled < profile.range;
        }
    }
}
