package com.starkworkshop.suits.suit;

import com.starkworkshop.suits.Network;
import com.starkworkshop.suits.lockon.LockOnServer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

/** Which suit a player wears, its power, and the abilities that key presses ask for. */
public final class SuitServer {
    /** The part of incoming damage a nano shield lets through, for hits from the front. */
    private static final float SHIELDED_DAMAGE = 0.3F;

    private static final Map<UUID, Power> POWER = new HashMap<>();
    private static final Map<UUID, SuitProfile> TEST_PROFILES = new HashMap<>();
    private static final Set<UUID> SHIELDS = new HashSet<>();
    private static final Set<UUID> SHOWING_HUD = new HashSet<>();

    private SuitServer() {
    }

    /** Lets an operator try a suit without owning it; {@code null} turns the override off. */
    public static void setTestProfile(ServerPlayer player, SuitProfile profile) {
        if (profile == null) {
            TEST_PROFILES.remove(player.getUUID());
        } else {
            TEST_PROFILES.put(player.getUUID(), profile);
        }
        LockOnServer.release(player);
        SHIELDS.remove(player.getUUID());
    }

    public static SuitProfile profileOf(ServerPlayer player) {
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

    public static Power power(ServerPlayer player) {
        return POWER.computeIfAbsent(player.getUUID(), id -> new Power());
    }

    /** Draws power for an ability, telling the pilot when there is not enough. */
    public static boolean spend(ServerPlayer player, float amount) {
        boolean paid = power(player).spend(amount);
        if (!paid) {
            LockOnServer.tell(player, "message.starkworkshop.no_power");
        }
        return paid;
    }

    public static boolean shielded(ServerPlayer player) {
        return SHIELDS.contains(player.getUUID());
    }

    public static void use(ServerPlayer player, Network.Ability ability) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        // Calling the armour has to work before the helmet is on.
        if (ability == Network.Ability.SUIT_UP) {
            SuitUp.toggle(player);
            return;
        }
        SuitProfile profile = profileOf(player);
        if (profile == null) {
            LockOnServer.tell(player, "message.starkworkshop.no_suit");
            return;
        }
        switch (ability) {
            case LOCK -> LockOnServer.toggle(player);
            case REPULSOR -> LockOnServer.fire(player);
            case UNIBEAM -> Unibeam.start(player);
            case MISSILES -> Missiles.launch(player, profile);
            case SHIELD -> toggleShield(player, profile);
            case SUIT_UP -> { }
        }
    }

    private static void toggleShield(ServerPlayer player, SuitProfile profile) {
        if (SHIELDS.remove(player.getUUID())) {
            return;
        }
        if (!profile.nanoShield) {
            LockOnServer.tell(player, "message.starkworkshop.no_shield");
        } else if (power(player).charge() >= Power.SHIELD_PER_TICK) {
            SHIELDS.add(player.getUUID());
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                    SoundSource.PLAYERS, 0.8F, 1.8F);
        }
    }

    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            tickPlayer(player);
        }
        Unibeam.tickAll();
        Missiles.tickAll();
        SuitUp.tickAll();
    }

    static void tickPlayer(ServerPlayer player) {
        SuitProfile profile = profileOf(player);
        Power power = power(player);
        if (SHIELDS.contains(player.getUUID())) {
            if (profile == null || !profile.nanoShield || !player.isAlive()
                    || !power.spend(Power.SHIELD_PER_TICK)) {
                SHIELDS.remove(player.getUUID());
            } else if (player.tickCount % 2 == 0) {
                drawShield(player);
            }
        } else {
            power.recharge();
        }

        if (profile != null) {
            SHOWING_HUD.add(player.getUUID());
            if (player.tickCount % 4 == 0) {
                Network.sendStatus(player, new Network.SuitStatus(
                        profile.ordinal(), power.charge(), shielded(player)));
            }
        } else if (SHOWING_HUD.remove(player.getUUID())) {
            Network.sendStatus(player, new Network.SuitStatus(-1, 0, false));
        }
    }

    /** A ring of sparks an arm's length in front, low enough not to block the view. */
    private static void drawShield(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(look);
        Vec3 centre = player.getEyePosition().add(look.scale(1.2)).add(0, -0.4, 0);
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * i / 8;
            Vec3 point = centre.add(side.scale(Math.cos(angle) * 0.8)).add(up.scale(Math.sin(angle) * 0.8));
            player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
    }

    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !shielded(player)) {
            return;
        }
        Vec3 from = event.getSource().getSourcePosition();
        if (from != null && from.subtract(player.position()).dot(player.getLookAngle()) > 0) {
            event.setAmount(event.getAmount() * SHIELDED_DAMAGE);
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        POWER.clear();
        TEST_PROFILES.clear();
        SHIELDS.clear();
        SHOWING_HUD.clear();
        Unibeam.clear();
        Missiles.clear();
        SuitUp.clear();
    }
}
