package com.starkworkshop.suits.suit;

import com.starkworkshop.suits.StarkSuitWorkshop;
import com.starkworkshop.suits.lockon.LockOnServer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Mark 42 style assembly: pieces in the inventory fly on one at a time, and fly back off on the next
 * press. Items only move between the player's own slots, one swap at a time, so none can be lost.
 */
final class SuitUp {
    static final TagKey<Item> PIECES = TagKey.create(Registries.ITEM,
            new ResourceLocation(StarkSuitWorkshop.MOD_ID, "suit/mark_42_pieces"));
    private static final int TICKS_PER_PIECE = 8;
    /** Hands and feet first, the helmet last. */
    private static final EquipmentSlot[] ORDER =
            {EquipmentSlot.CHEST, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.HEAD};

    private static final Map<UUID, Sequence> ACTIVE = new HashMap<>();

    private SuitUp() {
    }

    static void toggle(ServerPlayer player) {
        if (ACTIVE.containsKey(player.getUUID())) {
            return;
        }
        boolean wearing = false;
        for (EquipmentSlot slot : ORDER) {
            wearing |= player.getItemBySlot(slot).is(PIECES);
        }
        Deque<EquipmentSlot> slots = new ArrayDeque<>();
        for (EquipmentSlot slot : ORDER) {
            if (wearing ? player.getItemBySlot(slot).is(PIECES) : find(player, slot) >= 0) {
                if (wearing) {
                    slots.addFirst(slot);
                } else {
                    slots.addLast(slot);
                }
            }
        }
        if (slots.isEmpty()) {
            LockOnServer.tell(player, "message.starkworkshop.no_pieces");
            return;
        }
        ACTIVE.put(player.getUUID(), new Sequence(player, slots, !wearing));
    }

    /** The inventory slot holding a piece for this body part, or -1. */
    private static int find(ServerPlayer player, EquipmentSlot slot) {
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (stack.is(PIECES) && Mob.getEquipmentSlotForItem(stack) == slot) {
                return i;
            }
        }
        return -1;
    }

    static void tickAll() {
        ACTIVE.values().removeIf(sequence -> !sequence.tick());
    }

    static void clear() {
        ACTIVE.clear();
    }

    private static final class Sequence {
        private final ServerPlayer player;
        private final Deque<EquipmentSlot> slots;
        private final boolean assembling;
        private int age;

        private Sequence(ServerPlayer player, Deque<EquipmentSlot> slots, boolean assembling) {
            this.player = player;
            this.slots = slots;
            this.assembling = assembling;
        }

        private boolean tick() {
            if (player.isRemoved() || !player.isAlive()) {
                return false;
            }
            if (age++ % TICKS_PER_PIECE != 0) {
                return true;
            }
            EquipmentSlot slot = slots.removeFirst();
            ItemStack worn = player.getItemBySlot(slot);
            boolean moved = assembling ? putOn(slot, worn) : takeOff(slot, worn);
            if (moved) {
                double height = switch (slot) {
                    case HEAD -> 1.7;
                    case CHEST -> 1.2;
                    case LEGS -> 0.7;
                    default -> 0.15;
                };
                player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        player.getX(), player.getY() + height, player.getZ(), 20, 0.3, 0.1, 0.3, 0.2);
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON,
                        SoundSource.PLAYERS, 1.0F, assembling ? 1.3F : 0.8F);
            }
            return !slots.isEmpty();
        }

        private boolean putOn(EquipmentSlot slot, ItemStack worn) {
            int index = find(player, slot);
            // Armour cursed with binding stays where it is.
            if (index < 0 || EnchantmentHelper.hasBindingCurse(worn)) {
                return false;
            }
            ItemStack piece = player.getInventory().items.get(index);
            if (piece.getCount() != 1) {
                return false;
            }
            player.getInventory().items.set(index, worn.copy());
            player.setItemSlot(slot, piece);
            return true;
        }

        private boolean takeOff(EquipmentSlot slot, ItemStack worn) {
            int free = player.getInventory().getFreeSlot();
            if (!worn.is(PIECES) || free < 0 || EnchantmentHelper.hasBindingCurse(worn)) {
                return false;
            }
            player.getInventory().items.set(free, worn.copy());
            player.setItemSlot(slot, ItemStack.EMPTY);
            return true;
        }
    }
}
