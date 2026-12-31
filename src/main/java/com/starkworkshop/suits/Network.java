package com.starkworkshop.suits;

import com.starkworkshop.suits.client.LockOnClient;
import com.starkworkshop.suits.lockon.LockOnServer;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(StarkSuitWorkshop.MOD_ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    /** Client to server: a key was pressed. */
    public record Action(boolean fire) {
    }

    /** Server to client: the current lock. An entity id below zero means there is none. */
    public record LockState(int entityId, float progress, Vec3 target, Vec3 lead) {
    }

    private Network() {
    }

    static void register() {
        CHANNEL.registerMessage(0, Action.class,
                (message, buffer) -> buffer.writeBoolean(message.fire()),
                buffer -> new Action(buffer.readBoolean()),
                Network::handleAction, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, LockState.class,
                Network::writeLockState,
                buffer -> new LockState(buffer.readVarInt() - 1, buffer.readFloat(), read(buffer), read(buffer)),
                Network::handleLockState, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendAction(boolean fire) {
        CHANNEL.sendToServer(new Action(fire));
    }

    public static void sendLock(ServerPlayer player, int entityId, float progress, Vec3 target, Vec3 lead) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new LockState(entityId, progress, target, lead));
    }

    public static void sendNoLock(ServerPlayer player) {
        sendLock(player, -1, 0, Vec3.ZERO, Vec3.ZERO);
    }

    private static void writeLockState(LockState message, FriendlyByteBuf buffer) {
        // Offset by one so that "no lock" still encodes as a small number.
        buffer.writeVarInt(message.entityId() + 1);
        buffer.writeFloat(message.progress());
        write(buffer, message.target());
        write(buffer, message.lead());
    }

    private static void write(FriendlyByteBuf buffer, Vec3 value) {
        buffer.writeDouble(value.x);
        buffer.writeDouble(value.y);
        buffer.writeDouble(value.z);
    }

    private static Vec3 read(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }

    private static void handleAction(Action message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }
            if (message.fire()) {
                LockOnServer.fire(player);
            } else {
                LockOnServer.toggle(player);
            }
        });
        context.get().setPacketHandled(true);
    }

    private static void handleLockState(LockState message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> LockOnClient.accept(message)));
        context.get().setPacketHandled(true);
    }
}
